package com.nvmkdream.clouddreamstudio.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.nvmkdream.clouddreamstudio.data.CloudFolderItem
import com.nvmkdream.clouddreamstudio.data.CloudPhotoItem
import com.nvmkdream.clouddreamstudio.data.CloudStyleItem
import com.nvmkdream.clouddreamstudio.data.CloudinaryBrowserRepository
import com.nvmkdream.clouddreamstudio.data.SavedAvatarShortcut
import kotlinx.coroutines.launch

private enum class PickerStep { CHARACTERS, STYLES, PHOTOS }

private fun parseHexColor(hex: String, fallback: Color = Color(0xFF9333EA)): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)

@Composable
fun CloudinaryPickerDialog(
    title: String,
    onDismiss: () -> Unit,
    onSelectUrl: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf(PickerStep.CHARACTERS) }
    var search by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    var characters by remember { mutableStateOf<List<CloudFolderItem>>(emptyList()) }
    var styles by remember { mutableStateOf(CloudinaryBrowserRepository.defaultStyles) }
    var selectedChar by remember { mutableStateOf<CloudFolderItem?>(null) }
    var savedAvatars by remember { mutableStateOf<List<SavedAvatarShortcut>>(emptyList()) }
    var currentFolderPath by remember { mutableStateOf("") }
    var currentFolderLabel by remember { mutableStateOf("") }
    var photos by remember { mutableStateOf<List<CloudPhotoItem>>(emptyList()) }

    fun loadCharacters() {
        scope.launch {
            loading = true
            characters = CloudinaryBrowserRepository.fetchCharacters()
            styles = CloudinaryBrowserRepository.fetchPhotoStyles()
            loading = false
        }
    }

    fun openFolder(folderPath: String, label: String) {
        currentFolderPath = folderPath
        currentFolderLabel = label
        step = PickerStep.PHOTOS
        photos = emptyList()
        scope.launch {
            loading = true
            photos = CloudinaryBrowserRepository.listImages(folderPath)
            loading = false
        }
    }

    fun openCharacter(item: CloudFolderItem) {
        selectedChar = item
        if (item.flatFolderPath != null) {
            openFolder(item.flatFolderPath, item.name)
            return
        }
        step = PickerStep.STYLES
        savedAvatars = emptyList()
        scope.launch {
            savedAvatars = CloudinaryBrowserRepository.fetchSavedAvatars(item.id)
        }
    }

    LaunchedEffect(Unit) { loadCharacters() }

    val filteredChars = remember(characters, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) characters
        else characters.filter { it.name.lowercase().contains(q) || it.id.lowercase().contains(q) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color(0xFF0B1020),
            contentColor = Color.White,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, GlassCardBorder),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.84f)
        ) {
            Column(Modifier.fillMaxSize().padding(14.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (step != PickerStep.CHARACTERS) {
                        IconButton(
                            onClick = {
                                when (step) {
                                    PickerStep.PHOTOS -> {
                                        if (selectedChar?.flatFolderPath != null) {
                                            selectedChar = null
                                            step = PickerStep.CHARACTERS
                                        } else {
                                            step = PickerStep.STYLES
                                        }
                                    }
                                    PickerStep.STYLES -> {
                                        selectedChar = null
                                        step = PickerStep.CHARACTERS
                                    }
                                    else -> Unit
                                }
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                    } else {
                        Icon(Icons.Default.Cloud, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(22.dp))
                    }

                    Column(Modifier.weight(1f)) {
                        Text(
                            text = when (step) {
                                PickerStep.CHARACTERS -> title
                                PickerStep.STYLES -> selectedChar?.name ?: title
                                PickerStep.PHOTOS -> currentFolderLabel
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when (step) {
                                PickerStep.CHARACTERS -> "Cloudinary • Select folder or character"
                                PickerStep.STYLES -> "Select Avatar or Style folder"
                                PickerStep.PHOTOS -> "$currentFolderPath (${photos.size})"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF94A3B8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = {
                            when (step) {
                                PickerStep.CHARACTERS -> loadCharacters()
                                PickerStep.STYLES -> selectedChar?.let { openCharacter(it) }
                                PickerStep.PHOTOS -> openFolder(currentFolderPath, currentFolderLabel)
                            }
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = CyanAccent, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color(0xFFCBD5E1), modifier = Modifier.size(20.dp))
                    }
                }

                Spacer(Modifier.height(10.dp))

                when (step) {
                    PickerStep.CHARACTERS -> {
                        // Quick flat folders: Avatars, Chips Image, Common
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(CloudinaryBrowserRepository.quickFolders) { qf ->
                                val accent = parseHexColor(qf.colorHex)
                                Surface(
                                    color = accent.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                                    modifier = Modifier.clickable { openCharacter(qf) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.Folder, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                        Text(qf.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text("Search AI Girl...", color = Color(0xFF64748B)) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF94A3B8)) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(Modifier.height(10.dp))

                        if (loading && characters.isEmpty()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = CyanAccent)
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(filteredChars, key = { it.id }) { ch ->
                                    val c = parseHexColor(ch.colorHex)
                                    Surface(
                                        color = Color(0xFF131B31),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, Color(0xFF263354)),
                                        modifier = Modifier.clickable { openCharacter(ch) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(c),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(ch.letter, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                            }
                                            Text(
                                                text = ch.name,
                                                color = Color.White,
                                                fontWeight = FontWeight.SemiBold,
                                                style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    PickerStep.STYLES -> {
                        val ch = selectedChar
                        if (savedAvatars.isNotEmpty()) {
                            Text(
                                "Saved Avatars (1-Tap)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = CyanAccent
                            )
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(savedAvatars) { av ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(74.dp)
                                            .clickable {
                                                onSelectUrl(av.url)
                                                onDismiss()
                                            }
                                    ) {
                                        AsyncImage(
                                            model = CloudinaryBrowserRepository.toThumbUrl(av.url, 240),
                                            contentDescription = av.label,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(72.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color(0xFF162038))
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(av.label, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1)
                                    }
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                        }

                        Text(
                            "Photo Style Folders",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFCBD5E1)
                        )
                        Spacer(Modifier.height(8.dp))

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(styles, key = { it.id }) { st ->
                                Surface(
                                    color = Color(0xFF131B31),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, VioletAccent.copy(alpha = 0.4f)),
                                    modifier = Modifier.clickable {
                                        if (ch != null) {
                                            openFolder("my-girls/${ch.id}/${st.folderName}", "${ch.name} • ${st.name}")
                                        }
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.Folder, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(18.dp))
                                        Text(st.name, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }

                    PickerStep.PHOTOS -> {
                        when {
                            loading -> {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CircularProgressIndicator(color = CyanAccent)
                                        Text("Loading Cloudinary photos...", color = Color(0xFF94A3B8), style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                            photos.isEmpty() -> {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("இந்த folder-ல் photos இல்லை", color = Color(0xFFCBD5E1), fontWeight = FontWeight.SemiBold)
                                        OutlinedButton(onClick = { openFolder(currentFolderPath, currentFolderLabel) }) {
                                            Text("Retry")
                                        }
                                    }
                                }
                            }
                            else -> {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(3),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(photos, key = { it.url }) { photo ->
                                        AsyncImage(
                                            model = photo.thumbnailUrl,
                                            contentDescription = photo.publicId,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .aspectRatio(0.82f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xFF162038))
                                                .clickable {
                                                    onSelectUrl(photo.url)
                                                    onDismiss()
                                                }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
