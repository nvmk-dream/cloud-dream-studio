package com.nvmkdream.clouddreamstudio

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nvmkdream.clouddreamstudio.ui.CloudDreamTheme
import com.nvmkdream.clouddreamstudio.ui.CloudSettingsScreen
import com.nvmkdream.clouddreamstudio.ui.GalleryHistoryScreen
import com.nvmkdream.clouddreamstudio.ui.GlassBarBg
import com.nvmkdream.clouddreamstudio.ui.PhotoStudioScreen
import com.nvmkdream.clouddreamstudio.ui.StudioTab
import com.nvmkdream.clouddreamstudio.ui.StudioViewModel
import com.nvmkdream.clouddreamstudio.ui.VideoStudioScreen

class MainActivity : ComponentActivity() {
    private val vm: StudioViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handleConnectIntent(intent)
        setContent {
            CloudDreamTheme {
                val state by vm.ui.collectAsStateWithLifecycle()
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(state.toastMessage) {
                    state.toastMessage?.let { msg ->
                        snackbarHostState.showSnackbar(msg)
                        vm.clearToast()
                    }
                }

                Box(Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.bg_studio_feather),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFF0A0E1C).copy(alpha = 0.22f),
                                        Color(0xFF071122).copy(alpha = 0.16f),
                                        Color(0xFF061526).copy(alpha = 0.28f)
                                    )
                                )
                            )
                    )

                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            TopAppBar(
                                title = { Text("Cloud Dream Studio", fontWeight = FontWeight.Bold) },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = GlassBarBg,
                                    titleContentColor = Color.White
                                )
                            )
                        },
                        bottomBar = {
                            NavigationBar(containerColor = GlassBarBg) {
                                NavigationBarItem(
                                    selected = state.activeTab == StudioTab.PHOTO,
                                    onClick = { vm.selectTab(StudioTab.PHOTO) },
                                    icon = { Icon(Icons.Default.AutoAwesome, contentDescription = "Photo") },
                                    label = { Text("Photo") }
                                )
                                NavigationBarItem(
                                    selected = state.activeTab == StudioTab.VIDEO,
                                    onClick = { vm.selectTab(StudioTab.VIDEO) },
                                    icon = { Icon(Icons.Default.Movie, contentDescription = "Video") },
                                    label = { Text("Video") }
                                )
                                NavigationBarItem(
                                    selected = state.activeTab == StudioTab.GALLERY,
                                    onClick = { vm.selectTab(StudioTab.GALLERY) },
                                    icon = { Icon(Icons.Default.PhotoLibrary, contentDescription = "Gallery") },
                                    label = { Text("Gallery") }
                                )
                                NavigationBarItem(
                                    selected = state.activeTab == StudioTab.SETTINGS,
                                    onClick = { vm.selectTab(StudioTab.SETTINGS) },
                                    icon = { Icon(Icons.Default.Settings, contentDescription = "Cloud") },
                                    label = { Text("Cloud") }
                                )
                            }
                        }
                    ) { innerPadding ->
                        Box(Modifier.fillMaxSize().padding(innerPadding)) {
                            when (state.activeTab) {
                                StudioTab.PHOTO -> PhotoStudioScreen(state, vm)
                                StudioTab.VIDEO -> VideoStudioScreen(state, vm)
                                StudioTab.GALLERY -> GalleryHistoryScreen(state, vm)
                                StudioTab.SETTINGS -> CloudSettingsScreen(state, vm)
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleConnectIntent(intent)
    }

    private fun handleConnectIntent(intent: Intent?) {
        if (intent == null) return
        val data = intent.data
        if (data != null && data.scheme == "clouddream" && data.host == "connect") {
            data.getQueryParameter("url")?.let { vm.handleDeepLinkUrl(it) }
        }
        val prompt = intent.getStringExtra("cloud_dream_prompt")?.trim()
        val faceUrl = (intent.getStringExtra("cloud_dream_face_url")
            ?: intent.getStringExtra("cloud_dream_source_url"))?.trim()
        val dressUrl = (intent.getStringExtra("cloud_dream_dress_url")
            ?: intent.getStringExtra("cloud_dream_sample_url"))?.trim()
        val characterName = intent.getStringExtra("cloud_dream_character_name")?.trim()
        if (!prompt.isNullOrEmpty() || !faceUrl.isNullOrEmpty() || !dressUrl.isNullOrEmpty()) {
            vm.applyBridgeExtras(prompt, faceUrl, dressUrl, characterName)
        }
    }
}
