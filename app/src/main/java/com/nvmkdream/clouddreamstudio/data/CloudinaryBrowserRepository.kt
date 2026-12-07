package com.nvmkdream.clouddreamstudio.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class CloudFolderItem(
    val id: String,
    val name: String,
    val colorHex: String,
    val letter: String,
    val flatFolderPath: String? = null,
)

data class CloudStyleItem(
    val id: String,
    val name: String,
    val folderName: String,
)

data class CloudPhotoItem(
    val url: String,
    val thumbnailUrl: String,
    val publicId: String,
)

data class SavedAvatarShortcut(
    val label: String,
    val url: String,
)

object CloudinaryBrowserRepository {
    private const val API_BASE = "https://my-dream-women-v-3-0.onrender.com"
    private const val CLOUDINARY_CLOUD = "dazmrxsyc"

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .build()

    val quickFolders = listOf(
        CloudFolderItem("avatars", "Avatars", "#EC4899", "A", flatFolderPath = "my-girls/avatars"),
        CloudFolderItem("chips_image", "Chips Image", "#A855F7", "C", flatFolderPath = "my-girls/chips-image"),
        CloudFolderItem("common", "Common", "#06B6D4", "G", flatFolderPath = "my-girls/common"),
    )

    private val builtInCharacters = listOf(
        CloudFolderItem("kiruthika", "கிருத்திகா", "#FF6B9D", "கி"),
        CloudFolderItem("priya", "ப்ரியா", "#E91E63", "ப்"),
        CloudFolderItem("arya_machi", "லதா", "#FB8C00", "ல"),
        CloudFolderItem("lakshmi", "காவ்யா", "#8E24AA", "கா"),
        CloudFolderItem("divya", "திவ்யா மிஸ்", "#00897B", "தி"),
        CloudFolderItem("ramya_wife", "மனைவி ராம்யா", "#388E3C", "ரா"),
        CloudFolderItem("rani_mamiyar", "மாமியார் ராணி", "#5E35B1", "மா"),
        CloudFolderItem("sudha", "சுதா", "#00ACC1", "ச"),
        CloudFolderItem("anitha", "அனிதா", "#F4511E", "அ"),
        CloudFolderItem("malar", "மலர்", "#EC407A", "மல"),
        CloudFolderItem("sumathi", "சுமதி", "#FFA726", "சு"),
        CloudFolderItem("maithili", "மைதிலி", "#26A69A", "மை"),
        CloudFolderItem("selvi_wife", "மனைவி செல்வி", "#7CB342", "செ"),
        CloudFolderItem("janani_ex", "முன்னாள் காதலி ஜானனி", "#EF5350", "ஜ"),
        CloudFolderItem("kayal_machinichi", "மச்சினிச்சி கயல்", "#26C6DA", "க"),
        CloudFolderItem("geetha", "கீதா", "#1976D2", "கீ"),
    )

    val defaultStyles = listOf(
        CloudStyleItem("normal", "Normal", "normal"),
        CloudStyleItem("saree", "Saree", "saree"),
        CloudStyleItem("sleeping", "Sleeping", "sleeping"),
        CloudStyleItem("legs", "Legs", "legs"),
        CloudStyleItem("highslit", "High Slit", "highslit"),
        CloudStyleItem("cleavage", "Cleavage", "cleavage"),
        CloudStyleItem("seminude", "Semi Nude", "seminude"),
        CloudStyleItem("nude", "Nude", "nude"),
    )

    private fun httpGet(url: String): String? = runCatching {
        val req = Request.Builder().url(url).get().build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return null
            res.body?.string()
        }
    }.getOrNull()

    fun toThumbUrl(url: String, size: Int = 300): String {
        val marker = "/image/upload/"
        val idx = url.indexOf(marker)
        if (idx < 0) return url
        val after = url.substring(idx + marker.length)
        if (after.startsWith("w_") || after.startsWith("c_")) return url
        return url.substring(0, idx + marker.length) + "w_${size},h_${size},c_fill,q_auto,f_auto/" + after
    }

    private fun isDisplayableImage(url: String, publicId: String, resourceType: String): Boolean {
        if (resourceType.equals("raw", ignoreCase = true) || resourceType.equals("video", ignoreCase = true)) {
            return false
        }
        val lowUrl = url.lowercase()
        val lowId = publicId.lowercase()
        if (lowUrl.contains("/raw/upload/") || lowUrl.contains("/video/upload/")) return false
        if (lowId.startsWith("my-girls/meta/") || lowId.contains("/.folder_placeholder")) return false
        if (lowUrl.endsWith(".json") || lowUrl.endsWith(".txt") || lowUrl.endsWith(".mp4") || lowUrl.endsWith(".webm")) {
            return false
        }
        return url.startsWith("http://") || url.startsWith("https://")
    }

    suspend fun fetchCharacters(): List<CloudFolderItem> = withContext(Dispatchers.IO) {
        val out = linkedMapOf<String, CloudFolderItem>()
        builtInCharacters.forEach { out[it.id] = it }

        val raw = httpGet("$API_BASE/api/cloudinary/meta?key=custom_chars")
            ?: httpGet("https://res.cloudinary.com/$CLOUDINARY_CLOUD/raw/upload/my-girls/meta/custom_chars?_t=${System.currentTimeMillis()}")

        if (!raw.isNullOrBlank()) {
            runCatching {
                val arr: JSONArray? = when {
                    raw.trim().startsWith("[") -> JSONArray(raw)
                    else -> {
                        val obj = JSONObject(raw)
                        obj.optJSONArray("data") ?: obj.optJSONArray("value")
                    }
                }
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val id = o.optString("id").trim()
                        val name = o.optString("name").trim()
                        if (id.isNotEmpty() && name.isNotEmpty() && !out.containsKey(id)) {
                            out[id] = CloudFolderItem(
                                id = id,
                                name = name,
                                colorHex = o.optString("color").ifBlank { "#9333EA" },
                                letter = o.optString("letter").ifBlank { name.take(1).uppercase() }
                            )
                        }
                    }
                }
            }
        }
        out.values.toList()
    }

    suspend fun fetchPhotoStyles(): List<CloudStyleItem> = withContext(Dispatchers.IO) {
        val raw = httpGet("$API_BASE/api/photo-styles") ?: return@withContext defaultStyles
        runCatching {
            val arr = if (raw.trim().startsWith("[")) {
                JSONArray(raw)
            } else {
                val obj = JSONObject(raw)
                obj.optJSONArray("styles") ?: obj.optJSONArray("data")
            } ?: return@withContext defaultStyles

            val parsed = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { o.optString("key") }.trim()
                    val name = o.optString("name").ifBlank { id.replaceFirstChar { it.uppercase() } }.trim()
                    val folder = o.optString("folder").ifBlank { id }.trim()
                    val active = if (o.has("active")) o.optBoolean("active", true) else true
                    if (id.isNotEmpty() && active) {
                        add(CloudStyleItem(id = id, name = name, folderName = folder))
                    }
                }
            }
            if (parsed.isNotEmpty()) parsed else defaultStyles
        }.getOrDefault(defaultStyles)
    }

    suspend fun fetchSavedAvatars(charId: String): List<SavedAvatarShortcut> = withContext(Dispatchers.IO) {
        val metaKey = "persona_edit_$charId"
        val enc = URLEncoder.encode(metaKey, "UTF-8")
        val raw = httpGet("$API_BASE/api/cloudinary/meta?key=$enc")
            ?: httpGet("https://res.cloudinary.com/$CLOUDINARY_CLOUD/raw/upload/my-girls/meta/$enc?_t=${System.currentTimeMillis()}")
            ?: return@withContext emptyList()

        runCatching {
            val root = JSONObject(raw)
            val data = root.optJSONObject("data") ?: root.optJSONObject("value") ?: root
            val seen = linkedSetOf<String>()
            buildList {
                fun addSlot(label: String, key: String) {
                    val u = data.optString(key).trim()
                    if (u.startsWith("http") && seen.add(u)) {
                        add(SavedAvatarShortcut(label, u))
                    }
                }
                addSlot("Main", "avatarPhotoUri")
                addSlot("Normal", "normalAvatarUri")
                addSlot("Prasana", "presanaAvatarUri")
            }
        }.getOrDefault(emptyList())
    }

    private fun folderToTag(folder: String): String =
        folder.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')

    suspend fun listImages(folder: String): List<CloudPhotoItem> = withContext(Dispatchers.IO) {
        val enc = URLEncoder.encode(folder, "UTF-8")
        val seen = linkedSetOf<String>()
        val result = mutableListOf<CloudPhotoItem>()

        fun addItem(url: String, publicId: String, resourceType: String = "image") {
            if (!isDisplayableImage(url, publicId, resourceType)) return
            if (seen.add(url)) {
                result.add(
                    CloudPhotoItem(
                        url = url,
                        thumbnailUrl = toThumbUrl(url, 300),
                        publicId = publicId
                    )
                )
            }
        }

        // 1. Primary: Render backend /api/cloudinary/list
        val apiResp = httpGet("$API_BASE/api/cloudinary/list?folder=$enc")
        if (!apiResp.isNullOrBlank()) {
            runCatching {
                val arr = if (apiResp.trim().startsWith("[")) {
                    JSONArray(apiResp)
                } else {
                    val obj = JSONObject(apiResp)
                    obj.optJSONArray("images")
                        ?: obj.optJSONArray("resources")
                        ?: obj.optJSONArray("items")
                }
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val url = o.optString("secure_url").ifBlank { o.optString("url") }.trim()
                        val pid = o.optString("public_id").trim()
                        val rtype = o.optString("resource_type").ifBlank { "image" }
                        addItem(url, pid, rtype)
                    }
                }
            }
        }

        // 2. Fallback: Cloudinary tag JSON list (works even if Render is asleep)
        if (result.isEmpty()) {
            val tag = folderToTag(folder)
            val tagResp = httpGet("https://res.cloudinary.com/$CLOUDINARY_CLOUD/image/list/$tag.json?_t=${System.currentTimeMillis()}")
            if (!tagResp.isNullOrBlank()) {
                runCatching {
                    val arr = JSONObject(tagResp).optJSONArray("resources")
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            val pid = o.optString("public_id").trim()
                            val fmt = o.optString("format").ifBlank { "jpg" }
                            if (pid.isNotEmpty()) {
                                addItem(
                                    "https://res.cloudinary.com/$CLOUDINARY_CLOUD/image/upload/$pid.$fmt",
                                    pid,
                                    "image"
                                )
                            }
                        }
                    }
                }
            }
        }

        result
    }
}
