package com.nvmkdream.clouddreamstudio

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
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
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nvmkdream.clouddreamstudio.ui.CloudDreamTheme
import com.nvmkdream.clouddreamstudio.ui.CloudSettingsScreen
import com.nvmkdream.clouddreamstudio.ui.GalleryHistoryScreen
import com.nvmkdream.clouddreamstudio.ui.ObsidianBg
import com.nvmkdream.clouddreamstudio.ui.ObsidianSurface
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

                Scaffold(
                    containerColor = ObsidianBg,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            title = { Text("Cloud Dream Studio", fontWeight = FontWeight.Bold) },
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianSurface)
                        )
                    },
                    bottomBar = {
                        NavigationBar(containerColor = ObsidianSurface) {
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleConnectIntent(intent)
    }

    private fun handleConnectIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "clouddream" && data.host == "connect") {
            data.getQueryParameter("url")?.let { vm.handleDeepLinkUrl(it) }
        }
    }
}
