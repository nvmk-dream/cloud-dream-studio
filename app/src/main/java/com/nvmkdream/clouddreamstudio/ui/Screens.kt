package com.nvmkdream.clouddreamstudio.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.nvmkdream.clouddreamstudio.data.AspectPreset
import com.nvmkdream.clouddreamstudio.data.CloudEngine
import com.nvmkdream.clouddreamstudio.data.GeneratedItem
import com.nvmkdream.clouddreamstudio.data.HfPhotoModel
import com.nvmkdream.clouddreamstudio.data.HfVideoModel
import com.nvmkdream.clouddreamstudio.data.MediaType
import com.nvmkdream.clouddreamstudio.data.PhotoMode
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val MOTION_PRESETS = listOf(
    "Gentle Smile & Breeze" to "natural gentle smile, soft breeze blowing hair and saree pallu, subtle eye blink, smooth realistic camera",
    "Saree Fold Walk" to "natural slow walking stride in saree with authentic waist tuck folds swaying naturally, preserve natural tucked fabric folds",
    "Tucked Saree / Nighty Motion" to "gentle breathing and posture shift while keeping knee-level tucked saree or nighty waist pleats intact, realistic heavy cloth physics",
    "Slow Cinematic Turn" to "slow graceful head turn toward camera, natural breathing, shallow depth of field",
    "Soft Camera Push" to "smooth slow dolly in camera, subtle natural movement, realistic skin lighting"
)

@Composable
fun PhotoStudioScreen(
    state: StudioUiState,
    vm: StudioViewModel,
    modifier: Modifier = Modifier
) {
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(vm::setImg2ImgUri)
    }
    val faceSamplePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(vm::setFaceSampleUri)
    }
    val dressSamplePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(vm::setDressSampleUri)
    }
    var zoomPath by remember { mutableStateOf<String?>(null) }
    var cloudPickerTarget by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Engine Banner
        Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianCard, contentColor = Color.White),
            border = BorderStroke(1.dp, VioletAccent.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Cloud, contentDescription = "Cloud GPU", tint = CyanAccent)
                        Text("Free Cloud GPU Engine", style = MaterialTheme.typography.titleMedium)
                    }
                    if (state.engine == CloudEngine.HF_ZEROGPU && state.hfTokenInput.isBlank()) {
                        TextButton(onClick = { vm.selectTab(StudioTab.SETTINGS) }) {
                            Text("Set HF Key", color = CyanAccent)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CloudEngine.entries.forEach { eng ->
                        FilterChip(
                            selected = state.engine == eng,
                            onClick = { vm.setEngine(eng) },
                            label = { Text(eng.label, maxLines = 1) },
                            modifier = Modifier.testTag("engine_${eng.name}")
                        )
                    }
                }
            }
        }

        // Mode Toggle
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            PhotoMode.entries.forEach { m ->
                FilterChip(
                    selected = state.photoMode == m,
                    onClick = { vm.setPhotoMode(m) },
                    label = { Text(m.label) },
                    modifier = Modifier.weight(1f).testTag("mode_${m.name}")
                )
            }
        }

        // HF Model Selector
        if (state.engine == CloudEngine.HF_ZEROGPU) {
            val models = if (state.photoMode == PhotoMode.PHOTO_TO_PHOTO) {
                listOf(HfPhotoModel.FLUX_KONTEXT_EDIT)
            } else {
                listOf(HfPhotoModel.Z_IMAGE_TURBO, HfPhotoModel.FLUX_KREA_DEV, HfPhotoModel.FLUX_DEV)
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                models.forEach { m ->
                    FilterChip(
                        selected = state.hfPhotoModel == m,
                        onClick = { vm.setHfPhotoModel(m) },
                        label = {
                            Column(Modifier.padding(vertical = 4.dp)) {
                                Text(m.displayName, fontWeight = FontWeight.Bold)
                                Text(m.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    )
                }
            }
        }

        // Source Photo Picker for Img2Img
        if (state.photoMode == PhotoMode.PHOTO_TO_PHOTO) {
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianCard, contentColor = Color.White),
                border = BorderStroke(1.dp, GlassCardBorder),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    .testTag("pick_img2img_photo")
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when {
                        state.loadingImg2Img -> {
                            Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = CyanAccent)
                                Text("Loading reference photo from Cloudinary...", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        state.img2ImgSourcePath != null -> {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                AsyncImage(
                                    model = File(state.img2ImgSourcePath),
                                    contentDescription = "Source photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(12.dp))
                                )
                                Column(Modifier.weight(1f)) {
                                    Text("Reference Photo Selected", fontWeight = FontWeight.SemiBold, color = Color.White)
                                    Text("Gallery அல்லது Cloud-லிருந்து மாற்றலாம்", style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                                }
                            }
                        }
                        else -> {
                            Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.Image, contentDescription = "Pick photo", tint = CyanAccent)
                                Text("Pick a reference photo (Gallery or Cloudinary)", color = Color.White)
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f).height(36.dp)
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp), tint = CyanAccent)
                            Spacer(Modifier.width(6.dp))
                            Text("Gallery", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                        OutlinedButton(
                            onClick = { cloudPickerTarget = "img2img" },
                            border = BorderStroke(1.dp, VioletAccent.copy(alpha = 0.75f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f).height(36.dp).testTag("pick_img2img_cloud")
                        ) {
                            Icon(Icons.Default.Cloud, contentDescription = null, modifier = Modifier.size(16.dp), tint = VioletAccent)
                            Spacer(Modifier.width(6.dp))
                            Text("Cloud", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                    }
                }
            }

            if (state.engine == CloudEngine.COMFY_CLOUD) {
                Column {
                    Text("Denoise Strength: ${"%.2f".format(state.denoise)}", style = MaterialTheme.typography.labelMedium)
                    Slider(value = state.denoise, onValueChange = vm::setDenoise, valueRange = 0.2f..0.95f)
                }
            }
        }

        // Dual Sample Reference Card (Face Sample + Dress Sample)
        Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianCard, contentColor = Color.White),
            border = BorderStroke(1.dp, VioletAccent.copy(alpha = 0.40f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (!state.bridgeCharacterName.isNullOrBlank())
                            "Sample Images • ${state.bridgeCharacterName}"
                        else
                            "Sample Images (Face & Dress)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Optional",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SampleSlotCard(
                        title = "😊 Face Sample",
                        subtitle = "Character Face",
                        imagePath = state.faceSamplePath,
                        isLoading = state.loadingFaceSample,
                        isActiveRef = state.photoMode == PhotoMode.PHOTO_TO_PHOTO && state.faceSamplePath != null && state.img2ImgSourcePath == state.faceSamplePath,
                        onPick = {
                            faceSamplePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onPickCloud = { cloudPickerTarget = "face" },
                        onClear = vm::clearFaceSample,
                        onUseAsRef = vm::useFaceSampleAsImg2Img,
                        onZoom = { state.faceSamplePath?.let { zoomPath = it } },
                        modifier = Modifier.weight(1f).testTag("pick_face_sample")
                    )
                    SampleSlotCard(
                        title = "👗 Dress Sample",
                        subtitle = "Outfit / Style",
                        imagePath = state.dressSamplePath,
                        isLoading = state.loadingDressSample,
                        isActiveRef = state.photoMode == PhotoMode.PHOTO_TO_PHOTO && state.dressSamplePath != null && state.img2ImgSourcePath == state.dressSamplePath,
                        onPick = {
                            dressSamplePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onPickCloud = { cloudPickerTarget = "dress" },
                        onClear = vm::clearDressSample,
                        onUseAsRef = vm::useDressSampleAsImg2Img,
                        onZoom = { state.dressSamplePath?.let { zoomPath = it } },
                        modifier = Modifier.weight(1f).testTag("pick_dress_sample")
                    )
                }
            }
        }

        cloudPickerTarget?.let { target ->
            CloudinaryPickerDialog(
                title = when (target) {
                    "face" -> "😊 Pick Face Sample (Cloud)"
                    "dress" -> "👗 Pick Dress Sample (Cloud)"
                    else -> "🖼️ Pick Reference Photo (Cloud)"
                },
                onDismiss = { cloudPickerTarget = null },
                onSelectUrl = { url ->
                    when (target) {
                        "face" -> vm.setFaceSampleUrl(url)
                        "dress" -> vm.setDressSampleUrl(url)
                        else -> vm.setImg2ImgUrl(url)
                    }
                    cloudPickerTarget = null
                }
            )
        }

        PromptSectionCard(state = state, vm = vm)

        // Aspect Ratio
        if (state.photoMode == PhotoMode.TEXT_TO_PHOTO) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AspectPreset.entries.forEach { asp ->
                    FilterChip(
                        selected = state.aspect == asp,
                        onClick = { vm.setAspect(asp) },
                        label = { Text(asp.label) }
                    )
                }
            }
        }

        // Steps & Seed
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Steps: ${state.steps}", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = state.steps.toFloat(),
                    onValueChange = { vm.setSteps(it.roundToInt()) },
                    valueRange = 4f..32f
                )
            }
            OutlinedTextField(
                value = state.seedInput,
                onValueChange = vm::setSeedInput,
                label = { Text("Seed (Optional)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = glassTextFieldColors(),
                modifier = Modifier.width(130.dp)
            )
        }

        Button(
            onClick = vm::generatePhoto,
            enabled = !state.isGeneratingPhoto,
            colors = ButtonDefaults.buttonColors(containerColor = VioletAccent),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("generate_photo_btn")
        ) {
            if (state.isGeneratingPhoto) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text(state.photoStatus.ifBlank { "Generating..." }, maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else {
                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Generate Photo (Free Cloud GPU)", fontWeight = FontWeight.Bold)
            }
        }

        if (state.isGeneratingPhoto) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)))
        }

        // Result Card
        state.latestPhotoPath?.takeIf { File(it).exists() }?.let { path ->
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianCard, contentColor = Color.White),
                border = BorderStroke(1.dp, GlassCardBorder),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AsyncImage(
                        model = File(path),
                        contentDescription = "Generated Photo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(380.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { zoomPath = path }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { vm.saveToPhoneGallery(path, MediaType.PHOTO) },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.Download, contentDescription = "Save", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save")
                        }
                        OutlinedButton(
                            onClick = { vm.sendPhotoToImg2Img(path) },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit")
                        }
                        Button(
                            onClick = { vm.sendPhotoToVideo(path) },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = Color(0xFF03232C)),
                            modifier = Modifier.weight(1.2f).minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.Movie, contentDescription = "Animate", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Video")
                        }
                    }
                }
            }
        }

        if (state.latestPhotoLog.isNotBlank()) {
            TelemetryLogCard(
                title = if (state.latestPhotoLogIsError) "Photo Error Log" else "Photo Output Log",
                logText = state.latestPhotoLog,
                isError = state.latestPhotoLogIsError,
                onCopy = { vm.showToast("Output/Error Log copied") }
            )
        }
    }

    zoomPath?.let { p -> FullscreenImageDialog(path = p, onDismiss = { zoomPath = null }) }
}

@Composable
fun VideoStudioScreen(
    state: StudioUiState,
    vm: StudioViewModel,
    modifier: Modifier = Modifier
) {
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(vm::setVideoSourceUri)
    }
    val activeSrc = state.videoSourcePath ?: state.latestPhotoPath

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Photo → Realistic Video (Wan 2.2 / LTX)", style = MaterialTheme.typography.titleMedium)

        // Video Model Picker
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            HfVideoModel.entries.forEach { m ->
                FilterChip(
                    selected = state.hfVideoModel == m,
                    onClick = { vm.setHfVideoModel(m) },
                    label = { Text(m.displayName) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Source Photo Card
        Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianCard, contentColor = Color.White),
            border = BorderStroke(1.dp, GlassCardBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                .testTag("pick_video_source_btn")
        ) {
            if (activeSrc != null && File(activeSrc).exists()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AsyncImage(
                        model = File(activeSrc),
                        contentDescription = "Source photo for video",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(84.dp).clip(RoundedCornerShape(12.dp))
                    )
                    Column(Modifier.weight(1f)) {
                        Text("Input Photo Ready", fontWeight = FontWeight.Bold)
                        Text("Tap to choose another image from Gallery", style = MaterialTheme.typography.labelMedium, color = CyanAccent)
                    }
                }
            } else {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Default.Image, contentDescription = "Pick Photo", tint = CyanAccent)
                    Text("Tap to pick a Photo from Gallery (or generate one in Photo tab)")
                }
            }
        }

        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MOTION_PRESETS.forEach { (label, preset) ->
                OutlinedButton(onClick = { vm.setMotionPrompt(preset) }) {
                    Text(label, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        OutlinedTextField(
            value = state.motionPrompt,
            onValueChange = vm::setMotionPrompt,
            label = { Text("Motion Prompt (Video-வில் என்ன அசைவு வேண்டும்)") },
            minLines = 2,
            maxLines = 4,
            colors = glassTextFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("video_prompt_input")
        )

        Column {
            Text("Duration: ${"%.1f".format(state.videoDuration)} seconds", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = state.videoDuration,
                onValueChange = vm::setVideoDuration,
                valueRange = 2.0f..5.0f
            )
        }

        Button(
            onClick = vm::generateVideo,
            enabled = !state.isGeneratingVideo,
            colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = Color(0xFF03232C)),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("generate_video_btn")
        ) {
            if (state.isGeneratingVideo) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color(0xFF03232C), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text(state.videoStatus.ifBlank { "Generating MP4..." }, maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else {
                Icon(Icons.Default.Movie, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Generate MP4 Video (ZeroGPU)", fontWeight = FontWeight.Bold)
            }
        }

        if (state.isGeneratingVideo) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        state.latestVideoPath?.takeIf { File(it).exists() }?.let { vPath ->
            Card(colors = CardDefaults.cardColors(containerColor = ObsidianCard, contentColor = Color.White), border = BorderStroke(1.dp, GlassCardBorder), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    VideoPlayerBox(filePath = vPath)
                    Button(
                        onClick = { vm.saveToPhoneGallery(vPath, MediaType.VIDEO) },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Download, contentDescription = "Save MP4")
                        Spacer(Modifier.width(8.dp))
                        Text("Save Video to Phone Gallery")
                    }
                }
            }
        }

        if (state.latestVideoLog.isNotBlank()) {
            TelemetryLogCard(
                title = if (state.latestVideoLogIsError) "Video Error Log" else "Video Output Log",
                logText = state.latestVideoLog,
                isError = state.latestVideoLogIsError,
                onCopy = { vm.showToast("Video Log copied") }
            )
        }
    }
}

@Composable
fun GalleryHistoryScreen(
    state: StudioUiState,
    vm: StudioViewModel,
    modifier: Modifier = Modifier
) {
    var selectedEntry by remember { mutableStateOf<Pair<Int, GeneratedItem>?>(null) }

    if (state.history.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(52.dp), tint = VioletAccent)
                Text("இன்னும் Photos / Videos எதுவும் இல்லை", style = MaterialTheme.typography.titleMedium)
                Text("Photo அல்லது Video tab-ல் generate செய்தால் இங்கே சேமிக்கப்படும்.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(160.dp),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxSize()
    ) {
        itemsIndexed(state.history, key = { _, it -> it.id }) { idx, item ->
            val resultNum = state.history.size - idx
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianCard, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.clickable { selectedEntry = resultNum to item }
            ) {
                Box(Modifier.fillMaxWidth().height(190.dp)) {
                    if (item.type == MediaType.VIDEO) {
                        Box(
                            Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A)))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Movie, contentDescription = "Video", tint = CyanAccent, modifier = Modifier.size(48.dp))
                        }
                    } else {
                        AsyncImage(
                            model = File(item.filePath),
                            contentDescription = item.prompt,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            if (item.type == MediaType.VIDEO) "#$resultNum MP4" else "#$resultNum ${item.modelName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    selectedEntry?.let { (resultNum, item) ->
        val dateStr = remember(item.createdAt) {
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(item.createdAt))
        }
        val detailLog = remember(item) {
            item.telemetryLog.ifBlank {
                "[OUTPUT • ${item.type.name}]\nModel: ${item.modelName}\nFile: ${File(item.filePath).name}"
            }
        }
        Dialog(onDismissRequest = { selectedEntry = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(Modifier.fillMaxSize().background(Color(0xFF0A0F1E).copy(alpha = 0.96f)).padding(16.dp)) {
                Column(
                    Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Result #$resultNum • $dateStr",
                            color = CyanAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { vm.deleteHistoryItem(item.id); selectedEntry = null }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = RoseError)
                        }
                    }
                    if (item.type == MediaType.VIDEO) {
                        VideoPlayerBox(filePath = item.filePath)
                    } else {
                        AsyncImage(
                            model = File(item.filePath),
                            contentDescription = item.prompt,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().height(340.dp).clip(RoundedCornerShape(14.dp))
                        )
                    }
                    Text(item.prompt, color = Color.White, maxLines = 3, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                    TelemetryLogCard(
                        title = "Pipeline & GPU Telemetry",
                        logText = detailLog,
                        isError = false,
                        onCopy = { vm.showToast("Telemetry log copied") }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = { vm.saveToPhoneGallery(item.filePath, item.type) }, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.Download, contentDescription = "Save")
                            Spacer(Modifier.width(4.dp))
                            Text("Save")
                        }
                        if (item.type == MediaType.PHOTO) {
                            OutlinedButton(onClick = { selectedEntry = null; vm.sendPhotoToVideo(item.filePath) }, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
                                Text("Video", color = CyanAccent)
                            }
                        }
                    }
                    TextButton(onClick = { selectedEntry = null }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Text("Close", color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun CloudSettingsScreen(
    state: StudioUiState,
    vm: StudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showToken by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. HuggingFace Token Card
        Card(colors = CardDefaults.cardColors(containerColor = ObsidianCard, contentColor = Color.White), border = BorderStroke(1.dp, GlassCardBorder), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("1. HuggingFace Token (Free ZeroGPU A10G)", style = MaterialTheme.typography.titleMedium)
                Text(
                    "உங்க hf_... token-ஐ இங்கே save பண்ணினால் Z-Image Turbo, FLUX.1 Krea, FLUX Kontext & Wan 2.2 Video நேரடியாக free-ஆ ஓடும்.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = state.hfTokenInput,
                    onValueChange = vm::setHfTokenInput,
                    label = { Text("HuggingFace Access Token (hf_...)") },
                    colors = glassTextFieldColors(),
                    visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showToken = !showToken }) {
                            Icon(if (showToken) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = "Toggle visibility")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("hf_token_input")
                )
                if (state.hfTokenStatus.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = if (state.hfTokenStatus.startsWith("OK")) EmeraldOk else RoseError, modifier = Modifier.size(18.dp))
                        Text(state.hfTokenStatus, color = if (state.hfTokenStatus.startsWith("OK")) EmeraldOk else RoseError)
                    }
                }
                Button(
                    onClick = vm::saveAndTestHfToken,
                    enabled = !state.testingHf,
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("save_test_hf_btn")
                ) {
                    Text(if (state.testingHf) "Testing Token..." else "Save & Test HF Token")
                }
            }
        }

        // 2. Free Kaggle / Colab ComfyUI URL Card
        Card(colors = CardDefaults.cardColors(containerColor = ObsidianCard, contentColor = Color.White), border = BorderStroke(1.dp, GlassCardBorder), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("2. Kaggle / Colab ComfyUI URL (Unlimited & 100% Uncensored)", style = MaterialTheme.typography.titleMedium)
                Text(
                    "ZeroGPU limit முடிந்தாலோ அல்லது 100% uncensored NSFW models தேவைப்பட்டாலோ, Colab அல்லது Kaggle notebook run பண்ணி கிடைக்கும் trycloudflare.com URL-ஐ இங்கே போடுங்க.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = state.comfyUrlInput,
                    onValueChange = vm::setComfyUrlInput,
                    label = { Text("https://xxxx.trycloudflare.com") },
                    singleLine = true,
                    colors = glassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("comfy_url_input")
                )
                if (state.comfyStatus.isNotBlank()) {
                    val statusColor = when {
                        state.comfyStatus.startsWith("Online") -> EmeraldOk
                        state.comfyStatus.startsWith("Offline") -> RoseError
                        else -> CyanAccent
                    }
                    Text(state.comfyStatus, color = statusColor, style = MaterialTheme.typography.bodyMedium)
                }
                Button(
                    onClick = vm::saveAndTestComfyUrl,
                    enabled = !state.testingComfy,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = Color(0xFF03232C)),
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("save_test_comfy_btn")
                ) {
                    Text(if (state.testingComfy) "Checking Cloud GPU..." else "Save & Test ComfyUI GPU", fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val uri = Uri.parse("https://colab.research.google.com/github/nvmk-dream/cloud-dream-studio/blob/main/cloud-notebook/Kaggle_Colab_ComfyUI_Setup.ipynb")
                            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("open_colab_btn")
                    ) {
                        Text("Open Colab", maxLines = 1, softWrap = false, fontSize = 13.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            val uri = Uri.parse("https://github.com/nvmk-dream/cloud-dream-studio/blob/main/cloud-notebook/Kaggle_Colab_ComfyUI_Setup.ipynb")
                            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("open_notebook_guide_btn")
                    ) {
                        Text("Setup Guide", maxLines = 1, softWrap = false, fontSize = 13.sp)
                    }
                }
            }
        }

        // 3. 1-Tap Auto-Start Kaggle GPU Card (No Chrome Needed)
        var showKaggleToken by remember { mutableStateOf(false) }
        Card(colors = CardDefaults.cardColors(containerColor = ObsidianCard, contentColor = Color.White), border = BorderStroke(1.dp, GlassCardBorder), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("3. 1-Tap Auto-Start Kaggle GPU (30 hrs/week Free)", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Browser open பண்ணாமலேயே App உள்ளிருந்தே Kaggle GPU T4 x2-ஐ start செய்து auto-connect பண்ணலாம். (குறிப்பு: Kaggle Settings-இல் ஒரு முறை Phone Number Verify செய்திருக்க வேண்டும்).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = state.kaggleUsernameInput,
                    onValueChange = vm::setKaggleUsernameInput,
                    label = { Text("Kaggle Username or Profile URL") },
                    singleLine = true,
                    colors = glassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("kaggle_username_input")
                )
                OutlinedTextField(
                    value = state.kaggleTokenInput,
                    onValueChange = vm::setKaggleTokenInput,
                    label = { Text("Kaggle API Token (KGAT_...)") },
                    colors = glassTextFieldColors(),
                    visualTransformation = if (showKaggleToken) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showKaggleToken = !showKaggleToken }) {
                            Icon(
                                if (showKaggleToken) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle Kaggle token visibility"
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("kaggle_token_input")
                )
                if (state.launchingKaggle) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = CyanAccent)
                }
                if (state.kaggleStatus.isNotBlank()) {
                    val kColor = when {
                        state.kaggleStatus.startsWith("Connected") || state.kaggleStatus.startsWith("Found") -> EmeraldOk
                        state.kaggleStatus.startsWith("Error") -> RoseError
                        else -> CyanAccent
                    }
                    Text(state.kaggleStatus, color = kColor, style = MaterialTheme.typography.bodyMedium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = state.kaggleFastGpu,
                        onClick = { vm.setKaggleFastGpu(true) },
                        enabled = !state.launchingKaggle,
                        label = { Text("Fast GPU (Instant)", maxLines = 1, softWrap = false, fontSize = 12.sp) },
                        modifier = Modifier.weight(1f).testTag("kaggle_fast_gpu_chip")
                    )
                    FilterChip(
                        selected = !state.kaggleFastGpu,
                        onClick = { vm.setKaggleFastGpu(false) },
                        enabled = !state.launchingKaggle,
                        label = { Text("T4 x2 (Dual GPU)", maxLines = 1, softWrap = false, fontSize = 12.sp) },
                        modifier = Modifier.weight(1f).testTag("kaggle_t4x2_gpu_chip")
                    )
                }
                if (state.launchingKaggle) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = vm::cancelKaggleLaunch,
                            colors = ButtonDefaults.buttonColors(containerColor = RoseError, contentColor = Color.White),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("cancel_kaggle_gpu_btn")
                        ) {
                            Text("Stop / Cancel", maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Button(
                        onClick = vm::startKaggleGpuAuto,
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("start_kaggle_gpu_btn")
                    ) {
                        Text("Start Free Kaggle GPU (Auto-Connect)", fontWeight = FontWeight.Bold)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = vm::fetchActiveKaggleUrl,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("fetch_kaggle_url_btn")
                    ) {
                        Text("Fetch URL", maxLines = 1, softWrap = false, fontSize = 13.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            val uri = Uri.parse("https://www.kaggle.com/settings")
                            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("open_kaggle_settings_btn")
                    ) {
                        Text("Kaggle Settings", maxLines = 1, softWrap = false, fontSize = 13.sp)
                    }
                }
            }
        }

        if (state.latestCloudLog.isNotBlank()) {
            TelemetryLogCard(
                title = if (state.latestCloudLogIsError) "4. Cloud Error Log" else "4. Cloud GPU & Tunnel Log",
                logText = state.latestCloudLog,
                isError = state.latestCloudLogIsError,
                onCopy = { vm.showToast("Cloud log copied") }
            )
        }
    }
}

@Composable
private fun TelemetryLogCard(
    title: String,
    logText: String,
    isError: Boolean,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val borderColor = if (isError) RoseError.copy(alpha = 0.65f) else CyanAccent.copy(alpha = 0.45f)
    val headerColor = if (isError) RoseError else CyanAccent

    val styledLog = remember(logText) {
        buildAnnotatedString {
            val lines = logText.lines()
            lines.forEachIndexed { idx, line ->
                val trimmed = line.trimStart()
                val lineColor = when {
                    trimmed.startsWith("Error:", ignoreCase = true) -> RoseError
                    trimmed.startsWith("Time:", ignoreCase = true) -> EmeraldOk
                    trimmed.startsWith("[") -> CyanAccent
                    else -> Color(0xFFE2E8F0)
                }
                val weight = if (trimmed.startsWith("[") || trimmed.startsWith("Time:") || trimmed.startsWith("Error:")) {
                    FontWeight.SemiBold
                } else {
                    FontWeight.Normal
                }
                withStyle(SpanStyle(color = lineColor, fontWeight = weight)) {
                    append(line)
                }
                if (idx < lines.lastIndex) append("\n")
            }
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianCard, contentColor = Color.White),
        border = BorderStroke(1.dp, borderColor),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth().testTag("telemetry_log_card")
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Terminal, contentDescription = null, tint = headerColor, modifier = Modifier.size(18.dp))
                    Text(title, color = headerColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(logText))
                        onCopy()
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("copy_telemetry_log_btn")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy Log", modifier = Modifier.size(15.dp), tint = CyanAccent)
                    Spacer(Modifier.width(5.dp))
                    Text("Copy Log", fontSize = 12.sp, color = CyanAccent)
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF090E1A), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Text(
                    text = styledLog,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        }
    }
}

@Composable
private fun FullscreenImageDialog(path: String, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.95f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = File(path),
                contentDescription = "Fullscreen Preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(12.dp)
            )
        }
    }
}

@Composable
private fun SampleSlotCard(
    title: String,
    subtitle: String,
    imagePath: String?,
    isLoading: Boolean,
    isActiveRef: Boolean,
    onPick: () -> Unit,
    onPickCloud: () -> Unit,
    onClear: () -> Unit,
    onUseAsRef: () -> Unit,
    onZoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1629).copy(alpha = 0.85f)),
        border = BorderStroke(
            width = if (isActiveRef) 1.5.dp else 1.dp,
            color = if (isActiveRef) CyanAccent else GlassCardBorder
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                if (imagePath != null) {
                    IconButton(onClick = onClear, modifier = Modifier.size(22.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Clear $title", tint = Color(0xFFCBD5E1), modifier = Modifier.size(14.dp))
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF162038))
                    .clickable { if (imagePath != null) onZoom() else onPick() },
                contentAlignment = Alignment.Center
            ) {
                when {
                    isLoading -> CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp, color = CyanAccent)
                    imagePath != null -> AsyncImage(
                        model = File(imagePath),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    else -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Icon(
                            if (title.contains("Face")) Icons.Default.Person else Icons.Default.Image,
                            contentDescription = "Add $title",
                            tint = CyanAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = onPick,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    modifier = Modifier.weight(1f).height(28.dp)
                ) {
                    Text("📸 Gallery", style = MaterialTheme.typography.labelSmall, color = CyanAccent, maxLines = 1)
                }
                TextButton(
                    onClick = onPickCloud,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    modifier = Modifier.weight(1f).height(28.dp)
                ) {
                    Text("☁️ Cloud", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFFD8B4FE), maxLines = 1)
                }
            }
            if (imagePath != null) {
                TextButton(
                    onClick = onUseAsRef,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    modifier = Modifier.fillMaxWidth().height(24.dp)
                ) {
                    Text(
                        if (isActiveRef) "Active Ref ✓" else "Use as Img2Img Ref",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isActiveRef) Color(0xFF34D399) else Color(0xFFCBD5E1),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
