package com.nvmkdream.clouddreamstudio.data

import java.io.File

enum class CloudEngine(val label: String) {
    HF_ZEROGPU("HF ZeroGPU (Free)"),
    COMFY_CLOUD("Kaggle / Colab ComfyUI")
}

enum class PhotoMode(val label: String) {
    TEXT_TO_PHOTO("Text → Photo"),
    PHOTO_TO_PHOTO("Photo → Photo")
}

enum class AspectPreset(
    val label: String,
    val width: Int,
    val height: Int,
    val zImageEnum: String
) {
    PORTRAIT_3_4("3:4 Portrait", 864, 1152, "864x1152 ( 3:4 )"),
    PORTRAIT_2_3("2:3 DSLR", 1024, 1536, "1024x1536 ( 2:3 )"),
    STORY_9_16("9:16 Reel", 720, 1280, "720x1280 ( 9:16 )"),
    SQUARE_1_1("1:1 Square", 1024, 1024, "1024x1024 ( 1:1 )"),
    LANDSCAPE_16_9("16:9 Cinema", 1280, 720, "1280x720 ( 16:9 )")
}

enum class HfPhotoModel(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val spaceHost: String,
    val endpoint: String,
    val defaultSteps: Int,
    val isImg2Img: Boolean = false
) {
    Z_IMAGE_TURBO(
        id = "z_image_turbo",
        displayName = "Z-Image Turbo",
        subtitle = "Ultra-Real Skin & DSLR (8 steps)",
        spaceHost = "https://tongyi-mai-z-image-turbo.hf.space",
        endpoint = "generate",
        defaultSteps = 8
    ),
    FLUX_KREA_DEV(
        id = "flux_krea_dev",
        displayName = "FLUX.1 Krea",
        subtitle = "Natural Skin Realism (No AI Look)",
        spaceHost = "https://black-forest-labs-flux-1-krea-dev.hf.space",
        endpoint = "infer",
        defaultSteps = 28
    ),
    FLUX_DEV(
        id = "flux_dev",
        displayName = "FLUX.1 Dev",
        subtitle = "High Detail Studio Portraits",
        spaceHost = "https://black-forest-labs-flux-1-dev.hf.space",
        endpoint = "infer",
        defaultSteps = 28
    ),
    FLUX_KONTEXT_EDIT(
        id = "flux_kontext",
        displayName = "FLUX.1 Kontext",
        subtitle = "Photo → Photo Edit & Style",
        spaceHost = "https://black-forest-labs-flux-1-kontext-dev.hf.space",
        endpoint = "infer",
        defaultSteps = 28,
        isImg2Img = true
    )
}

enum class HfVideoModel(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val spaceHost: String,
    val endpoint: String
) {
    WAN_22_LIGHTNING(
        id = "wan22_lightning",
        displayName = "Wan 2.2 Lightning",
        subtitle = "Smooth 4-Step Realistic Motion",
        spaceHost = "https://saravutw-wan2-2-i2v-lightning-4-8step-custom.hf.space",
        endpoint = "generate_video"
    ),
    LTX_DISTILLED(
        id = "ltx_distilled",
        displayName = "LTX Video Fast",
        subtitle = "Fast Backup Video Generator",
        spaceHost = "https://lightricks-ltx-video-distilled.hf.space",
        endpoint = "image_to_video"
    )
}

enum class MediaType { PHOTO, VIDEO }

data class GeneratedItem(
    val id: String,
    val type: MediaType,
    val filePath: String,
    val prompt: String,
    val modelName: String,
    val createdAt: Long,
    val telemetryLog: String = ""
)

data class GenerationOutput(
    val file: File,
    val telemetryLog: String
)

class TelemetryException(
    override val message: String,
    val telemetryLog: String,
    cause: Throwable? = null
) : java.io.IOException(message, cause)

data class PromptChip(
    val label: String,
    val tag: String,
    val isCustom: Boolean = false
)
