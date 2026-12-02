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
import java.net.URI
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.UUID
import java.util.concurrent.TimeUnit

data class ComfyProbeResult(
    val summary: String,
    val gpuSummary: String,
    val telemetryLog: String
)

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

        private fun hostOf(url: String): String =
            runCatching { URI(url).host.orEmpty() }.getOrDefault("")

        private fun tunnelKind(host: String): String = when {
            host.endsWith("trycloudflare.com", true) -> "Cloudflare Tunnel"
            host.endsWith("lhr.life", true) -> "localhost.run Tunnel"
            host.endsWith("pinggy.link", true) || host.endsWith("pinggy.io", true) -> "Pinggy Tunnel"
            else -> "Custom Host"
        }
    }

    private val client = OkHttpClient.Builder()
        .dns(CloudDns)
        .connectTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    suspend fun testConnection(baseUrl: String): Result<ComfyProbeResult> = withContext(Dispatchers.IO) {
        val clean = normalizeUrl(baseUrl)
        if (!clean.startsWith("http")) {
            return@withContext Result.failure(IllegalArgumentException("Invalid URL"))
        }
        val startedMs = System.currentTimeMillis()
        val host = hostOf(clean)
        try {
            var lastErr: Throwable? = null
            for (attempt in 1..3) {
                try {
                    val req = Request.Builder().url("$clean/system_stats").get().build()
                    client.newCall(req).execute().use { res ->
                        if (!res.isSuccessful) {
                            if (res.code == 502 || res.code == 503) {
                                throw IOException("HTTP ${res.code} — Colab/Kaggle-இல் ComfyUI server இன்னும் start ஆகவில்லை அல்லது GPU OFF நிலையில் உள்ளது (20s கழித்து Retry செய்யுங்கள்)")
                            }
                            throw IOException("HTTP ${res.code}")
                        }
                        val body = res.body?.string().orEmpty()
                        val json = JSONObject(body)
                        val gpuInfo = parseGpuDevices(json)
                        val comfyVer = json.optJSONObject("system")?.optString("comfyui_version", "").orEmpty()
                        val ckpt = runCatching { fetchDefaultCheckpoint(clean) }.getOrNull()
                        val elapsed = System.currentTimeMillis() - startedMs
                        val dnsMode = CloudDns.describeHost(host)
                        val log = buildString {
                            appendLine("[COMFY CLOUD • CONNECTED]")
                            appendLine("GPU: $gpuInfo")
                            appendLine("Checkpoint: ${ckpt ?: "Checking..."}")
                            if (comfyVer.isNotBlank()) appendLine("ComfyUI: v$comfyVer")
                            appendLine("Tunnel: ${tunnelKind(host)} ($host)")
                            appendLine("DNS: $dnsMode")
                            append("Time: $elapsed ms")
                        }
                        return@withContext Result.success(
                            ComfyProbeResult(
                                summary = gpuInfo,
                                gpuSummary = gpuInfo,
                                telemetryLog = log
                            )
                        )
                    }
                } catch (e: UnknownHostException) {
                    lastErr = e
                    if (attempt < 3) delay(2500)
                } catch (e: IOException) {
                    lastErr = e
                    if ((e.message?.contains("502") == true || e.message?.contains("503") == true) && attempt < 3) {
                        delay(3000)
                    } else {
                        throw e
                    }
                }
            }
            throw (lastErr ?: IOException("Connection failed"))
        } catch (t: Throwable) {
            val elapsed = System.currentTimeMillis() - startedMs
            val dnsMode = CloudDns.describeHost(host)
            val errLog = buildString {
                appendLine("[COMFY CLOUD • ERROR]")
                appendLine("Stage: Connection Test (/system_stats)")
                appendLine("Host: $host (${tunnelKind(host)})")
                appendLine("DNS: $dnsMode")
                appendLine("Error: ${t.javaClass.simpleName}: ${t.message}")
                append("Time: $elapsed ms")
            }
            Result.failure(TelemetryException(t.message ?: "Connection failed", errLog, t))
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
    ): Result<GenerationOutput> = withContext(Dispatchers.IO) {
        val clean = normalizeUrl(baseUrl)
        val host = hostOf(clean)
        val startedMs = System.currentTimeMillis()
        var stage = "Inspecting GPU (/system_stats)"
        var gpuInfo = "Cloud GPU"
        var ckptName = "unknown"
        var actualSeed = seed

        try {
            gpuInfo = runCatching { fetchGpuSummary(clean) }.getOrDefault("ComfyUI Cloud GPU")
            stage = "Fetching Checkpoint (/object_info)"
            onStatus("Checking loaded ComfyUI model ($gpuInfo)...")
            ckptName = fetchDefaultCheckpoint(clean)
            val loraName = runCatching { fetchDefaultIndianLora(clean) }.getOrNull()

            val uploadedName = if (sourceImage != null) {
                stage = "Uploading Source Image (/upload/image)"
                onStatus("Uploading image to ComfyUI...")
                uploadImage(clean, sourceImage)
            } else null

            actualSeed = if (seed < 0) (1000..999999999).random().toLong() else seed
            val workflow = buildPhotoWorkflow(
                ckptName = ckptName,
                loraName = loraName,
                prompt = prompt,
                negativePrompt = negativePrompt,
                uploadedImageName = uploadedName,
                denoise = denoise,
                width = width,
                height = height,
                steps = steps,
                seed = actualSeed
            )

            stage = "Queueing Workflow (/prompt)"
            onStatus("Queueing on $gpuInfo...")
            val bodyJson = JSONObject().apply {
                put("prompt", workflow)
                put("client_id", UUID.randomUUID().toString())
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

            stage = "Rendering on GPU (/history/$promptId)"
            onStatus("Generating on $gpuInfo ($ckptName)...")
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
                        val msgs = statusObj.optJSONArray("messages")?.toString()?.take(220).orEmpty()
                        throw IOException("ComfyUI execution failed: $msgs")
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
                if (attempt % 5 == 0) onStatus("Rendering on $gpuInfo (${attempt * 2}s)...")
            }

            val fname = outputFilename ?: throw IOException("ComfyUI timeout (5 min)")
            stage = "Downloading Output (/view)"
            onStatus("Downloading output...")
            val viewUrl = "$clean/view?filename=${URLEncoder.encode(fname, "UTF-8")}" +
                "&subfolder=${URLEncoder.encode(outputSubfolder, "UTF-8")}" +
                "&type=${URLEncoder.encode(outputType, "UTF-8")}"
            val dlReq = Request.Builder().url(viewUrl).get().build()
            val bytes = client.newCall(dlReq).execute().use { res ->
                if (!res.isSuccessful) throw IOException("ComfyUI view failed (${res.code})")
                res.body?.bytes() ?: throw IOException("Empty image")
            }
            outFile.parentFile?.mkdirs()
            outFile.writeBytes(bytes)

            val elapsed = System.currentTimeMillis() - startedMs
            val isFlux = "flux" in ckptName.lowercase()
            val sampler = if (isFlux) "euler/simple cfg=1.0" else "dpmpp_2m/karras cfg=5.5"
            val modeLabel = if (sourceImage != null) "IMG2IMG (denoise=${"%.2f".format(denoise)})" else "TEXT2IMG"
            val dnsMode = CloudDns.describeHost(host)
            val kb = bytes.size / 1024
            val log = buildString {
                appendLine("[COMFYUI CLOUD • $modeLabel]")
                appendLine("GPU: $gpuInfo")
                val loraTag = if (loraName != null && !isFlux) " + LoRA($loraName)" else ""
                appendLine("Pipeline: $ckptName$loraTag -> KSampler($sampler, steps=$steps, seed=$actualSeed) -> VAEDecode -> SaveImage")
                appendLine("Tunnel: ${tunnelKind(host)} ($host) | DNS=$dnsMode")
                appendLine("Resolution: ${width}x${height} | Size: ${kb} KB")
                append("Time: $elapsed ms")
            }
            Result.success(GenerationOutput(file = outFile, telemetryLog = log))
        } catch (t: Throwable) {
            val elapsed = System.currentTimeMillis() - startedMs
            val dnsMode = CloudDns.describeHost(host)
            val errLog = buildString {
                appendLine("[COMFYUI CLOUD • ERROR]")
                appendLine("Stage: $stage")
                appendLine("GPU: $gpuInfo | Model: $ckptName")
                appendLine("Tunnel: ${tunnelKind(host)} ($host) | DNS=$dnsMode")
                appendLine("Params: ${width}x${height} steps=$steps seed=$actualSeed")
                appendLine("Error: ${t.javaClass.simpleName}: ${t.message}")
                append("Time: $elapsed ms")
            }
            Result.failure(TelemetryException(t.message ?: "ComfyUI failed", errLog, t))
        }
    }

    private fun parseGpuDevices(json: JSONObject): String {
        val devices = json.optJSONArray("devices") ?: return "ComfyUI Connected"
        if (devices.length() == 0) return "ComfyUI Connected"
        val d0 = devices.getJSONObject(0)
        val name = d0.optString("name", "Cloud GPU").substringAfter(":").substringBefore(" :").trim()
        var totalVram = 0L
        for (i in 0 until devices.length()) {
            totalVram += devices.optJSONObject(i)?.optLong("vram_total", 0L) ?: 0L
        }
        val vramGb = totalVram / (1024.0 * 1024.0 * 1024.0)
        val countPrefix = if (devices.length() > 1) "${devices.length()}x " else ""
        return "$countPrefix$name (${"%.1f".format(vramGb)} GB VRAM)"
    }

    private fun fetchGpuSummary(cleanUrl: String): String {
        val req = Request.Builder().url("$cleanUrl/system_stats").get().build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return "ComfyUI Cloud GPU"
            return parseGpuDevices(JSONObject(res.body?.string().orEmpty()))
        }
    }

    private fun fetchDefaultCheckpoint(cleanUrl: String): String {
        val req = Request.Builder().url("$cleanUrl/object_info/CheckpointLoaderSimple").get().build()
        client.newCall(req).execute().use { res ->
            val txt = res.body?.string().orEmpty()
            if (!res.isSuccessful) throw IOException("Failed to fetch ComfyUI models (${res.code})")
            val root = JSONObject(txt)
            val arr = root.getJSONObject("CheckpointLoaderSimple")
                .getJSONObject("input")
                .getJSONObject("required")
                .getJSONArray("ckpt_name")
                .getJSONArray(0)
            val list = buildList {
                for (i in 0 until arr.length()) add(arr.getString(i))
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

    private fun fetchDefaultIndianLora(cleanUrl: String): String? {
        val req = Request.Builder().url("$cleanUrl/object_info/LoraLoader").get().build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return null
            val root = JSONObject(res.body?.string().orEmpty())
            val arr = root.optJSONObject("LoraLoader")
                ?.optJSONObject("input")
                ?.optJSONObject("required")
                ?.optJSONArray("lora_name")
                ?.optJSONArray(0) ?: return null
            val list = buildList {
                for (i in 0 until arr.length()) add(arr.getString(i))
            }
            return list.firstOrNull { "indian" in it.lowercase() || "nidani" in it.lowercase() }
        }
    }

    private fun buildPhotoWorkflow(
        ckptName: String,
        loraName: String?,
        prompt: String,
        negativePrompt: String,
        uploadedImageName: String?,
        denoise: Float,
        width: Int,
        height: Int,
        steps: Int,
        seed: Long
    ): JSONObject {
        val lowerCkpt = ckptName.lowercase()
        val isFlux = "flux" in lowerCkpt
        val isDistilled = isFlux || "lightning" in lowerCkpt || "turbo" in lowerCkpt || "dmd2" in lowerCkpt
        val cfg = if (isDistilled) 1.0 else 5.5
        val sampler = if (isFlux) "euler" else "dpmpp_2m"
        val scheduler = if (isFlux) "simple" else "karras"
        val effectiveNeg = if (isDistilled) "" else negativePrompt.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(8).joinToString(", ")
        val useLora = !loraName.isNullOrBlank() && !isFlux
        val modelRef = if (useLora) JSONArray().put("12").put(0) else JSONArray().put("4").put(0)
        val clipRef = if (useLora) JSONArray().put("12").put(1) else JSONArray().put("4").put(1)
        return JSONObject().apply {
            put("4", JSONObject().apply {
                put("class_type", "CheckpointLoaderSimple")
                put("inputs", JSONObject().put("ckpt_name", ckptName))
            })
            if (useLora) {
                put("12", JSONObject().apply {
                    put("class_type", "LoraLoader")
                    put("inputs", JSONObject()
                        .put("model", JSONArray().put("4").put(0))
                        .put("clip", JSONArray().put("4").put(1))
                        .put("lora_name", loraName)
                        .put("strength_model", 0.65)
                        .put("strength_clip", 0.65))
                })
            }
            put("6", JSONObject().apply {
                put("class_type", "CLIPTextEncode")
                put("inputs", JSONObject().put("text", prompt).put("clip", clipRef))
            })
            put("7", JSONObject().apply {
                put("class_type", "CLIPTextEncode")
                put("inputs", JSONObject().put("text", effectiveNeg).put("clip", clipRef))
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
                    put("model", modelRef)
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
