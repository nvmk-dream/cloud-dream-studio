package com.nvmkdream.clouddreamstudio.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.TimeUnit

class ComfyUiClient {
    companion object {
        fun normalizeUrl(raw: String): String {
            val trimmed = raw.trim().trimEnd('/')
            if (trimmed.isBlank()) return ""
            return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "https://$trimmed"
            }
        }
    }


    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    suspend fun testConnection(baseUrl: String): Result<String> = withContext(Dispatchers.IO) {
        val clean = normalizeUrl(baseUrl)
        if (!clean.startsWith("http")) return@withContext Result.failure(IllegalArgumentException("Invalid URL"))
        runCatching {
            val req = Request.Builder().url("$clean/system_stats").get().build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    if (res.code == 502 || res.code == 503) {
                        throw IOException("HTTP ${res.code} — Colab/Kaggle-இல் ComfyUI server இன்னும் start ஆகவில்லை அல்லது GPU OFF நிலையில் உள்ளது (20s கழித்து Retry செய்யுங்கள்)")
                    }
                    throw IOException("HTTP ${res.code}")
                }
                val json = JSONObject(res.body?.string().orEmpty())
                val devices = json.optJSONArray("devices")
                if (devices != null && devices.length() > 0) {
                    val d = devices.getJSONObject(0)
                    val name = d.optString("name", "Cloud GPU").substringAfter(":").trim()
                    val vramGb = d.optLong("vram_total", 0L) / (1024.0 * 1024.0 * 1024.0)
                    "$name (${"%.1f".format(vramGb)} GB VRAM)"
                } else {
                    "ComfyUI Connected"
                }
            }
        }
    }

    suspend fun generatePhoto(
        baseUrl: String,
        prompt: String,
        negativePrompt: String,
        sourceImage: File?,
        denoise: Float,
        width: Int,
        height: Int,
        steps: Int,
        seed: Long,
        outFile: File,
        onStatus: (String) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = baseUrl.trim().trimEnd('/')
            onStatus("Checking loaded ComfyUI model...")
            val ckptName = fetchDefaultCheckpoint(clean)

            val uploadedName = if (sourceImage != null) {
                onStatus("Uploading image to ComfyUI...")
                uploadImage(clean, sourceImage)
            } else null

            val actualSeed = if (seed < 0) (1000..999999999).random().toLong() else seed
            val workflow = buildPhotoWorkflow(
                ckptName = ckptName,
                prompt = prompt,
                negativePrompt = negativePrompt,
                uploadedImageName = uploadedName,
                denoise = denoise,
                width = width,
                height = height,
                steps = steps,
                seed = actualSeed
            )

            onStatus("Queueing ComfyUI ($ckptName)...")
            val clientId = UUID.randomUUID().toString()
            val bodyJson = JSONObject().apply {
                put("prompt", workflow)
                put("client_id", clientId)
            }
            val qReq = Request.Builder()
                .url("$clean/prompt")
                .header("Content-Type", "application/json")
                .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val promptId = client.newCall(qReq).execute().use { res ->
                val txt = res.body?.string().orEmpty()
                if (!res.isSuccessful) throw IOException("ComfyUI queue error (${res.code}): ${txt.take(180)}")
                JSONObject(txt).optString("prompt_id").takeIf { it.isNotBlank() }
                    ?: throw IOException("Missing prompt_id")
            }

            onStatus("Generating on Cloud GPU ($ckptName)...")
            var outputFilename: String? = null
            var outputSubfolder = ""
            var outputType = "output"

            for (attempt in 1..150) {
                delay(2000)
                val hReq = Request.Builder().url("$clean/history/$promptId").get().build()
                client.newCall(hReq).execute().use { res ->
                    if (!res.isSuccessful) return@use
                    val txt = res.body?.string().orEmpty()
                    val root = JSONObject(txt)
                    val entry = root.optJSONObject(promptId) ?: return@use
                    val statusObj = entry.optJSONObject("status")
                    if (statusObj?.optString("status_str") == "error") {
                        throw IOException("ComfyUI execution failed")
                    }
                    val outputs = entry.optJSONObject("outputs") ?: return@use
                    val keys = outputs.keys()
                    while (keys.hasNext()) {
                        val nodeOut = outputs.optJSONObject(keys.next()) ?: continue
                        val imgs = nodeOut.optJSONArray("images") ?: continue
                        if (imgs.length() > 0) {
                            val imgObj = imgs.getJSONObject(0)
                            outputFilename = imgObj.optString("filename")
                            outputSubfolder = imgObj.optString("subfolder", "")
                            outputType = imgObj.optString("type", "output")
                            break
                        }
                    }
                }
                if (outputFilename != null) break
                if (attempt % 5 == 0) onStatus("Rendering on Cloud GPU (${attempt * 2}s)...")
            }

            val fname = outputFilename ?: throw IOException("ComfyUI timeout (5 min)")
            onStatus("Downloading output...")
            val viewUrl = "$clean/view?filename=${URLEncoder.encode(fname, "UTF-8")}" +
                "&subfolder=${URLEncoder.encode(outputSubfolder, "UTF-8")}" +
                "&type=${URLEncoder.encode(outputType, "UTF-8")}"
            val dlReq = Request.Builder().url(viewUrl).get().build()
            client.newCall(dlReq).execute().use { res ->
                if (!res.isSuccessful) throw IOException("ComfyUI view failed (${res.code})")
                val bytes = res.body?.bytes() ?: throw IOException("Empty image")
                outFile.parentFile?.mkdirs()
                outFile.writeBytes(bytes)
            }
            outFile
        }
    }

    private fun fetchDefaultCheckpoint(cleanUrl: String): String {
        val req = Request.Builder().url("$cleanUrl/object_info/CheckpointLoaderSimple").get().build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IOException("Cannot read ComfyUI checkpoints (${res.code})")
            val root = JSONObject(res.body?.string().orEmpty())
            val ckpts = root.optJSONObject("CheckpointLoaderSimple")
                ?.optJSONObject("input")
                ?.optJSONObject("required")
                ?.optJSONArray("ckpt_name")
                ?.optJSONArray(0)
                ?: JSONArray()
            val list = buildList {
                for (i in 0 until ckpts.length()) add(ckpts.getString(i))
            }
            if (list.isEmpty()) throw IOException("No .safetensors checkpoint found in ComfyUI!")
            return list.firstOrNull {
                val l = it.lowercase()
                "flux" in l || "realvis" in l || "juggernaut" in l || "epic" in l
            } ?: list.first()
        }
    }

    private fun uploadImage(cleanUrl: String, file: File): String {
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("image", file.name, file.asRequestBody("image/jpeg".toMediaType()))
            .addFormDataPart("overwrite", "true")
            .build()
        val req = Request.Builder().url("$cleanUrl/upload/image").post(body).build()
        client.newCall(req).execute().use { res ->
            val txt = res.body?.string().orEmpty()
            if (!res.isSuccessful) throw IOException("Image upload error (${res.code})")
            return JSONObject(txt).getString("name")
        }
    }

    private fun buildPhotoWorkflow(
        ckptName: String,
        prompt: String,
        negativePrompt: String,
        uploadedImageName: String?,
        denoise: Float,
        width: Int,
        height: Int,
        steps: Int,
        seed: Long
    ): JSONObject {
        val isFlux = "flux" in ckptName.lowercase()
        val cfg = if (isFlux) 1.0 else 5.5
        val sampler = if (isFlux) "euler" else "dpmpp_2m"
        val scheduler = if (isFlux) "simple" else "karras"

        return JSONObject().apply {
            put("4", JSONObject().apply {
                put("class_type", "CheckpointLoaderSimple")
                put("inputs", JSONObject().put("ckpt_name", ckptName))
            })
            put("6", JSONObject().apply {
                put("class_type", "CLIPTextEncode")
                put("inputs", JSONObject().put("text", prompt).put("clip", JSONArray().put("4").put(1)))
            })
            put("7", JSONObject().apply {
                put("class_type", "CLIPTextEncode")
                put("inputs", JSONObject().put("text", negativePrompt).put("clip", JSONArray().put("4").put(1)))
            })
            if (uploadedImageName != null) {
                put("10", JSONObject().apply {
                    put("class_type", "LoadImage")
                    put("inputs", JSONObject().put("image", uploadedImageName))
                })
                put("11", JSONObject().apply {
                    put("class_type", "VAEEncode")
                    put("inputs", JSONObject()
                        .put("pixels", JSONArray().put("10").put(0))
                        .put("vae", JSONArray().put("4").put(2)))
                })
            } else {
                put("5", JSONObject().apply {
                    put("class_type", "EmptyLatentImage")
                    put("inputs", JSONObject().put("width", width).put("height", height).put("batch_size", 1))
                })
            }
            val latentSource = if (uploadedImageName != null) "11" else "5"
            put("3", JSONObject().apply {
                put("class_type", "KSampler")
                put("inputs", JSONObject().apply {
                    put("seed", seed)
                    put("steps", steps.coerceIn(4, 40))
                    put("cfg", cfg)
                    put("sampler_name", sampler)
                    put("scheduler", scheduler)
                    put("denoise", if (uploadedImageName != null) denoise.toDouble().coerceIn(0.15, 0.98) else 1.0)
                    put("model", JSONArray().put("4").put(0))
                    put("positive", JSONArray().put("6").put(0))
                    put("negative", JSONArray().put("7").put(0))
                    put("latent_image", JSONArray().put(latentSource).put(0))
                })
            })
            put("8", JSONObject().apply {
                put("class_type", "VAEDecode")
                put("inputs", JSONObject()
                    .put("samples", JSONArray().put("3").put(0))
                    .put("vae", JSONArray().put("4").put(2)))
            })
            put("9", JSONObject().apply {
                put("class_type", "SaveImage")
                put("inputs", JSONObject()
                    .put("filename_prefix", "CloudDream")
                    .put("images", JSONArray().put("8").put(0)))
            })
        }
    }
}
