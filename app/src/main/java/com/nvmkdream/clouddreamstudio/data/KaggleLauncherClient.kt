package com.nvmkdream.clouddreamstudio.data

import android.util.Base64
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URI
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

data class KaggleLaunchResult(
    val url: String,
    val gpuName: String,
    val telemetryLog: String = ""
)

class KaggleLauncherClient {
    private val client = OkHttpClient.Builder()
        .dns(CloudDns)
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
        val startedMs = System.currentTimeMillis()
        val u = normalizeUsername(username)
        val t = token.trim()
        try {
            if (u.isBlank() || t.isBlank()) throw IllegalArgumentException("Kaggle Username மற்றும் Token இரண்டையும் போடுங்க!")
            val channel = channelFor(u, t)
            val data = pollRelay(channel) ?: throw IOException("Active Kaggle session இல்லை. முதலில் Start Free Kaggle GPU அழுத்துங்க.")
            val st = data.optString("status")
            val url = data.optString("url")
            val gpu = data.optString("gpu", "Kaggle GPU")
            val detail = data.optString("detail")
            val err = data.optString("error")
            if (st == "error" && err.isNotBlank()) throw IOException(err)
            if (url.startsWith("http")) {
                val host = runCatching { URI(url).host.orEmpty() }.getOrDefault(url)
                val log = buildString {
                    appendLine("[KAGGLE RELAY • ACTIVE]")
                    appendLine("Account: $u | Channel: $channel")
                    appendLine("GPU: $gpu | Status: $st ($detail)")
                    appendLine("URL: $url (Host=$host)")
                    append("Time: ${System.currentTimeMillis() - startedMs} ms")
                }
                Result.success(KaggleLaunchResult(url = url, gpuName = gpu, telemetryLog = log))
            } else {
                val hint = if (detail.isNotBlank()) " ($detail)" else ""
                throw IOException("Kaggle GPU இன்னும் தயாராகிறது (Status: $st$hint). சிறிது நேரம் கழித்து மீண்டும் try பண்ணுங்க.")
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (tErr: Throwable) {
            val errLog = buildString {
                appendLine("[KAGGLE RELAY • ERROR]")
                appendLine("Account: $u")
                appendLine("Error: ${tErr.javaClass.simpleName}: ${tErr.message}")
                append("Time: ${System.currentTimeMillis() - startedMs} ms")
            }
            Result.failure(TelemetryException(tErr.message ?: "Fetch URL failed", errLog, tErr))
        }
    }

    suspend fun launchKaggleGpu(
        username: String,
        token: String,
        fastGpu: Boolean = true,
        onStatus: (String) -> Unit
    ): Result<KaggleLaunchResult> = withContext(Dispatchers.IO) {
        val startedMs = System.currentTimeMillis()
        val u = normalizeUsername(username)
        val t = token.trim()
        val machineShape = if (fastGpu) "NvidiaTeslaP100" else "NvidiaTeslaT4"
        val gpuLabel = if (fastGpu) "Fast GPU (16GB)" else "T4 x2"
        var lastStage = "Initializing"

        try {
            if (u.isBlank() || t.isBlank()) {
                throw IllegalArgumentException("Kaggle Username மற்றும் API Token (KGAT_...) போடுங்க!")
            }

            val channel = channelFor(u, t)
            val relayUrl = "$RELAY_BASE/$channel"
            val runId = UUID.randomUUID().toString().replace("-", "").take(12)
            val pushTs = System.currentTimeMillis() - 5000L

            lastStage = "Preparing Relay"
            onStatus("Preparing relay channel...")
            postRelayState(relayUrl, runId, "dispatching", "Pushing to Kaggle $gpuLabel...")

            lastStage = "Pushing Kernel ($machineShape)"
            onStatus("Pushing GPU runner ($gpuLabel) to Kaggle ($u/$KERNEL_SLUG)...")
            val scriptText = buildKernelPython(relayUrl, runId)
            val pushBody = JSONObject().apply {
                put("slug", "$u/$KERNEL_SLUG")
                put("newTitle", KERNEL_SLUG)
                put("language", "python")
                put("kernelType", "script")
                put("isPrivate", true)
                put("enableGpu", true)
                put("enableTpu", false)
                put("enableInternet", true)
                put("machineShape", machineShape)
                put("datasetDataSources", JSONArray())
                put("competitionDataSources", JSONArray())
                put("kernelDataSources", JSONArray())
                put("categoryIds", JSONArray())
                put("text", scriptText)
            }.toString()

            pushKernelWithAuth(u, t, pushBody)
            onStatus("Kaggle $gpuLabel queued! Checking worker status...")

            val maxWaitMs = 15 * 60 * 1000L
            lastStage = "Kaggle Queue-வில் உள்ளது ($gpuLabel)..."
            var sawActiveRun = false
            var attempt = 0

            while (coroutineContext.isActive && (System.currentTimeMillis() - startedMs) < maxWaitMs) {
                delay(5000)
                attempt++
                val sec = ((System.currentTimeMillis() - startedMs) / 1000L).toInt()

                val relay = runCatching { pollRelay(channel) }.getOrNull()
                val relayRunId = relay?.optString("runId", "").orEmpty()
                val relayMatches = relay != null && (
                    relayRunId == runId ||
                        (relayRunId.isBlank() && relay.optLong("updatedAt", 0L) >= pushTs)
                    )

                if (relayMatches && relay != null) {
                    val st = relay.optString("status")
                    val detail = relay.optString("detail")
                    val err = relay.optString("error")
                    val url = relay.optString("url")
                    val gpu = relay.optString("gpu", "Kaggle GPU")

                    when (st) {
                        "ready" -> if (url.startsWith("http")) {
                            val elapsed = System.currentTimeMillis() - startedMs
                            val log = buildString {
                                appendLine("[KAGGLE LAUNCHER • READY]")
                                appendLine("Account: $u/$KERNEL_SLUG ($machineShape)")
                                appendLine("GPU: $gpu")
                                appendLine("Tunnel URL: $url")
                                appendLine("Relay: $channel (runId=$runId)")
                                append("Time: $elapsed ms")
                            }
                            return@withContext Result.success(
                                KaggleLaunchResult(url = url, gpuName = gpu, telemetryLog = log)
                            )
                        }
                        "error" -> {
                            throw IOException(err.ifBlank { "Kaggle GPU setup failed" })
                        }
                        "dispatching" -> {
                            // Let live Kaggle kernel status refine queued vs running below
                        }
                        else -> if (detail.isNotBlank()) {
                            lastStage = detail
                        }
                    }
                }

                if (attempt == 1 || attempt % 2 == 0) {
                    val kStatus = runCatching { fetchKernelStatus(u, t) }.getOrNull()
                    if (kStatus != null) {
                        val ks = kStatus.optString("status").lowercase()
                        val failMsg = kStatus.optString("failureMessage")
                        if (failMsg.isNotBlank()) {
                            throw IOException("Kaggle Error: $failMsg")
                        }
                        when (ks) {
                            "queued" -> {
                                sawActiveRun = true
                                if (lastStage.startsWith("Kaggle Queue") || lastStage.startsWith("Pushing")) {
                                    lastStage = if (!fastGpu && sec >= 60) {
                                        "Kaggle T4 x2 Queue busy-ஆக உள்ளது (${sec}s). Fast GPU mode try பண்ணலாம்."
                                    } else {
                                        "Kaggle Queue-வில் உள்ளது ($gpuLabel slot-க்கு wait ஆகிறது)..."
                                    }
                                }
                            }
                            "running" -> {
                                sawActiveRun = true
                                if (lastStage.startsWith("Kaggle Queue") || lastStage.startsWith("Pushing")) {
                                    lastStage = "Kaggle GPU Running! Booting environment..."
                                }
                            }
                            "error", "cancelacknowledged", "complete" -> {
                                if (sawActiveRun || sec >= 25) {
                                    val logTail = runCatching { fetchKernelLogTail(u, t) }.getOrDefault("")
                                    if (logTail.isNotBlank()) {
                                        throw IOException(logTail)
                                    }
                                    throw IOException("Kaggle kernel stopped ($ks). Check Phone Verification or Active Events on kaggle.com.")
                                }
                            }
                        }
                    }
                }

                onStatus("$lastStage (${sec}s)")
            }

            throw IOException("Kaggle startup timed out (15 mins). Active Events check பண்ணுங்க அல்லது Fetch URL அழுத்துங்க.")
        } catch (ce: CancellationException) {
            throw ce
        } catch (tErr: Throwable) {
            val elapsed = System.currentTimeMillis() - startedMs
            val logTail = runCatching {
                if (u.isNotBlank() && t.isNotBlank()) fetchKernelLogTail(u, t) else ""
            }.getOrDefault("")
            val errLog = buildString {
                appendLine("[KAGGLE LAUNCHER • ERROR]")
                appendLine("Account: $u/$KERNEL_SLUG | Mode: $gpuLabel ($machineShape)")
                appendLine("Last Stage: $lastStage")
                appendLine("Error: ${tErr.javaClass.simpleName}: ${tErr.message}")
                if (logTail.isNotBlank()) appendLine("Kaggle Log: $logTail")
                append("Time: $elapsed ms")
            }
            Result.failure(TelemetryException(tErr.message ?: "Kaggle launch failed", errLog, tErr))
        }
    }

    private fun authHeader(username: String, token: String, forceBasic: Boolean): String {
        val cleanTok = token.trim()
        return if (!forceBasic && (cleanTok.startsWith("KGAT_") || !cleanTok.contains(":"))) {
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
        if (err.isNotBlank()) {
            if (err.contains("Maximum batch GPU session count", ignoreCase = true)) {
                throw IOException("$err (kaggle.com -> கீழே இடதுபுறம் Active Events-இல் பழைய GPU session-ஐ Stop செய்துவிட்டு try பண்ணுங்க!)")
            }
            throw IOException("Kaggle Push failed: $err")
        }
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

    private fun postRelayState(relayUrl: String, runId: String, status: String, detail: String) {
        val body = JSONObject().apply {
            put("runId", runId)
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

    private fun buildKernelPython(relayUrl: String, runId: String): String = """
import os, re, sys, time, json, subprocess, urllib.request

RELAY_URL = "$relayUrl"
RUN_ID = "$runId"

def report(status, detail="", url="", gpu="", error=""):
    payload = json.dumps({
        "runId": RUN_ID,
        "status": status,
        "detail": detail,
        "url": url,
        "gpu": gpu,
        "error": error,
    }).encode("utf-8")
    for attempt in range(3):
        try:
            req = urllib.request.Request(
                RELAY_URL, data=payload,
                headers={"Content-Type": "application/json"},
                method="POST",
            )
            urllib.request.urlopen(req, timeout=25).read()
            return
        except Exception as e:
            if attempt == 2:
                print("Relay warn:", e, flush=True)
            else:
                time.sleep(2)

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
    urllib.request.urlopen("https://huggingface.co", timeout=10)
except Exception as e:
    msg = f"Kaggle Internet OFF! Phone Verification & Internet ON தேவை: {e}"
    print(msg, flush=True)
    report("error", error=msg)
    sys.exit(1)

if not os.path.exists("/tmp/ComfyUI"):
    report("installing", detail=f"{gpu_name}: Cloning ComfyUI...", gpu=gpu_name)
    run("git clone -q https://github.com/comfyanonymous/ComfyUI /tmp/ComfyUI")
    report("installing", detail=f"{gpu_name}: Installing ComfyUI packages...", gpu=gpu_name)
    run("pip install -q -r /tmp/ComfyUI/requirements.txt")

if not os.path.exists("/tmp/cloudflared"):
    report("installing", detail=f"{gpu_name}: Downloading Cloudflare tunnel...", gpu=gpu_name)
    run("curl -fsSL -o /tmp/cloudflared https://github.com/cloudflare/cloudflared/releases/latest/download/cloudflared-linux-amd64 && chmod +x /tmp/cloudflared")

ckpt = "/tmp/ComfyUI/models/checkpoints/RealVisXL_V5.0_fp16.safetensors"
model_url = "https://huggingface.co/SG161222/RealVisXL_V5.0/resolve/main/RealVisXL_V5.0_fp16.safetensors?download=true"
if not os.path.exists(ckpt) or os.path.getsize(ckpt) < 6000000000:
    expected_bytes = 6938000000
    try:
        head_req = urllib.request.Request(model_url, method="HEAD")
        with urllib.request.urlopen(head_req, timeout=10) as hr:
            cl = hr.headers.get("Content-Length")
            if cl and int(cl) > 1000000000:
                expected_bytes = int(cl)
    except Exception:
        pass
    report("downloading_model", detail=f"{gpu_name}: Downloading RealVisXL V5.0 (0%)...", gpu=gpu_name)
    dl = subprocess.Popen(["curl", "-fSL", "-C", "-", "-o", ckpt, model_url])
    while dl.poll() is None:
        time.sleep(5)
        if os.path.exists(ckpt):
            cur = os.path.getsize(ckpt)
            pct = min(99, int(cur * 100 / expected_bytes))
            gb_cur = cur / (1024 ** 3)
            gb_tot = expected_bytes / (1024 ** 3)
            report("downloading_model", detail=f"{gpu_name}: Downloading RealVisXL V5.0: {pct}% ({gb_cur:.1f}/{gb_tot:.1f} GB)", gpu=gpu_name)
    if dl.returncode != 0:
        report("error", error=f"Model download failed (exit {dl.returncode})")
        sys.exit(1)

lora_dir = "/tmp/ComfyUI/models/loras"
os.makedirs(lora_dir, exist_ok=True)
lora_path = f"{lora_dir}/SDXL-nidani-indian-woman.safetensors"
lora_url = "https://huggingface.co/nirbhayfaaya/Lora-Pretrained/resolve/main/SDXL-nidani-indian-woman.safetensors?download=true"
if not os.path.exists(lora_path) or os.path.getsize(lora_path) < 1000000:
    report("downloading_model", detail=f"{gpu_name}: Downloading Indian Portrait LoRA...", gpu=gpu_name)
    subprocess.run(["curl", "-fSL", "-C", "-", "-o", lora_path, lora_url], check=False)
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

def start_tunnel_with_pattern(cmd, pattern, wait_sec=22):
    proc = subprocess.Popen(cmd, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
    t0 = time.time()
    lines = []
    found_url = None
    while time.time() - t0 < wait_sec:
        line = proc.stdout.readline()
        if not line:
            if proc.poll() is not None:
                break
            time.sleep(0.2)
            continue
        lines.append(line.strip())
        m = re.search(pattern, line)
        if m:
            found_url = m.group(0)
            break
    if found_url:
        for _ in range(15):
            try:
                with urllib.request.urlopen(found_url + "/system_stats", timeout=4) as r:
                    if r.status == 200:
                        return proc, found_url, "\n".join(lines[-6:])
            except Exception:
                time.sleep(2)
        return proc, found_url, "\n".join(lines[-6:])
    try:
        proc.kill()
    except Exception:
        pass
    return None, None, " | ".join(lines[-5:])

tunnel = None
url = None
last_err = ""

for cf_try in range(1, 4):
    report("starting_tunnel", detail=f"{gpu_name}: Opening Cloudflare tunnel (try {cf_try}/3)...", gpu=gpu_name)
    tunnel, url, cf_log = start_tunnel_with_pattern(
        ["/tmp/cloudflared", "tunnel", "--protocol", "http2", "--edge-ip-version", "4", "--url", "http://127.0.0.1:8188", "--no-autoupdate"],
        r"https://[a-zA-Z0-9-]+\.trycloudflare\.com",
        wait_sec=22,
    )
    if url:
        break
    last_err = f"Cloudflare try {cf_try}: {cf_log[-180:]}"
    time.sleep(3 * cf_try)

if not url:
    report("starting_tunnel", detail=f"{gpu_name}: Cloudflare busy (429), switching to localhost.run...", gpu=gpu_name)
    tunnel, url, lhr_log = start_tunnel_with_pattern(
        ["ssh", "-o", "StrictHostKeyChecking=no", "-o", "ServerAliveInterval=15", "-R", "80:127.0.0.1:8188", "nokey@localhost.run"],
        r"https://[a-zA-Z0-9.-]+\.lhr\.life",
        wait_sec=25,
    )
    if not url:
        last_err = f"{last_err} | lhr: {lhr_log[-150:]}"

if not url or tunnel is None:
    report("error", error=f"Tunnel failed: {last_err[:320]}")
    sys.exit(1)

print("COMFYUI CLOUD URL:", url, flush=True)
report("ready", detail="Connected!", url=url, gpu=gpu_name)

while tunnel.poll() is None and comfy.poll() is None:
    time.sleep(60)
    report("ready", detail="Active", url=url, gpu=gpu_name)
""".trimIndent()
}
