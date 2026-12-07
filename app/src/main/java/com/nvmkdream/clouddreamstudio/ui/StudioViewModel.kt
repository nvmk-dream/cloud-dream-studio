package com.nvmkdream.clouddreamstudio.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nvmkdream.clouddreamstudio.data.AspectPreset
import com.nvmkdream.clouddreamstudio.data.CloudEngine
import com.nvmkdream.clouddreamstudio.data.ComfyUiClient
import com.nvmkdream.clouddreamstudio.data.GeneratedItem
import com.nvmkdream.clouddreamstudio.data.GradioSpaceClient
import com.nvmkdream.clouddreamstudio.data.HfPhotoModel
import com.nvmkdream.clouddreamstudio.data.HfVideoModel
import com.nvmkdream.clouddreamstudio.data.KaggleLauncherClient
import com.nvmkdream.clouddreamstudio.data.MediaType
import com.nvmkdream.clouddreamstudio.data.PhotoMode
import com.nvmkdream.clouddreamstudio.data.PromptChip
import com.nvmkdream.clouddreamstudio.data.PromptPresets
import com.nvmkdream.clouddreamstudio.data.SettingsStore
import com.nvmkdream.clouddreamstudio.data.TelemetryException
import com.nvmkdream.clouddreamstudio.util.MediaSaver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

enum class StudioTab { PHOTO, VIDEO, GALLERY, SETTINGS }

data class StudioUiState(
    val activeTab: StudioTab = StudioTab.PHOTO,
    val engine: CloudEngine = CloudEngine.HF_ZEROGPU,
    val photoMode: PhotoMode = PhotoMode.TEXT_TO_PHOTO,
    val hfPhotoModel: HfPhotoModel = HfPhotoModel.Z_IMAGE_TURBO,
    val hfVideoModel: HfVideoModel = HfVideoModel.WAN_22_LIGHTNING,
    val aspect: AspectPreset = AspectPreset.PORTRAIT_3_4,
    val prompt: String = "",
    val negativePrompt: String = "blurry, deformed hands, extra fingers, plastic skin, watermark, low quality",
    val steps: Int = 8,
    val seedInput: String = "",
    val denoise: Float = 0.60f,
    val img2ImgSourcePath: String? = null,
    val bridgeCharacterName: String? = null,
    val faceSamplePath: String? = null,
    val dressSamplePath: String? = null,
    val loadingFaceSample: Boolean = false,
    val loadingDressSample: Boolean = false,
    val loadingImg2Img: Boolean = false,
    val isGeneratingPhoto: Boolean = false,
    val photoStatus: String = "",
    val latestPhotoPath: String? = null,
    val latestPhotoLog: String = "",
    val latestPhotoLogIsError: Boolean = false,
    val videoSourcePath: String? = null,
    val motionPrompt: String = "natural gentle smile, soft breeze moving hair and saree pallu, cinematic DSLR depth of field, smooth natural motion",
    val videoDuration: Float = 3.5f,
    val isGeneratingVideo: Boolean = false,
    val videoStatus: String = "",
    val latestVideoPath: String? = null,
    val latestVideoLog: String = "",
    val latestVideoLogIsError: Boolean = false,
    val hfTokenInput: String = "",
    val hfTokenStatus: String = "",
    val testingHf: Boolean = false,
    val comfyUrlInput: String = "",
    val comfyStatus: String = "",
    val testingComfy: Boolean = false,
    val kaggleUsernameInput: String = "",
    val kaggleTokenInput: String = "",
    val kaggleFastGpu: Boolean = true,
    val launchingKaggle: Boolean = false,
    val kaggleStatus: String = "",
    val latestCloudLog: String = "",
    val latestCloudLogIsError: Boolean = false,
    val customPromptChips: List<PromptChip> = emptyList(),
    val customNegativeChips: List<PromptChip> = emptyList(),
    val history: List<GeneratedItem> = emptyList(),
    val toastMessage: String? = null
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {
    private val store = SettingsStore(application)
    private val gradio = GradioSpaceClient()
    private val comfy = ComfyUiClient()
    private val kaggleLauncher = KaggleLauncherClient()
    private var kaggleLaunchJob: Job? = null

    private val _ui = MutableStateFlow(
        StudioUiState(
            engine = store.preferredEngine,
            prompt = store.savedPrompt,
            negativePrompt = store.savedNegativePrompt,
            motionPrompt = store.savedMotionPrompt,
            hfTokenInput = store.hfToken,
            comfyUrlInput = store.comfyUrl,
            kaggleUsernameInput = store.kaggleUsername,
            kaggleTokenInput = store.kaggleToken,
            kaggleFastGpu = store.kaggleFastGpu,
            customPromptChips = store.loadCustomPromptChips(),
            customNegativeChips = store.loadCustomNegativeChips(),
            history = store.loadHistory()
        )
    )
    val ui: StateFlow<StudioUiState> = _ui.asStateFlow()

    fun selectTab(tab: StudioTab) = _ui.update { it.copy(activeTab = tab) }
    fun clearToast() = _ui.update { it.copy(toastMessage = null) }
    fun showToast(msg: String) = _ui.update { it.copy(toastMessage = msg) }

    fun setEngine(engine: CloudEngine) {
        store.preferredEngine = engine
        _ui.update { it.copy(engine = engine) }
    }

    fun setPhotoMode(mode: PhotoMode) {
        _ui.update {
            val nextModel = if (mode == PhotoMode.PHOTO_TO_PHOTO) {
                HfPhotoModel.FLUX_KONTEXT_EDIT
            } else if (it.hfPhotoModel == HfPhotoModel.FLUX_KONTEXT_EDIT) {
                HfPhotoModel.Z_IMAGE_TURBO
            } else {
                it.hfPhotoModel
            }
            it.copy(photoMode = mode, hfPhotoModel = nextModel, steps = nextModel.defaultSteps)
        }
    }

    fun setHfPhotoModel(model: HfPhotoModel) {
        _ui.update {
            it.copy(
                hfPhotoModel = model,
                photoMode = if (model.isImg2Img) PhotoMode.PHOTO_TO_PHOTO else PhotoMode.TEXT_TO_PHOTO,
                steps = model.defaultSteps
            )
        }
    }

    fun setHfVideoModel(model: HfVideoModel) = _ui.update { it.copy(hfVideoModel = model) }
    fun setAspect(aspect: AspectPreset) = _ui.update { it.copy(aspect = aspect) }
    fun setPrompt(text: String) {
        store.savedPrompt = text
        _ui.update { it.copy(prompt = text) }
    }

    fun setNegativePrompt(text: String) {
        store.savedNegativePrompt = text
        _ui.update { it.copy(negativePrompt = text) }
    }

    fun setSteps(steps: Int) = _ui.update { it.copy(steps = steps) }
    fun setSeedInput(seed: String) = _ui.update { it.copy(seedInput = seed.filter { ch -> ch.isDigit() }) }
    fun setDenoise(d: Float) = _ui.update { it.copy(denoise = d) }

    fun setMotionPrompt(text: String) {
        store.savedMotionPrompt = text
        _ui.update { it.copy(motionPrompt = text) }
    }

    fun toggleShotSizeChip(tag: String) {
        _ui.update {
            val updated = PromptPresets.toggleExclusiveGroupTag(it.prompt, PromptPresets.SHOT_SIZE_TAGS, tag)
            store.savedPrompt = updated
            it.copy(prompt = updated)
        }
    }

    fun togglePromptChip(tag: String) {
        _ui.update {
            val updated = PromptPresets.toggleTag(it.prompt, tag)
            store.savedPrompt = updated
            it.copy(prompt = updated)
        }
    }

    fun addCustomPromptChip(label: String, tag: String) {
        val cleanTag = tag.trim()
        if (cleanTag.isBlank()) return
        val cleanLabel = label.trim().ifBlank { cleanTag }
        val current = store.loadCustomPromptChips().toMutableList()
        if (current.none { it.tag.equals(cleanTag, ignoreCase = true) }) {
            current.add(0, PromptChip(label = cleanLabel, tag = cleanTag, isCustom = true))
            store.saveCustomPromptChips(current)
        }
        _ui.update {
            it.copy(
                customPromptChips = current,
                toastMessage = "Added '$cleanLabel' (tap × or long-press to remove)"
            )
        }
    }

    fun deleteCustomPromptChip(tag: String) {
        val updated = store.loadCustomPromptChips().filterNot { it.tag.equals(tag, ignoreCase = true) }
        store.saveCustomPromptChips(updated)
        _ui.update { it.copy(customPromptChips = updated, toastMessage = "Custom chip removed") }
    }

    fun toggleNegativeChip(tag: String) {
        _ui.update {
            val updated = PromptPresets.toggleTag(it.negativePrompt, tag)
            store.savedNegativePrompt = updated
            it.copy(negativePrompt = updated)
        }
    }

    fun addCustomNegativeChip(label: String, tag: String) {
        val cleanTag = tag.trim()
        if (cleanTag.isBlank()) return
        val cleanLabel = label.trim().ifBlank { cleanTag }
        val current = store.loadCustomNegativeChips().toMutableList()
        if (current.none { it.tag.equals(cleanTag, ignoreCase = true) }) {
            current.add(0, PromptChip(label = cleanLabel, tag = cleanTag, isCustom = true))
            store.saveCustomNegativeChips(current)
        }
        _ui.update {
            it.copy(
                customNegativeChips = current,
                toastMessage = "Added negative '$cleanLabel' (tap × or long-press to remove)"
            )
        }
    }

    fun deleteCustomNegativeChip(tag: String) {
        val updated = store.loadCustomNegativeChips().filterNot { it.tag.equals(tag, ignoreCase = true) }
        store.saveCustomNegativeChips(updated)
        _ui.update { it.copy(customNegativeChips = updated, toastMessage = "Negative chip removed") }
    }
    fun setVideoDuration(sec: Float) = _ui.update { it.copy(videoDuration = sec) }
    fun setHfTokenInput(t: String) = _ui.update { it.copy(hfTokenInput = t) }
    fun setComfyUrlInput(u: String) = _ui.update { it.copy(comfyUrlInput = u) }
    fun setKaggleUsernameInput(u: String) = _ui.update { it.copy(kaggleUsernameInput = u) }
    fun setKaggleTokenInput(t: String) = _ui.update { it.copy(kaggleTokenInput = t) }
    fun setKaggleFastGpu(fast: Boolean) {
        store.kaggleFastGpu = fast
        _ui.update { it.copy(kaggleFastGpu = fast) }
    }

    fun appendStyleTag(tag: String) = togglePromptChip(tag)

    fun setImg2ImgUri(uri: Uri) {
        val file = MediaSaver.copyUriToCacheFile(getApplication(), uri, "img2img_${System.currentTimeMillis()}.jpg")
        if (file != null) {
            _ui.update { it.copy(img2ImgSourcePath = file.absolutePath, photoMode = PhotoMode.PHOTO_TO_PHOTO) }
        }
    }

    fun setFaceSampleUri(uri: Uri) {
        val file = MediaSaver.copyUriToCacheFile(getApplication(), uri, "face_sample_${System.currentTimeMillis()}.jpg")
        if (file != null) {
            _ui.update { it.copy(faceSamplePath = file.absolutePath, loadingFaceSample = false) }
        }
    }

    fun clearFaceSample() {
        _ui.update { it.copy(faceSamplePath = null, loadingFaceSample = false) }
    }

    fun setDressSampleUri(uri: Uri) {
        val file = MediaSaver.copyUriToCacheFile(getApplication(), uri, "dress_sample_${System.currentTimeMillis()}.jpg")
        if (file != null) {
            _ui.update { it.copy(dressSamplePath = file.absolutePath, loadingDressSample = false) }
        }
    }

    fun clearDressSample() {
        _ui.update { it.copy(dressSamplePath = null, loadingDressSample = false) }
    }

    fun setFaceSampleUrl(url: String) {
        val clean = url.trim()
        if (clean.isEmpty()) return
        _ui.update { it.copy(loadingFaceSample = true) }
        viewModelScope.launch {
            val file = resolveUrlOrUriToCache(clean, "cloud_face_${System.currentTimeMillis()}.jpg")
            _ui.update {
                if (file != null) {
                    it.copy(faceSamplePath = file.absolutePath, loadingFaceSample = false, toastMessage = "Face sample loaded from Cloud ✓")
                } else {
                    it.copy(loadingFaceSample = false, toastMessage = "Could not download Face sample from Cloud")
                }
            }
        }
    }

    fun setDressSampleUrl(url: String) {
        val clean = url.trim()
        if (clean.isEmpty()) return
        _ui.update { it.copy(loadingDressSample = true) }
        viewModelScope.launch {
            val file = resolveUrlOrUriToCache(clean, "cloud_dress_${System.currentTimeMillis()}.jpg")
            _ui.update {
                if (file != null) {
                    it.copy(dressSamplePath = file.absolutePath, loadingDressSample = false, toastMessage = "Dress sample loaded from Cloud ✓")
                } else {
                    it.copy(loadingDressSample = false, toastMessage = "Could not download Dress sample from Cloud")
                }
            }
        }
    }

    fun setImg2ImgUrl(url: String) {
        val clean = url.trim()
        if (clean.isEmpty()) return
        _ui.update { it.copy(loadingImg2Img = true, photoMode = PhotoMode.PHOTO_TO_PHOTO) }
        viewModelScope.launch {
            val file = resolveUrlOrUriToCache(clean, "cloud_img2img_${System.currentTimeMillis()}.jpg")
            _ui.update {
                if (file != null) {
                    it.copy(img2ImgSourcePath = file.absolutePath, loadingImg2Img = false, photoMode = PhotoMode.PHOTO_TO_PHOTO, toastMessage = "Reference photo loaded from Cloud ✓")
                } else {
                    it.copy(loadingImg2Img = false, toastMessage = "Could not download reference photo from Cloud")
                }
            }
        }
    }

    fun useDressSampleAsImg2Img() {
        val path = _ui.value.dressSamplePath ?: return
        _ui.update {
            it.copy(
                activeTab = StudioTab.PHOTO,
                photoMode = PhotoMode.PHOTO_TO_PHOTO,
                hfPhotoModel = HfPhotoModel.FLUX_KONTEXT_EDIT,
                steps = HfPhotoModel.FLUX_KONTEXT_EDIT.defaultSteps,
                img2ImgSourcePath = path,
                toastMessage = "Dress sample set as Photo-to-Photo reference"
            )
        }
    }

    fun useFaceSampleAsImg2Img() {
        val path = _ui.value.faceSamplePath ?: return
        _ui.update {
            it.copy(
                activeTab = StudioTab.PHOTO,
                photoMode = PhotoMode.PHOTO_TO_PHOTO,
                hfPhotoModel = HfPhotoModel.FLUX_KONTEXT_EDIT,
                steps = HfPhotoModel.FLUX_KONTEXT_EDIT.defaultSteps,
                img2ImgSourcePath = path,
                toastMessage = "Face sample set as Photo-to-Photo reference"
            )
        }
    }

    fun applyBridgeExtras(
        prompt: String?,
        faceUrl: String?,
        dressUrl: String?,
        characterName: String?
    ) {
        val cleanPrompt = prompt?.trim().orEmpty()
        val cleanChar = characterName?.trim()?.ifEmpty { null }
        if (cleanPrompt.isNotEmpty()) {
            store.savedPrompt = cleanPrompt
        }
        _ui.update {
            it.copy(
                activeTab = StudioTab.PHOTO,
                prompt = if (cleanPrompt.isNotEmpty()) cleanPrompt else it.prompt,
                bridgeCharacterName = cleanChar ?: it.bridgeCharacterName,
                loadingFaceSample = !faceUrl.isNullOrBlank(),
                loadingDressSample = !dressUrl.isNullOrBlank(),
                toastMessage = when {
                    cleanChar != null && cleanPrompt.isNotEmpty() -> "$cleanChar prompt & samples loaded ✨"
                    cleanPrompt.isNotEmpty() -> "Prompt loaded from My Dream Women ✨"
                    else -> "Character samples loading..."
                }
            )
        }
        if (!faceUrl.isNullOrBlank()) {
            viewModelScope.launch {
                val file = resolveUrlOrUriToCache(faceUrl.trim(), "bridge_face_${System.currentTimeMillis()}.jpg")
                _ui.update {
                    it.copy(
                        faceSamplePath = file?.absolutePath ?: it.faceSamplePath,
                        loadingFaceSample = false
                    )
                }
            }
        }
        if (!dressUrl.isNullOrBlank()) {
            viewModelScope.launch {
                val file = resolveUrlOrUriToCache(dressUrl.trim(), "bridge_dress_${System.currentTimeMillis()}.jpg")
                _ui.update {
                    it.copy(
                        dressSamplePath = file?.absolutePath ?: it.dressSamplePath,
                        img2ImgSourcePath = file?.absolutePath ?: it.img2ImgSourcePath,
                        loadingDressSample = false
                    )
                }
            }
        }
    }

    private suspend fun resolveUrlOrUriToCache(raw: String, filename: String): File? = withContext(Dispatchers.IO) {
        try {
            when {
                raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true) -> {
                    val conn = (URL(raw).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 15000
                        readTimeout = 25000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "CloudDreamStudio/1.0")
                    }
                    try {
                        if (conn.responseCode !in 200..299) return@withContext null
                        val outFile = File(getApplication<Application>().cacheDir, filename)
                        conn.inputStream.use { input ->
                            outFile.outputStream().use { output -> input.copyTo(output) }
                        }
                        if (outFile.exists() && outFile.length() > 0L) outFile else null
                    } finally {
                        conn.disconnect()
                    }
                }
                raw.startsWith("file://", ignoreCase = true) -> {
                    val src = File(Uri.parse(raw).path ?: return@withContext null)
                    if (!src.exists()) return@withContext null
                    val outFile = File(getApplication<Application>().cacheDir, filename)
                    src.copyTo(outFile, overwrite = true)
                    outFile
                }
                raw.startsWith("/") -> {
                    val src = File(raw)
                    if (!src.exists()) return@withContext null
                    val outFile = File(getApplication<Application>().cacheDir, filename)
                    src.copyTo(outFile, overwrite = true)
                    outFile
                }
                else -> {
                    MediaSaver.copyUriToCacheFile(getApplication(), Uri.parse(raw), filename)
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun setVideoSourceUri(uri: Uri) {
        val file = MediaSaver.copyUriToCacheFile(getApplication(), uri, "vid_src_${System.currentTimeMillis()}.jpg")
        if (file != null) {
            _ui.update { it.copy(videoSourcePath = file.absolutePath) }
        }
    }

    fun sendPhotoToImg2Img(path: String) {
        _ui.update {
            it.copy(
                activeTab = StudioTab.PHOTO,
                photoMode = PhotoMode.PHOTO_TO_PHOTO,
                hfPhotoModel = HfPhotoModel.FLUX_KONTEXT_EDIT,
                steps = HfPhotoModel.FLUX_KONTEXT_EDIT.defaultSteps,
                img2ImgSourcePath = path
            )
        }
    }

    fun sendPhotoToVideo(path: String) {
        _ui.update {
            it.copy(
                activeTab = StudioTab.VIDEO,
                videoSourcePath = path
            )
        }
    }

    fun handleDeepLinkUrl(comfyUrl: String) {
        val clean = comfyUrl.trim().trimEnd('/')
        if (!clean.startsWith("http")) return
        store.comfyUrl = clean
        store.preferredEngine = CloudEngine.COMFY_CLOUD
        _ui.update {
            it.copy(
                comfyUrlInput = clean,
                engine = CloudEngine.COMFY_CLOUD,
                toastMessage = "ComfyUI Cloud URL auto-connected!"
            )
        }
        testComfyConnection()
    }

    fun saveAndTestHfToken() {
        val token = _ui.value.hfTokenInput.trim()
        store.hfToken = token
        if (token.isBlank()) {
            _ui.update { it.copy(hfTokenStatus = "Token cleared", toastMessage = "HF Token cleared") }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(testingHf = true, hfTokenStatus = "Testing...") }
            val res = gradio.verifyHfToken(token)
            _ui.update {
                res.fold(
                    onSuccess = { info ->
                        it.copy(
                            testingHf = false,
                            hfTokenStatus = "OK: $info",
                            latestCloudLog = "[HF TOKEN • VERIFIED]\nAccount: $info",
                            latestCloudLogIsError = false,
                            toastMessage = "HF Connected: $info"
                        )
                    },
                    onFailure = { e ->
                        it.copy(
                            testingHf = false,
                            hfTokenStatus = "Error: ${e.message}",
                            latestCloudLog = "[HF TOKEN • ERROR]\nError: ${e.message}",
                            latestCloudLogIsError = true
                        )
                    }
                )
            }
        }
    }

    fun saveAndTestComfyUrl() {
        val url = ComfyUiClient.normalizeUrl(_ui.value.comfyUrlInput)
        store.comfyUrl = url
        _ui.update { it.copy(comfyUrlInput = url) }
        testComfyConnection()
    }

    fun startKaggleGpuAuto() {
        if (_ui.value.launchingKaggle) return
        val user = KaggleLauncherClient.normalizeUsername(_ui.value.kaggleUsernameInput)
        val tok = _ui.value.kaggleTokenInput.trim()
        val fastGpu = _ui.value.kaggleFastGpu
        store.kaggleUsername = user
        store.kaggleToken = tok
        _ui.update { it.copy(kaggleUsernameInput = user) }
        if (user.isBlank() || tok.isBlank()) {
            _ui.update { it.copy(kaggleStatus = "Error: Kaggle Username & Token (KGAT_...) போடுங்க!") }
            return
        }
        kaggleLaunchJob?.cancel()
        kaggleLaunchJob = viewModelScope.launch {
            try {
                _ui.update {
                    it.copy(
                        launchingKaggle = true,
                        kaggleStatus = "Starting Kaggle GPU session...",
                        latestCloudLog = "[KAGGLE LAUNCHER • STARTING]\nAccount: $user\nMode: ${if (fastGpu) "Fast GPU (NvidiaTeslaP100)" else "T4 x2 (NvidiaTeslaT4)"}",
                        latestCloudLogIsError = false
                    )
                }
                val res = kaggleLauncher.launchKaggleGpu(user, tok, fastGpu = fastGpu) { msg ->
                    _ui.update { it.copy(kaggleStatus = msg) }
                }
                res.fold(
                    onSuccess = { launched ->
                        store.comfyUrl = launched.url
                        store.preferredEngine = CloudEngine.COMFY_CLOUD
                        _ui.update {
                            it.copy(
                                launchingKaggle = false,
                                kaggleStatus = "Connected: ${launched.gpuName}",
                                comfyUrlInput = launched.url,
                                engine = CloudEngine.COMFY_CLOUD,
                                latestCloudLog = launched.telemetryLog,
                                latestCloudLogIsError = false,
                                toastMessage = "Kaggle GPU Ready & Auto-Connected!"
                            )
                        }
                        testComfyConnection()
                    },
                    onFailure = { e ->
                        val log = (e as? TelemetryException)?.telemetryLog
                            ?: "[KAGGLE LAUNCHER • ERROR]\nError: ${e.message}"
                        _ui.update {
                            it.copy(
                                launchingKaggle = false,
                                kaggleStatus = "Error: ${e.message}",
                                latestCloudLog = log,
                                latestCloudLogIsError = true
                            )
                        }
                    }
                )
            } catch (_: CancellationException) {
                _ui.update { it.copy(launchingKaggle = false) }
            }
        }
    }

    fun cancelKaggleLaunch() {
        kaggleLaunchJob?.cancel()
        kaggleLaunchJob = null
        _ui.update {
            it.copy(
                launchingKaggle = false,
                kaggleStatus = "Stopped waiting. Active Events-ல் session check பண்ணலாம் அல்லது மீண்டும் Start அழுத்தலாம்."
            )
        }
    }

    fun fetchActiveKaggleUrl() {
        val user = KaggleLauncherClient.normalizeUsername(_ui.value.kaggleUsernameInput)
        val tok = _ui.value.kaggleTokenInput.trim()
        store.kaggleUsername = user
        store.kaggleToken = tok
        _ui.update { it.copy(kaggleUsernameInput = user) }
        viewModelScope.launch {
            val res = kaggleLauncher.fetchRelayUrl(user, tok)
            res.fold(
                onSuccess = { launched ->
                    kaggleLaunchJob?.cancel()
                    kaggleLaunchJob = null
                    store.comfyUrl = launched.url
                    store.preferredEngine = CloudEngine.COMFY_CLOUD
                    _ui.update {
                        it.copy(
                            launchingKaggle = false,
                            kaggleStatus = "Found: ${launched.gpuName}",
                            comfyUrlInput = launched.url,
                            engine = CloudEngine.COMFY_CLOUD,
                            latestCloudLog = launched.telemetryLog,
                            latestCloudLogIsError = false,
                            toastMessage = "Kaggle ComfyUI URL Connected!"
                        )
                    }
                    testComfyConnection()
                },
                onFailure = { e ->
                    val log = (e as? TelemetryException)?.telemetryLog
                        ?: "[KAGGLE RELAY • ERROR]\nError: ${e.message}"
                    _ui.update {
                        it.copy(
                            latestCloudLog = log,
                            latestCloudLogIsError = true,
                            toastMessage = e.message ?: "URL ready ஆகவில்லை"
                        )
                    }
                }
            )
        }
    }

    private fun testComfyConnection() {
        val url = store.comfyUrl
        if (url.isBlank()) {
            _ui.update { it.copy(comfyStatus = "Enter Kaggle/Colab URL first") }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(testingComfy = true, comfyStatus = "Pinging Cloud GPU...") }
            val res = comfy.testConnection(url)
            _ui.update {
                res.fold(
                    onSuccess = { probe ->
                        it.copy(
                            testingComfy = false,
                            comfyStatus = "Online: ${probe.summary}",
                            latestCloudLog = probe.telemetryLog,
                            latestCloudLogIsError = false,
                            toastMessage = "GPU Connected: ${probe.summary}"
                        )
                    },
                    onFailure = { e ->
                        val log = (e as? TelemetryException)?.telemetryLog
                            ?: "[COMFY CLOUD • ERROR]\nError: ${e.message}"
                        it.copy(
                            testingComfy = false,
                            comfyStatus = "Offline: ${e.message}",
                            latestCloudLog = log,
                            latestCloudLogIsError = true
                        )
                    }
                )
            }
        }
    }

    fun generatePhoto() {
        val st = _ui.value
        val prompt = st.prompt.trim()
        if (prompt.isBlank()) {
            _ui.update { it.copy(toastMessage = "முதலில் Prompt எழுதுங்க!") }
            return
        }
        if (st.photoMode == PhotoMode.PHOTO_TO_PHOTO && st.img2ImgSourcePath == null) {
            _ui.update { it.copy(toastMessage = "Photo → Photo mode-க்கு ஒரு Photo select பண்ணுங்க!") }
            return
        }
        if (st.engine == CloudEngine.COMFY_CLOUD && store.comfyUrl.isBlank()) {
            _ui.update { it.copy(toastMessage = "Settings-ல் Kaggle/Colab ComfyUI URL போடுங்க!", activeTab = StudioTab.SETTINGS) }
            return
        }

        val seed = st.seedInput.toLongOrNull() ?: -1L
        val outFile = store.newOutputFile("photo", "png")

        viewModelScope.launch {
            _ui.update { it.copy(isGeneratingPhoto = true, photoStatus = "Starting Cloud GPU...") }
            val dressExpanded = PromptPresets.expandDressStylePhysics(prompt, st.negativePrompt)
            val effectivePrompt = dressExpanded.prompt
            val effectiveNegative = if (PromptPresets.hasWideFraming(effectivePrompt)) {
                PromptPresets.mergeTags(dressExpanded.negativePrompt, "close-up, headshot, cropped face, portrait crop")
            } else {
                dressExpanded.negativePrompt
            }
            val res = if (st.engine == CloudEngine.COMFY_CLOUD) {
                comfy.generatePhoto(
                    baseUrl = store.comfyUrl,
                    prompt = effectivePrompt,
                    negativePrompt = effectiveNegative,
                    sourceImage = if (st.photoMode == PhotoMode.PHOTO_TO_PHOTO) st.img2ImgSourcePath?.let(::File) else null,
                    denoise = st.denoise,
                    width = st.aspect.width,
                    height = st.aspect.height,
                    steps = st.steps,
                    seed = seed,
                    outFile = outFile,
                    onStatus = { msg -> _ui.update { it.copy(photoStatus = msg) } }
                )
            } else {
                if (st.photoMode == PhotoMode.PHOTO_TO_PHOTO) {
                    gradio.generatePhotoToPhoto(
                        sourceImage = File(st.img2ImgSourcePath!!),
                        prompt = effectivePrompt,
                        steps = st.steps,
                        seed = seed,
                        hfToken = store.hfToken,
                        outFile = outFile,
                        onStatus = { msg -> _ui.update { it.copy(photoStatus = msg) } }
                    )
                } else {
                    gradio.generateTextToPhoto(
                        model = st.hfPhotoModel,
                        prompt = effectivePrompt,
                        aspect = st.aspect,
                        steps = st.steps,
                        seed = seed,
                        hfToken = store.hfToken,
                        outFile = outFile,
                        onStatus = { msg -> _ui.update { it.copy(photoStatus = msg) } }
                    )
                }
            }

            _ui.update { cur ->
                res.fold(
                    onSuccess = { out ->
                        val modelLabel = if (cur.engine == CloudEngine.COMFY_CLOUD) "ComfyUI Cloud" else cur.hfPhotoModel.displayName
                        val updatedHistory = store.addHistory(
                            GeneratedItem(
                                id = UUID.randomUUID().toString(),
                                type = MediaType.PHOTO,
                                filePath = out.file.absolutePath,
                                prompt = prompt,
                                modelName = modelLabel,
                                createdAt = System.currentTimeMillis(),
                                telemetryLog = out.telemetryLog
                            )
                        )
                        cur.copy(
                            isGeneratingPhoto = false,
                            photoStatus = "Done!",
                            latestPhotoPath = out.file.absolutePath,
                            latestPhotoLog = out.telemetryLog,
                            latestPhotoLogIsError = false,
                            history = updatedHistory
                        )
                    },
                    onFailure = { e ->
                        val errLog = (e as? TelemetryException)?.telemetryLog
                            ?: "[PHOTO • ERROR]\nError: ${e.javaClass.simpleName}: ${e.message}"
                        cur.copy(
                            isGeneratingPhoto = false,
                            photoStatus = "",
                            latestPhotoLog = errLog,
                            latestPhotoLogIsError = true,
                            toastMessage = e.message ?: "Generation failed"
                        )
                    }
                )
            }
        }
    }

    fun generateVideo() {
        val st = _ui.value
        val srcPath = st.videoSourcePath ?: st.latestPhotoPath
        if (srcPath == null || !File(srcPath).exists()) {
            _ui.update { it.copy(toastMessage = "முதலில் ஒரு Photo select பண்ணுங்க!") }
            return
        }
        val motion = st.motionPrompt.trim().ifBlank { "smooth natural motion, realistic subtle smile" }
        val outFile = store.newOutputFile("video", "mp4")

        val videoExpanded = PromptPresets.expandVideoMotionDressPhysics(motion, st.negativePrompt)
        viewModelScope.launch {
            _ui.update { it.copy(isGeneratingVideo = true, videoStatus = "Starting Video Cloud GPU...") }
            val res = gradio.generatePhotoToVideo(
                model = st.hfVideoModel,
                sourceImage = File(srcPath),
                motionPrompt = videoExpanded.prompt,
                negativePrompt = videoExpanded.negativePrompt,
                durationSeconds = st.videoDuration,
                hfToken = store.hfToken,
                outFile = outFile,
                onStatus = { msg -> _ui.update { it.copy(videoStatus = msg) } }
            )

            _ui.update { cur ->
                res.fold(
                    onSuccess = { out ->
                        val updatedHistory = store.addHistory(
                            GeneratedItem(
                                id = UUID.randomUUID().toString(),
                                type = MediaType.VIDEO,
                                filePath = out.file.absolutePath,
                                prompt = motion,
                                modelName = cur.hfVideoModel.displayName,
                                createdAt = System.currentTimeMillis(),
                                telemetryLog = out.telemetryLog
                            )
                        )
                        cur.copy(
                            isGeneratingVideo = false,
                            videoStatus = "Video Ready!",
                            latestVideoPath = out.file.absolutePath,
                            latestVideoLog = out.telemetryLog,
                            latestVideoLogIsError = false,
                            history = updatedHistory
                        )
                    },
                    onFailure = { e ->
                        val errLog = (e as? TelemetryException)?.telemetryLog
                            ?: "[VIDEO • ERROR]\nError: ${e.javaClass.simpleName}: ${e.message}"
                        cur.copy(
                            isGeneratingVideo = false,
                            videoStatus = "",
                            latestVideoLog = errLog,
                            latestVideoLogIsError = true,
                            toastMessage = e.message ?: "Video generation failed"
                        )
                    }
                )
            }
        }
    }

    fun saveToPhoneGallery(itemPath: String, type: MediaType) {
        viewModelScope.launch {
            val file = File(itemPath)
            val res = if (type == MediaType.VIDEO) {
                MediaSaver.saveVideoToGallery(getApplication(), file)
            } else {
                MediaSaver.savePhotoToGallery(getApplication(), file)
            }
            _ui.update { cur ->
                res.fold(
                    onSuccess = {
                        cur.copy(toastMessage = if (type == MediaType.VIDEO) "Saved to Movies/CloudDreamStudio" else "Saved to Pictures/CloudDreamStudio")
                    },
                    onFailure = { e -> cur.copy(toastMessage = "Save failed: ${e.message}") }
                )
            }
        }
    }

    fun deleteHistoryItem(id: String) {
        val updated = store.deleteHistory(id)
        _ui.update { it.copy(history = updated, toastMessage = "Deleted") }
    }
}
