package com.nvmkdream.clouddreamstudio.data

import kotlinx.coroutines.Dispatchers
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
import java.util.concurrent.TimeUnit

class GradioSpaceClient {
    private val client = OkHttpClient.Builder()
        .dns(CloudDns)
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(240, TimeUnit.SECONDS)
        .build()

    suspend fun verifyHfToken(token: String): Result<String> = withContext(Dispatchers.IO) {
        if (token.isBlank()) return@withContext Result.failure(IllegalArgumentException("HF Token empty"))
        val req = Request.Builder()
            .url("https://huggingface.co/api/whoami-v2")
            .header("Authorization", "Bearer $token")
            .get()
            .build()
        runCatching {
            client.newCall(req).execute().use { res ->
                val body = res.body?.string().orEmpty()
                if (!res.isSuccessful) throw IOException("Invalid HF Token (HTTP ${res.code})")
                val json = JSONObject(body)
                val name = json.optString("name", "User")
                val isPro = json.optBoolean("isPro", false)
                "$name (${if (isPro) "PRO" else "Free ZeroGPU"})"
            }
        }
    }

    suspend fun generateTextToPhoto(
        model: HfPhotoModel,
        prompt: String,
        aspect: AspectPreset,
        steps: Int,
        seed: Long,
        hfToken: String,
        outFile: File,
        onStatus: (String) -> Unit
    ): Result<GenerationOutput> = withContext(Dispatchers.IO) {
        val startedMs = System.currentTimeMillis()
        val randomSeed = seed < 0
        val actualSeed = if (randomSeed) (1000..99999999).random().toLong() else seed
        val host = runCatching { URI(model.spaceHost).host.orEmpty() }.getOrDefault(model.spaceHost)
        try {
            val dataArray = when (model) {
                HfPhotoModel.Z_IMAGE_TURBO -> JSONArray().apply {
                    put(prompt)
                    put(aspect.zImageEnum)
                    put(actualSeed)
                    put(steps.coerceIn(4, 16))
                    put(3.0)
                    put(randomSeed)
                    put(JSONArray())
                }
                HfPhotoModel.FLUX_KREA_DEV -> JSONArray().apply {
                    put(prompt)
                    put(actualSeed)
                    put(randomSeed)
                    put(aspect.width)
                    put(aspect.height)
                    put(4.5)
                    put(steps.coerceIn(8, 35))
                }
                HfPhotoModel.FLUX_DEV, HfPhotoModel.FLUX_KONTEXT_EDIT -> JSONArray().apply {
                    put(prompt)
                    put(actualSeed)
                    put(randomSeed)
                    put(aspect.width)
                    put(aspect.height)
                    put(3.5)
                    put(steps.coerceIn(8, 35))
                }
            }

            val saved = callGradioAndDownload(
                spaceHost = model.spaceHost,
                endpoint = model.endpoint,
                dataArray = dataArray,
                hfToken = hfToken,
                outFile = outFile,
                expectVideo = false,
                onStatus = onStatus
            )
            val elapsed = System.currentTimeMillis() - startedMs
            val log = buildString {
                appendLine("[HF ZEROGPU • TEXT2IMG]")
                appendLine("GPU: HuggingFace ZeroGPU A10G/H200")
                appendLine("Model: ${model.displayName} ($host/${model.endpoint})")
                appendLine("Params: ${aspect.width}x${aspect.height} steps=$steps seed=$actualSeed | DNS=${CloudDns.describeHost(host)}")
                appendLine("Size: ${saved.length() / 1024} KB")
                append("Time: $elapsed ms")
            }
            Result.success(GenerationOutput(file = saved, telemetryLog = log))
        } catch (t: Throwable) {
            // Auto-fallback: if Z-Image Turbo Space rejects with null/busy error, try FLUX.1 Krea Dev automatically
            if (model == HfPhotoModel.Z_IMAGE_TURBO) {
                val msgLow = t.message.orEmpty().lowercase()
                if ("busy" in msgLow || "null" in msgLow || "quota" in msgLow || "space error" in msgLow) {
                    onStatus("Z-Image Turbo busy — auto-switching to FLUX.1 Krea Dev...")
                    val fallback = generateTextToPhoto(
                        model = HfPhotoModel.FLUX_KREA_DEV,
                        prompt = prompt,
                        aspect = aspect,
                        steps = steps.coerceAtLeast(16),
                        seed = seed,
                        hfToken = hfToken,
                        outFile = outFile,
                        onStatus = onStatus
                    )
                    if (fallback.isSuccess) return@withContext fallback
                }
            }
            val elapsed = System.currentTimeMillis() - startedMs
            val errLog = buildString {
                appendLine("[HF ZEROGPU • ERROR]")
                appendLine("Model: ${model.displayName} ($host/${model.endpoint})")
                appendLine("DNS: ${CloudDns.describeHost(host)} | Auth: ${if (hfToken.isNotBlank()) "HF Token" else "Anonymous"}")
                appendLine("Error: ${t.javaClass.simpleName}: ${t.message}")
                append("Time: $elapsed ms")
            }
            Result.failure(TelemetryException(t.message ?: "HF Space failed", errLog, t))
        }
    }

    suspend fun generatePhotoToPhoto(
        sourceImage: File,
        prompt: String,
        steps: Int,
        seed: Long,
        hfToken: String,
        outFile: File,
        onStatus: (String) -> Unit
    ): Result<GenerationOutput> = withContext(Dispatchers.IO) {
        val startedMs = System.currentTimeMillis()
        val model = HfPhotoModel.FLUX_KONTEXT_EDIT
        val host = runCatching { URI(model.spaceHost).host.orEmpty() }.getOrDefault(model.spaceHost)
        val randomSeed = seed < 0
        val actualSeed = if (randomSeed) (1000..99999999).random().toLong() else seed
        try {
            onStatus("Uploading source photo to ZeroGPU...")
            val uploadedPath = uploadFile(
                spaceHost = model.spaceHost,
                file = sourceImage,
                mimeType = "image/jpeg",
                hfToken = hfToken
            )
            val fileObj = JSONObject().apply {
                put("path", uploadedPath)
                put("meta", JSONObject().put("_type", "gradio.FileData"))
            }
            val dataArray = JSONArray().apply {
                put(fileObj)
                put(prompt)
                put(actualSeed)
                put(randomSeed)
                put(2.5)
                put(steps.coerceIn(10, 35))
            }
            val saved = callGradioAndDownload(
                spaceHost = model.spaceHost,
                endpoint = model.endpoint,
                dataArray = dataArray,
                hfToken = hfToken,
                outFile = outFile,
                expectVideo = false,
                onStatus = onStatus
            )
            val elapsed = System.currentTimeMillis() - startedMs
            val log = buildString {
                appendLine("[HF ZEROGPU • IMG2IMG]")
                appendLine("GPU: HuggingFace ZeroGPU A10G/H200")
                appendLine("Model: ${model.displayName} ($host/${model.endpoint})")
                appendLine("Params: steps=$steps seed=$actualSeed | DNS=${CloudDns.describeHost(host)}")
                appendLine("Size: ${saved.length() / 1024} KB")
                append("Time: $elapsed ms")
            }
            Result.success(GenerationOutput(file = saved, telemetryLog = log))
        } catch (t: Throwable) {
            val elapsed = System.currentTimeMillis() - startedMs
            val errLog = buildString {
                appendLine("[HF ZEROGPU IMG2IMG • ERROR]")
                appendLine("Model: ${model.displayName} ($host/${model.endpoint})")
                appendLine("Error: ${t.javaClass.simpleName}: ${t.message}")
                append("Time: $elapsed ms")
            }
            Result.failure(TelemetryException(t.message ?: "Img2Img failed", errLog, t))
        }
    }

    suspend fun generatePhotoToVideo(
        model: HfVideoModel,
        sourceImage: File,
        motionPrompt: String,
        negativePrompt: String,
        durationSeconds: Float,
        hfToken: String,
        outFile: File,
        onStatus: (String) -> Unit
    ): Result<GenerationOutput> = withContext(Dispatchers.IO) {
        val startedMs = System.currentTimeMillis()
        val host = runCatching { URI(model.spaceHost).host.orEmpty() }.getOrDefault(model.spaceHost)
        val randomSeed = (1000..9999999).random()
        try {
            onStatus("Uploading photo to ${model.displayName}...")
            val uploadedPath = uploadFile(
                spaceHost = model.spaceHost,
                file = sourceImage,
                mimeType = "image/jpeg",
                hfToken = hfToken
            )
            val fileObj = JSONObject().apply {
                put("path", uploadedPath)
                put("meta", JSONObject().put("_type", "gradio.FileData"))
            }
            val dataArray = when (model) {
                HfVideoModel.WAN_22_LIGHTNING -> JSONArray().apply {
                    put(fileObj)
                    put(JSONObject.NULL)
                    put(motionPrompt)
                    put(4)
                    put(negativePrompt)
                    put(durationSeconds.toDouble().coerceIn(2.0, 5.0))
                    put(1.0)
                    put(1.0)
                    put(randomSeed)
                    put(true)
                    put(5)
                    put("UniPCMultistep")
                    put(3.0)
                    put("16")
                    put(false)
                    put(true)
                }
                HfVideoModel.LTX_DISTILLED -> JSONArray().apply {
                    put(motionPrompt)
                    put(negativePrompt)
                    put(fileObj)
                    put(JSONObject.NULL)
                    put(512)
                    put(704)
                    put("image-to-video")
                    put(durationSeconds.toInt().coerceIn(2, 5))
                    put(9)
                    put(randomSeed)
                    put(true)
                    put(1.0)
                    put(true)
                }
            }

            val saved = callGradioAndDownload(
                spaceHost = model.spaceHost,
                endpoint = model.endpoint,
                dataArray = dataArray,
                hfToken = hfToken,
                outFile = outFile,
                expectVideo = true,
                onStatus = onStatus
            )
            val elapsed = System.currentTimeMillis() - startedMs
            val log = buildString {
                appendLine("[HF ZEROGPU • VIDEO MP4]")
                appendLine("GPU: HuggingFace ZeroGPU A10G/H200")
                appendLine("Model: ${model.displayName} ($host/${model.endpoint})")
                appendLine("Params: duration=${"%.1f".format(durationSeconds)}s seed=$randomSeed | DNS=${CloudDns.describeHost(host)}")
                appendLine("Size: ${saved.length() / 1024} KB")
                append("Time: $elapsed ms")
            }
            Result.success(GenerationOutput(file = saved, telemetryLog = log))
        } catch (t: Throwable) {
            val elapsed = System.currentTimeMillis() - startedMs
            val errLog = buildString {
                appendLine("[HF ZEROGPU VIDEO • ERROR]")
                appendLine("Model: ${model.displayName} ($host/${model.endpoint})")
                appendLine("DNS: ${CloudDns.describeHost(host)}")
                appendLine("Error: ${t.javaClass.simpleName}: ${t.message}")
                append("Time: $elapsed ms")
            }
            Result.failure(TelemetryException(t.message ?: "Video failed", errLog, t))
        }
    }

    private fun uploadFile(spaceHost: String, file: File, mimeType: String, hfToken: String): String {
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("files", file.name, file.asRequestBody(mimeType.toMediaType()))
            .build()

        val req = Request.Builder()
            .url("$spaceHost/gradio_api/upload")
            .applyAuth(hfToken)
            .post(body)
            .build()

        client.newCall(req).execute().use { res ->
            val txt = res.body?.string().orEmpty()
            if (!res.isSuccessful) {
                throw IOException("Upload failed (${res.code}): ${txt.take(180)}")
            }
            val arr = JSONArray(txt)
            return arr.getString(0)
        }
    }

    private fun callGradioAndDownload(
        spaceHost: String,
        endpoint: String,
        dataArray: JSONArray,
        hfToken: String,
        outFile: File,
        expectVideo: Boolean,
        onStatus: (String) -> Unit
    ): File {
        onStatus("Sending request to Cloud GPU...")
        val payload = JSONObject().put("data", dataArray).toString()
        val callReq = Request.Builder()
            .url("$spaceHost/gradio_api/call/$endpoint")
            .applyAuth(hfToken)
            .header("Content-Type", "application/json")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()

        val eventId = client.newCall(callReq).execute().use { res ->
            val txt = res.body?.string().orEmpty()
            if (!res.isSuccessful) {
                throw IOException("Cloud Space error (${res.code}): ${parseErrorHint(txt)}")
            }
            JSONObject(txt).optString("event_id").takeIf { it.isNotBlank() }
                ?: throw IOException("Missing event_id from Space")
        }

        onStatus("Queued on ZeroGPU A10G...")
        val sseReq = Request.Builder()
            .url("$spaceHost/gradio_api/call/$endpoint/$eventId")
            .applyAuth(hfToken)
            .header("Accept", "text/event-stream")
            .get()
            .build()

        var resultDataLine: String? = null
        client.newCall(sseReq).execute().use { res ->
            if (!res.isSuccessful) {
                val errBody = res.body?.string().orEmpty()
                throw IOException("Stream error (${res.code}): ${parseErrorHint(errBody)}")
            }
            val source = res.body?.source() ?: throw IOException("Empty SSE stream")
            var currentEvent = ""
            while (!source.exhausted()) {
                val line = source.readUtf8Line() ?: break
                when {
                    line.startsWith("event:") -> {
                        currentEvent = line.removePrefix("event:").trim()
                        if (currentEvent == "generating") {
                            onStatus("Cloud GPU generating...")
                        } else if (currentEvent == "heartbeat") {
                            onStatus("Cloud GPU still processing...")
                        }
                    }
                    line.startsWith("data:") -> {
                        val data = line.removePrefix("data:").trim()
                        if (currentEvent == "complete") {
                            resultDataLine = data
                            break
                        } else if (currentEvent == "error") {
                            throw IOException(friendlyZeroGpuError(data))
                        }
                    }
                }
            }
        }

        val rawJson = resultDataLine ?: throw IOException("Cloud GPU closed without output")
        val mediaUrl = extractMediaUrl(JSONArray(rawJson), spaceHost, expectVideo)
            ?: throw IOException("No downloadable media URL in output")

        onStatus("Downloading output...")
        val dlReq = Request.Builder().url(mediaUrl).applyAuth(hfToken).get().build()
        client.newCall(dlReq).execute().use { res ->
            if (!res.isSuccessful) throw IOException("Download failed (${res.code})")
            val bytes = res.body?.bytes() ?: throw IOException("Empty output bytes")
            outFile.parentFile?.mkdirs()
            outFile.writeBytes(bytes)
        }
        return outFile
    }

    private fun extractMediaUrl(node: Any?, spaceHost: String, expectVideo: Boolean): String? {
        when (node) {
            is JSONObject -> {
                if (expectVideo && node.has("video")) {
                    extractMediaUrl(node.opt("video"), spaceHost, true)?.let { return it }
                }
                if (!expectVideo && node.has("image")) {
                    extractMediaUrl(node.opt("image"), spaceHost, false)?.let { return it }
                }
                val url = node.optString("url")
                if (url.startsWith("http")) return url
                val path = node.optString("path")
                if (path.isNotBlank() && (path.endsWith(".png", true) || path.endsWith(".jpg", true) ||
                        path.endsWith(".webp", true) || path.endsWith(".mp4", true))
                ) {
                    return "$spaceHost/gradio_api/file=$path"
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    extractMediaUrl(node.opt(keys.next()), spaceHost, expectVideo)?.let { return it }
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    extractMediaUrl(node.opt(i), spaceHost, expectVideo)?.let { return it }
                }
            }
        }
        return null
    }

    private fun friendlyZeroGpuError(raw: String): String {
        val trimmed = raw.trim()
        val lower = trimmed.lowercase()
        return when {
            trimmed.isEmpty() || lower == "null" || lower == "{}" ->
                "Space busy / ZeroGPU quota limit (error hidden by HF Space). வேறு model (FLUX.1) அல்லது Kaggle/Colab ComfyUI try பண்ணுங்க."
            "quota" in lower || "exceeded" in lower || ("gpu" in lower && "limit" in lower) ->
                "Free ZeroGPU daily quota முடிந்தது! Settings-ல் Kaggle/Colab ComfyUI URL அல்லது நாளை retry பண்ணுங்க."
            "nsfw" in lower || "safety" in lower || "moderation" in lower ->
                "Public Space filter தடுத்தது — Settings-ல் Free Kaggle/Colab ComfyUI URL mode use பண்ணினால் 100% uncensored வரும்."
            else -> "Cloud Space Error: ${trimmed.take(200)}"
        }
    }

    private fun parseErrorHint(raw: String): String =
        runCatching { JSONObject(raw).optString("detail").ifBlank { raw } }
            .getOrDefault(raw)
            .take(160)

    private fun Request.Builder.applyAuth(hfToken: String): Request.Builder =
        if (hfToken.isNotBlank()) header("Authorization", "Bearer $hfToken") else this
}
