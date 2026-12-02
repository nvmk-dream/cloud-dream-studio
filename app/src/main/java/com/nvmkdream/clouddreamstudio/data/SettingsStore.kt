package com.nvmkdream.clouddreamstudio.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("cloud_dream_prefs", Context.MODE_PRIVATE)
    private val outputsDir = File(context.filesDir, "outputs").apply { mkdirs() }
    private val historyFile = File(context.filesDir, "history.json")

    var hfToken: String
        get() = prefs.getString("hf_token", "")?.trim() ?: ""
        set(value) { prefs.edit().putString("hf_token", value.trim()).apply() }

    var comfyUrl: String
        get() = prefs.getString("comfy_url", "")?.trim()?.trimEnd('/') ?: ""
        set(value) { prefs.edit().putString("comfy_url", value.trim().trimEnd('/')).apply() }

    var preferredEngine: CloudEngine
        get() = runCatching {
            CloudEngine.valueOf(prefs.getString("engine", CloudEngine.HF_ZEROGPU.name)!!)
        }.getOrDefault(CloudEngine.HF_ZEROGPU)
        set(value) { prefs.edit().putString("engine", value.name).apply() }

    var kaggleUsername: String
        get() = prefs.getString("kaggle_username", "")?.trim() ?: ""
        set(value) { prefs.edit().putString("kaggle_username", value.trim()).apply() }

    var kaggleToken: String
        get() = prefs.getString("kaggle_token", "")?.trim() ?: ""
        set(value) { prefs.edit().putString("kaggle_token", value.trim()).apply() }

    var kaggleFastGpu: Boolean
        get() = prefs.getBoolean("kaggle_fast_gpu", true)
        set(value) { prefs.edit().putBoolean("kaggle_fast_gpu", value).apply() }

    fun newOutputFile(prefix: String, ext: String): File =
        File(outputsDir, "${prefix}_${System.currentTimeMillis()}.$ext")

    fun loadHistory(): List<GeneratedItem> {
        if (!historyFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(historyFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val path = o.optString("filePath")
                    if (path.isNotBlank() && File(path).exists()) {
                        add(
                            GeneratedItem(
                                id = o.optString("id"),
                                type = MediaType.valueOf(o.optString("type", MediaType.PHOTO.name)),
                                filePath = path,
                                prompt = o.optString("prompt"),
                                modelName = o.optString("modelName"),
                                createdAt = o.optLong("createdAt"),
                                telemetryLog = o.optString("telemetryLog", "")
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun addHistory(item: GeneratedItem): List<GeneratedItem> {
        val updated = (listOf(item) + loadHistory()).take(100)
        saveHistory(updated)
        return updated
    }

    fun deleteHistory(id: String): List<GeneratedItem> {
        val current = loadHistory()
        current.firstOrNull { it.id == id }?.let { runCatching { File(it.filePath).delete() } }
        val updated = current.filterNot { it.id == id }
        saveHistory(updated)
        return updated
    }

    private fun saveHistory(items: List<GeneratedItem>) {
        val arr = JSONArray()
        items.forEach {
            arr.put(
                JSONObject().apply {
                    put("id", it.id)
                    put("type", it.type.name)
                    put("filePath", it.filePath)
                    put("prompt", it.prompt)
                    put("modelName", it.modelName)
                    put("createdAt", it.createdAt)
                    put("telemetryLog", it.telemetryLog)
                }
            )
        }
        historyFile.writeText(arr.toString())
    }
}
