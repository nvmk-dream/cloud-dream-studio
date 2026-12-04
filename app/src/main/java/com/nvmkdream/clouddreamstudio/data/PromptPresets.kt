package com.nvmkdream.clouddreamstudio.data

data class ExpandedDressPrompts(
    val prompt: String,
    val negativePrompt: String
)

object PromptPresets {
    // Shot Sizes from reference Shot Sizes guide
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

    // Complete Quick Prompt Chip Categories:
    // Includes natural Dressing Style folds (Saree / Nighty / Pavadai) + ALL inpaint-Hcode91-StableAndroid chips + Photography
    val QUICK_CATEGORIES: LinkedHashMap<String, List<PromptChip>> = linkedMapOf(
        "உடை மடிப்பு" to listOf(
            PromptChip(
                "புடவை முட்டி வரை சொருகி",
                "traditional full-length saree pulled upward and tucked snugly at knee level waist with thick bunched fabric folds around waist and hips, bare calves below knees"
            ),
            PromptChip(
                "நைட்டி முட்டி வரை சொருகி",
                "full-length cotton nighty lifted upward and tucked into waist around knee height with thick bunched wrinkled fabric folds, bare calves below knees"
            ),
            PromptChip(
                "பாவாடை முட்டி வரை ஏற்றி",
                "long pavadai skirt hem hitched upward to knee level and gathered tightly into waist with crinkled bunched pleats, bare calves below knees"
            ),
            PromptChip(
                "மடித்து கட்டிய புடவை",
                "cotton saree pleated and tucked firmly at waist in heavy realistic cloth folds above knees, natural drape tension"
            ),
            PromptChip(
                "சாதாரண புடவை",
                "traditional full-length saree with crisp vertical center pleats and flowing pallu draped over shoulder"
            ),
            PromptChip(
                "நைட்டி",
                "comfortable full-length cotton house nighty dress with natural soft fabric drape"
            ),
            PromptChip(
                "நீள பாவாடை",
                "traditional long flowing pavadai skirt down to ankles with soft gathered waist folds"
            ),
            PromptChip(
                "நாகரிகமான நேர்த்தியான புடவை",
                "traditional full floor-length saree draped modestly to ankles, crisp vertical center pleats, neatly pinned pallu and smooth unbroken hemline"
            )
        ),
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
        "வயிறு & தொடை" to listOf(
            PromptChip("தட்டையான வயிறு", "flat belly"),
            PromptChip("இடுப்பு மடிப்பு", "muffin top"),
            PromptChip("அடிவயிற்றுத் தொப்பை", "lower belly"),
            PromptChip("பருமனான தொடை", "thick thighs"),
            PromptChip("கனமான தொடை", "heavy thighs"),
            PromptChip("அகன்ற இடுப்பு", "wide hips"),
            PromptChip("பெரிய பின்பகுதி", "big butt"),
            PromptChip("மெலிந்த இடுப்பு", "slimmer waist"),
            PromptChip("மெலிந்த தொடை", "slender thighs"),
            PromptChip("தடகள உடலமைப்பு", "athletic build")
        ),
        "நிலை & முழு உடல்" to listOf(
            PromptChip("தலை முதல் கால் வரை", "head to foot"),
            PromptChip("முழு உடல்", "full body portrait"),
            PromptChip("நிற்கும் நிலை", "standing pose"),
            PromptChip("உட்கார்ந்த நிலை", "sitting pose"),
            PromptChip("கால் விரித்து உட்கார்ந்து", "sitting legs apart"),
            PromptChip("மடக்கிய முழங்கால்", "bent knees"),
            PromptChip("படுக்கையில் படுத்து", "lying on bed"),
            PromptChip("தூங்கும் நிலை", "sleeping pose"),
            PromptChip("கால் விரித்த நிலை", "legs spread wide"),
            PromptChip("திறந்த கால்கள்", "open legs"),
            PromptChip("மண்டியிட்ட நிலை", "kneeling pose"),
            PromptChip("வெறும் பாதம்", "bare feet"),
            PromptChip("நடக்கும் நிலை", "walking pose, natural stride")
        ),
        "மார்பகம்" to listOf(
            PromptChip("பெரிய மார்பகம்", "large breasts"),
            PromptChip("மிகப் பெரிய மார்பகம்", "huge breasts"),
            PromptChip("நடுத்தர மார்பகம்", "medium breasts"),
            PromptChip("சிறிய மார்பகம்", "small breasts"),
            PromptChip("உறுதியான மார்பகம்", "perky breasts"),
            PromptChip("இயற்கை தொங்கும் மார்பகம்", "natural sagging breasts"),
            PromptChip("கனமான மார்பகம்", "heavy breasts"),
            PromptChip("உப்பிய காம்பு", "puffy nipples"),
            PromptChip("விறைத்த காம்பு", "erect nipples"),
            PromptChip("சிறிய காம்பு", "small nipples"),
            PromptChip("பெரிய கருவளையம்", "large areola"),
            PromptChip("கருமையான கருவளையம்", "dark areola"),
            PromptChip("இளஞ்சிவப்பு காம்பு", "pink nipples"),
            PromptChip("உள்ளடங்கிய காம்பு", "inverted nipples")
        ),
        "NSFW" to listOf(
            PromptChip("உடை இல்லாமல்", "nude"),
            PromptChip("நிர்வாணம்", "naked"),
            PromptChip("தணிக்கை இல்லை", "uncensored"),
            PromptChip("இயற்கை தோல்", "photorealistic skin"),
            PromptChip("இயற்கை வெளிச்சம்", "natural lighting"),
            PromptChip("துல்லிய உடல் அமைப்பு", "anatomically detailed")
        ),
        "ஆண்" to listOf(
            PromptChip("தசைப்பிடிப்பான ஆண்", "muscular man"),
            PromptChip("பெரிய ஆணுறுப்பு", "big cock"),
            PromptChip("தடித்த தண்டு", "thick shaft"),
            PromptChip("விறைத்த நிலை", "erect penis"),
            PromptChip("நரம்பு தெரியும்", "veiny"),
            PromptChip("அகன்ற தோள்பட்டை", "broad shoulders")
        ),
        "முடி" to listOf(
            PromptChip("இயற்கை அந்தரங்க முடி", "natural pubic hair"),
            PromptChip("அடர்த்தியான அந்தரங்க முடி", "thick pubic hair"),
            PromptChip("சீரமைக்கப்பட்ட முடி", "trimmed pubic hair"),
            PromptChip("முடி நிறைந்த பிறப்புறுப்பு", "hairy pussy"),
            PromptChip("இயற்கை உடல் முடி", "natural body hair"),
            PromptChip("அக்குள் முடி", "armpit hair"),
            PromptChip("மார்பு முடி", "chest hair")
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
        PromptChip("Anti-Cut Skirt", "cropped mini saree, tailored short hem, cut-off skirt seam, stiff straight hem, short mini skirt"),
        PromptChip("No Close-Up", "close-up, headshot, cropped"),
        PromptChip("No Cropped Feet", "cut off feet, out of frame, cropped legs"),
        PromptChip("No Blur", "blurry, out of focus, motion blur"),
        PromptChip("Fix Hands", "deformed hands, extra fingers, mutated hands"),
        PromptChip("Natural Skin", "plastic skin, waxy, airbrushed"),
        PromptChip("No Text/Watermark", "watermark, text, signature, logo"),
        PromptChip("Clean Proportions", "bad anatomy, distorted body, extra limbs")
    )

    private val ANTI_CUT_SKIRT_TERMS =
        "cropped mini saree, tailored short hem, cut-off skirt seam, stiff straight hem, short mini skirt"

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

    fun hasDressTuckCue(prompt: String): Boolean {
        val lower = prompt.lowercase()
        return prompt.contains("முட்டி") ||
            prompt.contains("சொருகி") ||
            prompt.contains("சொருக") ||
            prompt.contains("ஏற்றி") ||
            prompt.contains("மடித்து கட்டிய") ||
            lower.contains("tucked") ||
            lower.contains("pulled upward") ||
            lower.contains("hitched upward") ||
            lower.contains("unpleated")
    }

    fun expandDressStylePhysics(
        rawPrompt: String,
        rawNegative: String
    ): ExpandedDressPrompts {
        var prompt = rawPrompt.trim()
        var negative = rawNegative.trim()
        val lower = prompt.lowercase()

        val hasNighty = lower.contains("nighty") ||
            lower.contains("nightgown") ||
            prompt.contains("நைட்டி")
        val hasPavadai = lower.contains("pavadai") ||
            lower.contains("skirt") ||
            prompt.contains("பாவாடை")
        val hasSaree = lower.contains("saree") ||
            lower.contains("sari") ||
            prompt.contains("புடவை") ||
            prompt.contains("சேலை")

        val hasTuckOrLift = hasDressTuckCue(prompt) ||
            lower.contains("tuck") ||
            lower.contains("knee")

        val hasFormalPleat = prompt.contains("நாகரிகமான") ||
            prompt.contains("முறையாக") ||
            prompt.contains("நேர்த்தியான") ||
            (lower.contains("pleated") && !lower.contains("unpleated"))

        if (hasTuckOrLift) {
            val alreadyExpanded = lower.contains("twisted horizontal bunched") ||
                lower.contains("thick bunched wrinkled fabric folds") ||
                lower.contains("crinkled bunched pleats") ||
                lower.contains("never a cut short skirt")
            if (!alreadyExpanded) {
                val physics = when {
                    hasNighty -> "full-length nighty fabric lifted upward to knee level and tucked thickly into waist in dense gathered horizontal cloth creases and overhanging fabric fold, bare calves below knees, never a cut short skirt"
                    hasPavadai -> "long pavadai skirt hem hitched upward to knee level and gathered tightly tucked into waist with crinkled bunched pleats, bare lower legs below knees, never a cut short skirt"
                    else -> "full-length saree cloth pulled upward from ankle hem to knee level and tightly gathered and tucked into waistband in thick twisted horizontal bunched fabric rolls around waist and hip, diagonal folded fabric creases above knees, realistic bare calves below knees, heavy authentic cloth tension, never a cut short skirt"
                }
                prompt = if (prompt.isEmpty()) physics else "$prompt, $physics"
            }
            negative = mergeTags(negative, ANTI_CUT_SKIRT_TERMS)
        } else if (hasFormalPleat && hasSaree && !lower.contains("crisp vertical center pleats")) {
            val formal = "traditional full floor-length saree draped modestly to ankles, crisp vertical center pleats, neatly pinned pallu and smooth unbroken hemline"
            prompt = if (prompt.isEmpty()) formal else "$prompt, $formal"
        }

        return ExpandedDressPrompts(prompt = prompt, negativePrompt = negative)
    }

    fun expandVideoMotionDressPhysics(
        rawMotion: String,
        rawNegative: String
    ): ExpandedDressPrompts {
        var motion = rawMotion.trim()
        var negative = rawNegative.trim()
        val lower = motion.lowercase()

        val mentionsTraditionalGarment = hasDressTuckCue(motion) ||
            lower.contains("saree") ||
            lower.contains("sari") ||
            lower.contains("nighty") ||
            lower.contains("pavadai") ||
            lower.contains("fold") ||
            lower.contains("pleat") ||
            motion.contains("புடவை") ||
            motion.contains("நைட்டி") ||
            motion.contains("பாவாடை") ||
            motion.contains("மடிப்பு") ||
            motion.contains("பிரி")

        if (mentionsTraditionalGarment) {
            if (!lower.contains("natural tucked fabric folds")) {
                motion = "$motion, preserve natural tucked fabric folds and realistic cloth crease physics without cutting or shortening garment hem"
            }
            negative = mergeTags(negative, ANTI_CUT_SKIRT_TERMS)
        }

        return ExpandedDressPrompts(prompt = motion, negativePrompt = negative)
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
