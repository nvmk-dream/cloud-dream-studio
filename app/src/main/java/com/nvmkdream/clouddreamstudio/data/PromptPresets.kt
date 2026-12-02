package com.nvmkdream.clouddreamstudio.data

object PromptPresets {
    // Shot Sizes from reference Shot Sizes guide (Image 1)
    val SHOT_SIZES: List<PromptChip> = listOf(
        PromptChip("Extreme Close-Up", "extreme close-up shot"),
        PromptChip("Close-Up", "close-up shot"),
        PromptChip("Medium Close-Up", "medium close-up shot"),
        PromptChip("Medium Shot", "medium shot, waist up"),
        PromptChip("Medium Wide Shot", "medium wide shot, knees up, three-quarter body"),
        PromptChip("Wide Shot", "wide shot, full body from head to toe, distant framing"),
        PromptChip("Extreme Wide Shot", "extreme wide shot, full figure in wide environment, head to feet visible, distant camera")
    )

    val SHOT_SIZE_TAGS: List<String> = SHOT_SIZES.map { it.tag }

    // Camera Angles
    val CAMERA_ANGLES: List<PromptChip> = listOf(
        PromptChip("Eye-Level", "eye-level shot"),
        PromptChip("Low Angle", "low angle shot, camera looking up"),
        PromptChip("High Angle", "high angle shot, camera looking down"),
        PromptChip("Three-Quarter", "three-quarter view"),
        PromptChip("Side Profile", "side profile view"),
        PromptChip("Back View", "back view, rear perspective"),
        PromptChip("Over-the-Shoulder", "over-the-shoulder shot"),
        PromptChip("Bird's-Eye", "bird's-eye view, top-down shot"),
        PromptChip("Worm's-Eye", "worm's-eye view"),
        PromptChip("Dutch Angle", "dutch tilt angle"),
        PromptChip("24mm Wide Lens", "shot on 24mm wide-angle lens"),
        PromptChip("35mm Street", "shot on 35mm lens, environmental framing")
    )

    // Safe quick prompt chip categories (matching Inpaint Studio UI + Photography)
    val QUICK_CATEGORIES: LinkedHashMap<String, List<PromptChip>> = linkedMapOf(
        "உடல்வாகு" to listOf(
            PromptChip("பூசினாற்போல", "plump"),
            PromptChip("குள்ளமான / சிறிய உடல்வாகு", "petite"),
            PromptChip("இறுக்கமான மெலிந்த உடல்வாகு", "lean"),
            PromptChip("தசைப்பிடிப்பான உடல்வாகு", "muscular"),
            PromptChip("சராசரி உடல்வாகு", "average body"),
            PromptChip("வளைவு நெளிவான உடல்வாகு", "curvy"),
            PromptChip("கொழுகொழுப்பான உடல்வாகு", "chubby"),
            PromptChip("சதைப்பற்றான உடல்வாகு", "heavy-set"),
            PromptChip("பெரிய / பருமனான உடல்வாகு", "plus-size"),
            PromptChip("எடுப்பான உடல்வாகு", "full-figured"),
            PromptChip("அகன்ற தோள்பட்டை", "broad shoulders")
        ),
        "இடுப்பு & தோற்றம்" to listOf(
            PromptChip("தட்டையான வயிறு", "flat belly"),
            PromptChip("மெலிந்த இடுப்பு", "slimmer waist"),
            PromptChip("அகன்ற இடுப்பு", "wide hips"),
            PromptChip("தடகள உடலமைப்பு", "athletic build")
        ),
        "நிலை & முழு உடல்" to listOf(
            PromptChip("தலை முதல் கால் வரை", "head to foot"),
            PromptChip("முழு உடல்", "full body portrait"),
            PromptChip("நிற்கும் நிலை", "standing pose"),
            PromptChip("உட்கார்ந்த நிலை", "sitting pose"),
            PromptChip("மடக்கிய முழங்கால்", "bent knees"),
            PromptChip("தூங்கும் நிலை", "sleeping pose"),
            PromptChip("மண்டியிட்ட நிலை", "kneeling pose"),
            PromptChip("வெறும் பாதம்", "bare feet"),
            PromptChip("நடக்கும் நிலை", "walking pose, natural stride")
        ),
        "Lighting & Style" to listOf(
            PromptChip("இயற்கை தோல்", "photorealistic skin, subtle skin pores"),
            PromptChip("இயற்கை வெளிச்சம்", "natural lighting"),
            PromptChip("Golden Hour", "warm golden hour sunlight, natural rim light"),
            PromptChip("South Indian Glam", "photorealistic South Indian woman, silk saree"),
            PromptChip("DSLR 35mm", "shot on 35mm DSLR, authentic photography, crisp environment"),
            PromptChip("DSLR 50mm", "shot on 50mm DSLR f/2.0, natural depth of field"),
            PromptChip("Ultra Sharp 4K", "RAW photo, ultra detailed textures, realistic hair strands")
        )
    )

    val DEFAULT_NEGATIVE_CHIPS: List<PromptChip> = listOf(
        PromptChip("No Close-Up", "close-up, headshot, cropped"),
        PromptChip("No Cropped Feet", "cut off feet, out of frame, cropped legs"),
        PromptChip("No Blur", "blurry, out of focus, motion blur"),
        PromptChip("Fix Hands", "deformed hands, extra fingers, mutated hands"),
        PromptChip("Natural Skin", "plastic skin, waxy, airbrushed"),
        PromptChip("No Text/Watermark", "watermark, text, signature, logo"),
        PromptChip("Clean Proportions", "bad anatomy, distorted body, extra limbs")
    )

    fun hasWideFraming(prompt: String): Boolean {
        val lower = prompt.lowercase()
        return listOf(
            "medium wide shot",
            "wide shot",
            "extreme wide shot",
            "full body",
            "head to foot",
            "head to toe",
            "head to feet",
            "distant framing",
            "distant camera"
        ).any { it in lower }
    }

    fun mergeTags(existing: String, extraCommaTags: String): String {
        val parts = splitTags(existing).toMutableList()
        for (t in splitTags(extraCommaTags)) {
            if (parts.none { it.equals(t, ignoreCase = true) }) {
                parts.add(t)
            }
        }
        return parts.joinToString(", ")
    }

    fun toggleTag(existing: String, tag: String): String {
        val targetParts = splitTags(tag)
        if (targetParts.isEmpty()) return existing
        val parts = splitTags(existing).toMutableList()
        val allPresent = targetParts.all { tp -> parts.any { it.equals(tp, ignoreCase = true) } }
        if (allPresent) {
            for (tp in targetParts) {
                parts.removeAll { it.equals(tp, ignoreCase = true) }
            }
        } else {
            for (tp in targetParts) {
                if (parts.none { it.equals(tp, ignoreCase = true) }) {
                    parts.add(tp)
                }
            }
        }
        return parts.joinToString(", ")
    }

    fun toggleExclusiveGroupTag(existing: String, groupFullTags: List<String>, selectedFullTag: String): String {
        val alreadyActive = isChipActive(existing, selectedFullTag)
        var parts = splitTags(existing).toMutableList()
        val groupSubTokens = groupFullTags.flatMap { splitTags(it) }.map { it.lowercase() }.toSet()
        parts = parts.filterNot { it.lowercase() in groupSubTokens }.toMutableList()
        if (!alreadyActive) {
            for (tp in splitTags(selectedFullTag)) {
                if (parts.none { it.equals(tp, ignoreCase = true) }) {
                    parts.add(tp)
                }
            }
        }
        return parts.joinToString(", ")
    }

    fun isChipActive(text: String, tag: String): Boolean {
        val targetParts = splitTags(tag)
        if (targetParts.isEmpty()) return false
        val activeSet = splitTags(text).map { it.lowercase() }.toSet()
        return targetParts.all { it.lowercase() in activeSet }
    }

    fun splitTags(text: String): List<String> =
        text.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    private val tokenRegex = Regex("""[A-Za-z0-9']+|[.,!?;:\-()/\[\]]|[^\sA-Za-z0-9.,!?;:\-()/\[\]']+""")

    fun estimateClipTokens(text: String): Int {
        val clean = text.trim()
        if (clean.isEmpty()) return 0
        var total = 0
        for (m in tokenRegex.findAll(clean)) {
            val w = m.value
            val t = when {
                w.length == 1 && !w[0].isLetterOrDigit() -> 1
                w.all { it.code < 128 } -> if (w.length <= 7) 1 else ((w.length + 4) / 5)
                else -> maxOf(1, (w.toByteArray().size + 1) / 2)
            }
            total += t
        }
        return total
    }
}
