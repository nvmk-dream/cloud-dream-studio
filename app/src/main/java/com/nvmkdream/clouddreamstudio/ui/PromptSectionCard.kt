package com.nvmkdream.clouddreamstudio.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nvmkdream.clouddreamstudio.data.CloudEngine
import com.nvmkdream.clouddreamstudio.data.PromptChip
import com.nvmkdream.clouddreamstudio.data.PromptPresets

@Composable
fun glassTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = GlassInputBg,
    unfocusedContainerColor = GlassInputBg,
    focusedBorderColor = CyanAccent,
    unfocusedBorderColor = GlassCardBorder,
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedLabelColor = CyanAccent,
    unfocusedLabelColor = Color(0xFFCBD5E1),
    cursorColor = CyanAccent
)

@Composable
fun PromptSectionCard(
    state: StudioUiState,
    vm: StudioViewModel,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf("All") }
    var showAddPromptDialog by remember { mutableStateOf(false) }
    var showAddNegativeDialog by remember { mutableStateOf(false) }
    var pendingDeletePromptChip by remember { mutableStateOf<PromptChip?>(null) }
    var pendingDeleteNegChip by remember { mutableStateOf<PromptChip?>(null) }

    val wideActive = remember(state.prompt) { PromptPresets.hasWideFraming(state.prompt) }
    val dressFoldActive = remember(state.prompt) { PromptPresets.hasDressTuckCue(state.prompt) }
    val posTokens = remember(state.prompt) { PromptPresets.estimateClipTokens(state.prompt) }
    val posLimit = if (posTokens <= 75) 75 else ((posTokens - 1) / 75 + 1) * 75
    val posChunkNum = ((maxOf(1, posTokens) - 1) / 75) + 1
    val posBalance = posLimit - posTokens

    val negTokens = remember(state.negativePrompt) { PromptPresets.estimateClipTokens(state.negativePrompt) }
    val negLimit = if (negTokens <= 75) 75 else ((negTokens - 1) / 75 + 1) * 75

    val categories = remember { listOf("All") + PromptPresets.QUICK_CATEGORIES.keys.toList() + listOf("Custom") }
    val activeCategoryChips = remember(selectedCategory, state.customPromptChips) {
        val raw = when (selectedCategory) {
            "All" -> state.customPromptChips + PromptPresets.QUICK_CATEGORIES.values.flatten()
            "Custom" -> state.customPromptChips
            else -> PromptPresets.QUICK_CATEGORIES[selectedCategory].orEmpty()
        }
        raw.distinctBy { it.tag.lowercase() }
    }
    val negChips = remember(state.customNegativeChips) {
        (state.customNegativeChips + PromptPresets.DEFAULT_NEGATIVE_CHIPS).distinctBy { it.tag.lowercase() }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
        border = BorderStroke(1.dp, GlassCardBorder),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Shot Size (Framing)", style = MaterialTheme.typography.labelMedium, color = CyanAccent, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (dressFoldActive) {
                        Text(
                            "Dress Fold Guard ON",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFFDE047),
                            modifier = Modifier
                                .background(Color(0xFFF59E0B).copy(alpha = 0.22f), RoundedCornerShape(50))
                                .border(1.dp, Color(0xFFFBBF24).copy(alpha = 0.55f), RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    if (wideActive) {
                        Text(
                            "Wide Guard ON",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldOk,
                            modifier = Modifier
                                .background(EmeraldOk.copy(alpha = 0.16f), RoundedCornerShape(50))
                                .border(1.dp, EmeraldOk.copy(alpha = 0.45f), RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PromptPresets.SHOT_SIZES.forEach { chip ->
                    val isOn = PromptPresets.isChipActive(state.prompt, chip.tag)
                    ToggleChipPill(
                        label = chip.label,
                        isOn = isOn,
                        accent = CyanAccent,
                        onClick = { vm.toggleShotSizeChip(chip.tag) }
                    )
                }
            }

            Text("Camera Angle & Lens", style = MaterialTheme.typography.labelMedium, color = Color(0xFFC4B5FD), fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PromptPresets.CAMERA_ANGLES.forEach { chip ->
                    val isOn = PromptPresets.isChipActive(state.prompt, chip.tag)
                    ToggleChipPill(
                        label = chip.label,
                        isOn = isOn,
                        accent = VioletAccent,
                        onClick = { vm.togglePromptChip(chip.tag) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Quick Prompt Chips", style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold)
                if (state.customPromptChips.isNotEmpty()) {
                    Text("Tap × or long-press custom to delete", fontSize = 10.sp, color = Color(0xFFCBD5E1))
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { cat ->
                    val active = cat == selectedCategory
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (active) VioletAccent else GlassInputBg)
                            .border(1.dp, if (active) VioletAccent else GlassCardBorder, RoundedCornerShape(50))
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = cat,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ActionAddPill(
                    text = "+ Custom",
                    accent = CyanAccent,
                    onClick = { showAddPromptDialog = true },
                    modifier = Modifier.testTag("add_custom_prompt_chip_btn")
                )
                activeCategoryChips.forEach { chip ->
                    val isOn = PromptPresets.isChipActive(state.prompt, chip.tag)
                    ToggleChipPill(
                        label = chip.label,
                        isOn = isOn,
                        accent = Color(0xFFE879F9),
                        isCustom = chip.isCustom,
                        onClick = { vm.togglePromptChip(chip.tag) },
                        onDeleteCustom = if (chip.isCustom) { { pendingDeletePromptChip = chip } } else null
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Prompt (எழுதியது Output வந்தாலும் மாறாது)", style = MaterialTheme.typography.labelMedium, color = Color(0xFFE2E8F0))
                if (state.prompt.isNotBlank()) {
                    TextButton(
                        onClick = { vm.setPrompt("") },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.heightIn(min = 32.dp)
                    ) {
                        Text("Clear", fontSize = 12.sp, color = RoseError)
                    }
                }
            }

            OutlinedTextField(
                value = state.prompt,
                onValueChange = vm::setPrompt,
                placeholder = { Text("e.g. Full body portrait of a smiling young woman in navy silk saree in garden, wide shot...", color = Color(0xFF94A3B8)) },
                minLines = 3,
                maxLines = 6,
                colors = glassTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("photo_prompt_input")
            )

            val tokenColor = when {
                posTokens > 75 -> Color(0xFFF472B6)
                posTokens >= 60 -> Color(0xFFC084FC)
                else -> CyanAccent
            }
            val chunkTag = if (posTokens > 75) " (Chunk $posChunkNum)" else ""
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Tokens: $posTokens / $posLimit$chunkTag • மீதி (Balance): $posBalance",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tokenColor
                )
                LinearProgressIndicator(
                    progress = { (posTokens.toFloat() / posLimit.toFloat()).coerceIn(0f, 1f) },
                    color = tokenColor,
                    trackColor = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50))
                )
            }

            HorizontalDivider(color = GlassCardBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Negative Prompt ($negTokens / $negLimit)", style = MaterialTheme.typography.labelMedium, color = Color(0xFFFDA4AF), fontWeight = FontWeight.Bold)
                if (state.negativePrompt.isNotBlank()) {
                    TextButton(
                        onClick = { vm.setNegativePrompt("") },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.heightIn(min = 32.dp)
                    ) {
                        Text("Clear", fontSize = 12.sp, color = RoseError)
                    }
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ActionAddPill(
                    text = "+ Add Negative",
                    accent = RoseError,
                    onClick = { showAddNegativeDialog = true },
                    modifier = Modifier.testTag("add_custom_negative_chip_btn")
                )
                negChips.forEach { chip ->
                    val isOn = PromptPresets.isChipActive(state.negativePrompt, chip.tag)
                    ToggleChipPill(
                        label = chip.label,
                        isOn = isOn,
                        accent = RoseError,
                        isCustom = chip.isCustom,
                        onClick = { vm.toggleNegativeChip(chip.tag) },
                        onDeleteCustom = if (chip.isCustom) { { pendingDeleteNegChip = chip } } else null
                    )
                }
            }

            OutlinedTextField(
                value = state.negativePrompt,
                onValueChange = vm::setNegativePrompt,
                placeholder = { Text("e.g. close-up, cropped, blurry, deformed hands, watermark", color = Color(0xFF94A3B8)) },
                minLines = 2,
                maxLines = 4,
                colors = glassTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("photo_negative_input")
            )

            if (dressFoldActive) {
                Text(
                    "Auto Dress Fold Guard ON: natural tucked saree/nighty/pavadai folds preserved; cut skirt auto-blocked.",
                    fontSize = 11.sp,
                    color = Color(0xFFFDE047)
                )
            }
            if (wideActive) {
                Text(
                    "Auto Wide Guard active: close-up & headshot auto-excluded during generation.",
                    fontSize = 11.sp,
                    color = EmeraldOk
                )
            } else if (state.engine == CloudEngine.HF_ZEROGPU) {
                Text(
                    "Note: ComfyUI Cloud & Wan Video use Negative Prompt directly.",
                    fontSize = 11.sp,
                    color = Color(0xFFCBD5E1)
                )
            }
        }
    }

    if (showAddPromptDialog) {
        AddCustomChipDialog(
            title = "Add Custom Prompt Chip",
            tagHint = "e.g. wide shot in temple garden, silk saree",
            onDismiss = { showAddPromptDialog = false },
            onSave = { label, tag ->
                vm.addCustomPromptChip(label, tag)
                showAddPromptDialog = false
            }
        )
    }

    if (showAddNegativeDialog) {
        AddCustomChipDialog(
            title = "Add Negative Prompt Chip",
            tagHint = "e.g. cropped head, extra fingers, text",
            onDismiss = { showAddNegativeDialog = false },
            onSave = { label, tag ->
                vm.addCustomNegativeChip(label, tag)
                showAddNegativeDialog = false
            }
        )
    }

    pendingDeletePromptChip?.let { chip ->
        ConfirmDeleteChipDialog(
            chip = chip,
            onDismiss = { pendingDeletePromptChip = null },
            onConfirm = {
                vm.deleteCustomPromptChip(chip.tag)
                pendingDeletePromptChip = null
            }
        )
    }

    pendingDeleteNegChip?.let { chip ->
        ConfirmDeleteChipDialog(
            chip = chip,
            onDismiss = { pendingDeleteNegChip = null },
            onConfirm = {
                vm.deleteCustomNegativeChip(chip.tag)
                pendingDeleteNegChip = null
            }
        )
    }
}

@Composable
private fun ActionAddPill(
    text: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(50))
            .background(accent.copy(alpha = 0.22f))
            .border(1.dp, accent, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(4.dp))
        Text(text.removePrefix("+ "), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ToggleChipPill(
    label: String,
    isOn: Boolean,
    accent: Color,
    isCustom: Boolean = false,
    onClick: () -> Unit,
    onDeleteCustom: (() -> Unit)? = null
) {
    val bg = if (isOn) accent.copy(alpha = 0.28f) else GlassInputBg
    val border = if (isOn) accent else GlassCardBorder
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(50))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onDeleteCustom
            )
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = if (isOn) "✓ $label" else "+ $label",
            fontSize = 12.sp,
            fontWeight = if (isOn) FontWeight.Bold else FontWeight.Medium,
            color = if (isOn) Color.White else Color(0xFFE2E8F0),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (isCustom && onDeleteCustom != null) {
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Delete custom chip",
                tint = Color(0xFFFDA4AF),
                modifier = Modifier
                    .size(15.dp)
                    .clickable(onClick = onDeleteCustom)
            )
        }
    }
}

@Composable
private fun AddCustomChipDialog(
    title: String,
    tagHint: String,
    onDismiss: () -> Unit,
    onSave: (label: String, tag: String) -> Unit
) {
    var labelInput by remember { mutableStateOf("") }
    var tagInput by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF10182C),
        titleContentColor = Color.White,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = labelInput,
                    onValueChange = { labelInput = it },
                    label = { Text("Display Name (Optional, Tamil/English)") },
                    singleLine = true,
                    colors = glassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tagInput,
                    onValueChange = { tagInput = it },
                    label = { Text("Prompt Tag (English சிறந்தது)") },
                    placeholder = { Text(tagHint, color = Color(0xFF94A3B8)) },
                    singleLine = true,
                    colors = glassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (tagInput.isNotBlank()) onSave(labelInput, tagInput) },
                enabled = tagInput.isNotBlank()
            ) {
                Text("Save", color = CyanAccent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color(0xFFCBD5E1))
            }
        }
    )
}

@Composable
private fun ConfirmDeleteChipDialog(
    chip: PromptChip,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF10182C),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFE2E8F0),
        title = { Text("Remove Custom Chip?") },
        text = { Text("Delete '${chip.label}' (${chip.tag})?") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete", color = RoseError, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color(0xFFCBD5E1))
            }
        }
    )
}
