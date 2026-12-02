package com.nvmkdream.clouddreamstudio.data

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class KaggleLaunchResult(
    val url: String,
    val gpuName: String
)

class KaggleLauncherClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .build()

    companion object {
        private const val KERNEL_SLUG = "cloud-dream-comfyui-gpu"
        private const val RELAY_BASE = "https://my-dream-women-v-3-0.onrender.com/api/comfy-relay"

        fun normalizeUsername(raw: String): String {
            var s = raw.trim()
            if (s.isBlank()) return ""
            s = s.substringBefore("?").substringBefore("#").trim().trimEnd('/')
            val idx = s.lowercase().indexOf("kaggle.com/")
            if (idx >= 0) {
                s = s.substring(idx + "kaggle.com/".length).trim('/')
                if (s.startsWith("code/", ignoreCase = true)) {
                    s = s.substring(5)
                }
                s = s.substringBefore('/')
            }
            return s.removePrefix("@").trim()
        }

        fun channelFor(username: String, token: String): String {
            val raw = "cds-comfy-v1:${normalizeUsername(username).lowercase()}:${token.trim()}"
            val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
            val hex = digest.joinToString("") { "%02x".format(it) }
            return "cds-${hex.take(24)}"
        }
    }

    suspend fun fetchRelayUrl(username: String, token: String): Result<KaggleLaunchResult> = withContext(Dispatchers.IO) {
        runCatching {
            val u = normalizeUsername(username)
            val t = token.trim()
            if (u.isBlank() || t.isBlank()) throw IllegalArgumentException("Kaggle Username மற்றும் Token இரண்டையும் போடுங்க!")
            val channel = channelFor(u, t)
            val data = pollRelay(channel) ?: throw IOException("Active Kaggle session இல்லை. முதலில் Start Kaggle GPU அழுத்துங்க.")
            val st = data.optString("status")
            val url = data.optString("url")
            val err = data.optString("error")
            if (st == "error" && err.isNotBlank()) throw IOException(err)
            if (url.startsWith("http")) {
                KaggleLaunchResult(url = url, gpuName = data.optString("gpu", "Kaggle T4 GPU"))
            } else {
                throw IOException("Kaggle GPU இன்னும் தயாராகிறது (Status: $st). சிறிது நேரம் கழித்து மீண்டும் try பண்ணுங்க.")
            }
        }
    }

    suspend fun launchKaggleGpu(
        username: String,
        token: String,
        onStatus: (String) -> Unit
    ): Result<KaggleLaunchResult> = withContext(Dispatchers.IO) {
        runCatching {
            val u = normalizeUsername(username)
            val t = token.trim()
            if (u.isBlank() || t.isBlank()) {
                throw IllegalArgumentException("Kaggle Username மற்றும் API Token (KGAT_...) போடுங்க!")
            }

            val channel = channelFor(u, t)
            val relayUrl = "$RELAY_BASE/$channel"
            val pushTs = System.currentTimeMillis() - 1000L

            onStatus("Preparing relay channel...")
            postRelayState(relayUrl, "dispatching", "Queued on Kaggle GPU...")

            onStatus("Pushing GPU runner to Kaggle ($u/$KERNEL_SLUG)...")
            val scriptText = buildKernelPython(relayUrl)
            val pushBody = JSONObject().apply {
                put("slug", "$u/$KERNEL_SLUG")
                put("newTitle", KERNEL_SLUG)
                put("language", "python")
                put("kernelType", "script")
                put("isPrivate", true)
                put("enableGpu", true)
                put("enableTpu", false)
                put("enableInternet", true)
                put("machineShape", "NvidiaTeslaT4")
                put("datasetDataSources", JSONArray())
                put("competitionDataSources", JSONArray())
                put("kernelDataSources", JSONArray())
                put("categoryIds", JSONArray())
                put("text", scriptText)
            }.toString()

            pushKernelWithAuth(u, t, pushBody)
            onStatus("Kaggle GPU session queued! Waiting for GPU boot (~2-4 mins)...")

            // Wait up to 12 minutes for first-time ComfyUI + RealVisXL V5.0 download
            val startedMs = System.currentTimeMillis()
            var lastStage = "Queued on Kaggle GPU (~2-4 mins total)..."
            for (attempt in 1..144) {
                delay(5000)
                val sec = ((System.currentTimeMillis() - startedMs) / 1000L).toInt()

                val relay = runCatching { pollRelay(channel) }.getOrNull()
                if (relay != null && relay.optLong("updatedAt", 0L) >= pushTs) {
                    val st = relay.optString("status")
                    val detail = relay.optString("detail")
                    val err = relay.optString("error")
                    val url = relay.optString("url")
                    val gpu = relay.optString("gpu", "Kaggle Tesla T4")

                    when (st) {
                        "ready" -> if (url.startsWith("http")) {
                            return@runCatching KaggleLaunchResult(url = url, gpuName = gpu)
                        }
                        "error" -> {
                            throw IOException(err.ifBlank { "Kaggle GPU setup failed" })
                        }
                        else -> if (detail.isNotBlank()) {
                            lastStage = detail
                        }
                    }
                }
                onStatus("$lastStage (${sec}s)")

                // Check Kaggle kernel status every 10s (and early at 5s/10s) to catch Phone Verification / errors fast
                if (attempt % 2 == 0) {
                    val kStatus = runCatching { fetchKernelStatus(u, t) }.getOrNull()
                    if (kStatus != null) {
                        val ks = kStatus.optString("status").lowercase()
                        val failMsg = kStatus.optString("failureMessage")
                        if (failMsg.isNotBlank()) {
                            throw IOException("Kaggle Error: $failMsg")
                        }
                        if (ks == "error" || ks == "cancelacknowledged" || ks == "complete") {
                            val logTail = runCatching { fetchKernelLogTail(u, t) }.getOrDefault("")
                            if (logTail.isNotBlank()) {
                                throw IOException(logTail)
                            }
                            throw IOException("Kaggle kernel stopped ($ks). Check Phone Verification on kaggle.com/settings.")
                        }
                    }
                }
            }

            throw IOException("Kaggle startup timed out (12 mins). Check active session or click Check Active URL.")
        }
    }

    private fun authHeader(username: String, token: String, forceBasic: Boolean): String {
        val cleanTok = token.trim()
        return if (!forceBasic && cleanTok.startsWith("KGAT_")) {
            "Bearer $cleanTok"
        } else if (!forceBasic && !cleanTok.contains(":")) {
            "Bearer $cleanTok"
        } else {
            val pair = "${username.trim()}:$cleanTok"
            "Basic " + Base64.encodeToString(pair.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        }
    }

    private fun executeKaggle(username: String, token: String, buildReq: (String) -> Request): String {
        val firstAuth = authHeader(username, token, forceBasic = false)
        client.newCall(buildReq(firstAuth)).execute().use { res ->
            val body = res.body?.string().orEmpty()
            if (res.code == 401 && firstAuth.startsWith("Bearer ")) {
                val basicAuth = authHeader(username, token, forceBasic = true)
                client.newCall(buildReq(basicAuth)).execute().use { res2 ->
                    val body2 = res2.body?.string().orEmpty()
                    if (!res2.isSuccessful) throw IOException("Kaggle HTTP ${res2.code}: ${body2.take(200)}")
                    return body2
                }
            }
            if (!res.isSuccessful) throw IOException("Kaggle HTTP ${res.code}: ${body.take(220)}")
            return body
        }
    }

    private fun pushKernelWithAuth(username: String, token: String, jsonPayload: String) {
        val raw = executeKaggle(username, token) { auth ->
            Request.Builder()
                .url("https://www.kaggle.com/api/v1/kernels/push")
                .header("Authorization", auth)
                .header("Content-Type", "application/json")
                .post(jsonPayload.toRequestBody("application/json".toMediaType()))
                .build()
        }
        val err = runCatching { JSONObject(raw).optString("error") }.getOrDefault("")
        if (err.isNotBlank()) throw IOException("Kaggle Push failed: $err")
    }

    private fun fetchKernelStatus(username: String, token: String): JSONObject {
        val uEnc = URLEncoder.encode(username, "UTF-8")
        val raw = executeKaggle(username, token) { auth ->
            Request.Builder()
                .url("https://www.kaggle.com/api/v1/kernels/status?userName=$uEnc&kernelSlug=$KERNEL_SLUG")
                .header("Authorization", auth)
                .get()
                .build()
        }
        return JSONObject(raw)
    }

    private fun fetchKernelLogTail(username: String, token: String): String {
        val uEnc = URLEncoder.encode(username, "UTF-8")
        val raw = executeKaggle(username, token) { auth ->
            Request.Builder()
                .url("https://www.kaggle.com/api/v1/kernels/output?userName=$uEnc&kernelSlug=$KERNEL_SLUG")
                .header("Authorization", auth)
                .get()
                .build()
        }
        val logJson = JSONObject(raw).optString("logNullable")
        if (logJson.isBlank()) return ""
        val arr = runCatching { JSONArray(logJson) }.getOrNull() ?: return logJson.takeLast(240)
        val lines = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optString("stream_name") == "stdout") {
                    add(obj.optString("data").trim())
                }
            }
        }
        return lines.joinToString(" | ").takeLast(280)
    }

    private fun postRelayState(relayUrl: String, status: String, detail: String) {
        val body = JSONObject().apply {
            put("status", status)
            put("detail", detail)
        }.toString().toRequestBody("application/json".toMediaType())
        runCatching {
            client.newCall(Request.Builder().url(relayUrl).post(body).build()).execute().close()
        }
    }

    private fun pollRelay(channel: String): JSONObject? {
        val req = Request.Builder().url("$RELAY_BASE/$channel").get().build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return null
            val root = JSONObject(res.body?.string().orEmpty())
            if (!root.optBoolean("found", false)) return null
            return root.optJSONObject("data")
        }
    }

    private fun buildKernelPython(relayUrl: String): String = """
import os, re, sys, time, json, subprocess, urllib.request

RELAY_URL = "$relayUrl"

def report(status, detail="", url="", gpu="", error=""):
    payload = json.dumps({
        "status": status,
        "detail": detail,
        "url": url,
        "gpu": gpu,
        "error": error,
    }).encode("utf-8")
    try:
        req = urllib.request.Request(
            RELAY_URL, data=payload,
            headers={"Content-Type": "application/json"},
            method="POST",
        )
        urllib.request.urlopen(req, timeout=10).read()
    except Exception as e:
        print("Relay warn:", e, flush=True)

def run(cmd):
    return subprocess.run(cmd, shell=True, check=True)

import torch
if not torch.cuda.is_available():
    msg = "Kaggle Account Phone Verification தேவை! kaggle.com/settings-ல் Phone Verify செய்த பின்பே GPU & Internet ON ஆகும்."
    print(msg, flush=True)
    report("error", error=msg)
    sys.exit(1)

gpu_name = torch.cuda.get_device_name(0)
print("GPU:", gpu_name, flush=True)
report("booting", detail=f"GPU Ready: {gpu_name}. Checking internet...", gpu=gpu_name)

try:
    urllib.request.urlopen("https://huggingface.co", timeout=8)
except Exception as e:
    msg = f"Kaggle Internet OFF! Phone Verification & Internet ON தேவை: {e}"
    print(msg, flush=True)
    report("error", error=msg)
    sys.exit(1)

if not os.path.exists("/tmp/ComfyUI"):
    report("installing", detail=f"{gpu_name}: Cloning ComfyUI & cloudflared...", gpu=gpu_name)
    run("git clone -q https://github.com/comfyanonymous/ComfyUI /tmp/ComfyUI")
    run("pip install -q -r /tmp/ComfyUI/requirements.txt")

if not os.path.exists("/tmp/cloudflared"):
    run("curl -fsSL -o /tmp/cloudflared https://github.com/cloudflare/cloudflared/releases/latest/download/cloudflared-linux-amd64 && chmod +x /tmp/cloudflared")

ckpt = "/tmp/ComfyUI/models/checkpoints/RealVisXL_V5.0_fp16.safetensors"
if not os.path.exists(ckpt) or os.path.getsize(ckpt) < 1000000000:
    report("downloading_model", detail=f"{gpu_name}: Downloading RealVisXL V5.0 (~6.5 GB)...", gpu=gpu_name)
    run(f"curl -fSL -C - -o '{ckpt}' 'https://huggingface.co/SG161222/RealVisXL_V5.0/resolve/main/RealVisXL_V5.0_fp16.safetensors?download=true'")

report("starting_comfyui", detail=f"{gpu_name}: Starting ComfyUI server...", gpu=gpu_name)
comfy = subprocess.Popen(
    ["python", "main.py", "--listen", "0.0.0.0", "--port", "8188"],
    cwd="/tmp/ComfyUI",
    stdout=open("/tmp/comfy.log", "w"),
    stderr=subprocess.STDOUT,
)

ready = False
for _ in range(90):
    if comfy.poll() is not None:
        tail = open("/tmp/comfy.log").read()[-350:]
        report("error", error=f"ComfyUI crashed: {tail}")
        sys.exit(1)
    try:
        with urllib.request.urlopen("http://127.0.0.1:8188/system_stats", timeout=2) as r:
            if r.status == 200:
                ready = True
                break
    except Exception:
        pass
    time.sleep(2)

if not ready:
    report("error", error="ComfyUI port 8188 startup timeout")
    sys.exit(1)

report("starting_tunnel", detail=f"{gpu_name}: Opening Cloudflare tunnel...", gpu=gpu_name)
tunnel = subprocess.Popen(
    ["/tmp/cloudflared", "tunnel", "--url", "http://localhost:8188", "--no-autoupdate"],
    stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True,
)

url = None
for line in tunnel.stdout:
    m = re.search(r"https://[a-zA-Z0-9-]+\.trycloudflare\.com", line)
    if m:
        url = m.group(0)
        break

if not url:
    report("error", error="cloudflared failed to create tunnel URL")
    sys.exit(1)

for _ in range(15):
    try:
        with urllib.request.urlopen(url + "/system_stats", timeout=4) as r:
            if r.status == 200:
                break
    except Exception:
        time.sleep(2)

print("COMFYUI CLOUD URL:", url, flush=True)
report("ready", detail="Connected!", url=url, gpu=gpu_name)

while tunnel.poll() is None and comfy.poll() is None:
    time.sleep(90)
    report("ready", detail="Active", url=url, gpu=gpu_name)
""".trimIndent()
}
