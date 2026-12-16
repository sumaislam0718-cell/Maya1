package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.MayaAiService
import com.example.data.MayaRepository
import com.example.data.PreferredLanguage
import com.example.firebase.configureAppCheck
import com.example.ui.MayaViewModel
import com.example.ui.StreamState
import com.example.ui.components.PasswordLockGate
import com.example.ui.screens.LiveStudioScreen
import com.example.ui.screens.MemoryTimelineScreen
import com.example.ui.screens.PhoneHubScreen
import com.example.ui.screens.SandboxScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.theme.CosmicSurface
import com.example.ui.theme.MayaLiveTheme
import com.example.widget.EXTRA_START_LIVE_VOICE

const val ROUTE_LIVE_STUDIO = "live_studio"
const val ROUTE_SANDBOX = "sandbox"
const val ROUTE_MEMORY_TIMELINE = "memory_timeline"
const val ROUTE_PHONE_HUB = "phone_hub"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase AI operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val launchedFromWidget = intent?.getBooleanExtra(EXTRA_START_LIVE_VOICE, false) == true

        setContent {
            MayaLiveTheme {
                MayaAppShell(startLiveVoiceFromWidget = launchedFromWidget)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}

@Composable
private fun MayaAppShell(startLiveVoiceFromWidget: Boolean = false) {
    val context = LocalContext.current
    val viewModel: MayaViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                MayaViewModel(
                    appContext = app.applicationContext,
                    repository = MayaRepository(app.applicationContext),
                    aiService = MayaAiService(app.applicationContext)
                )
            }
        }
    )

    val privacyLockState by viewModel.privacyLockState.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val customApiConfig by viewModel.customApiConfig.collectAsStateWithLifecycle()
    val voiceReadyLabel by viewModel.voiceReadyLabel.collectAsStateWithLifecycle()
    val voiceUploadNotice by viewModel.voiceUploadNotice.collectAsStateWithLifecycle()
    val customApiTestResult by viewModel.customApiTestResult.collectAsStateWithLifecycle()

    val profile = (profileState as? StreamState.Success)?.data

    var widgetHandled by remember { mutableStateOf(false) }
    LaunchedEffect(startLiveVoiceFromWidget, privacyLockState.isLockedNow) {
        if (startLiveVoiceFromWidget && !privacyLockState.isLockedNow && !widgetHandled) {
            widgetHandled = true
            val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            if (hasMic) {
                viewModel.toggleLiveVoiceMode(true)
            }
        }
    }

    if (privacyLockState.isLockedNow) {
        PasswordLockGate(
            companionName = profile?.companionName ?: "মায়া",
            onSubmitPassword = { pw -> viewModel.unlockApp(pw) }
        )
        return
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_LIVE_STUDIO

    var showSettings by remember { mutableStateOf(false) }

    val navItems = listOf(
        Triple(ROUTE_LIVE_STUDIO, "Maya Live", Pair(Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq)),
        Triple(ROUTE_SANDBOX, "Sandbox", Pair(Icons.Rounded.Build, Icons.Outlined.Build)),
        Triple(ROUTE_MEMORY_TIMELINE, "Memory", Pair(Icons.Rounded.Memory, Icons.Outlined.Memory)),
        Triple(ROUTE_PHONE_HUB, "Phone", Pair(Icons.Rounded.PhoneAndroid, Icons.Outlined.PhoneAndroid))
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = CosmicSurface) {
                        navItems.forEach { (route, label, icons) ->
                            val selected = currentRoute == route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(route) {
                                            popUpTo(ROUTE_LIVE_STUDIO) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("nav_${route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
            ) {
                if (useRail) {
                    NavigationRail(containerColor = CosmicSurface) {
                        navItems.forEach { (route, label, icons) ->
                            val selected = currentRoute == route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(route) {
                                            popUpTo(ROUTE_LIVE_STUDIO) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_LIVE_STUDIO,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_LIVE_STUDIO) {
                        LiveStudioScreen(
                            viewModel = viewModel,
                            onOpenSettings = { showSettings = true },
                            onOpenSandbox = {
                                navController.navigate(ROUTE_SANDBOX) {
                                    popUpTo(ROUTE_LIVE_STUDIO) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                    composable(ROUTE_SANDBOX) {
                        SandboxScreen(viewModel = viewModel)
                    }
                    composable(ROUTE_MEMORY_TIMELINE) {
                        MemoryTimelineScreen(viewModel = viewModel)
                    }
                    composable(ROUTE_PHONE_HUB) {
                        PhoneHubScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }

    if (showSettings) {
        SettingsSheet(
            profile = profile,
            customApiConfig = customApiConfig,
            privacyLockState = privacyLockState,
            voiceReadyLabel = voiceReadyLabel,
            voiceUploadNotice = voiceUploadNotice,
            customApiTestResult = customApiTestResult,
            onTestVoice = { pitch, speed, lang ->
                viewModel.voiceEngine.updateVoiceTuning(pitch, speed, lang)
                val sample = if (lang == PreferredLanguage.ENGLISH) {
                    "Hi! I am Maya, your emotional companion. How are you feeling today?"
                } else {
                    "হ্যালো! আমি মায়া, তোমার সব সময়ের সাথী। আজকে তোমার মন কেমন আছে?"
                }
                viewModel.voiceEngine.speak(sample)
            },
            onUploadCustomVoice = { uri -> viewModel.uploadCustomVoiceSample(uri) },
            onPlayUploadedSample = { viewModel.playUploadedVoiceSample() },
            onSelectVoiceSourceMode = { mode -> viewModel.selectVoiceSourceMode(mode) },
            onToggleAutoMoodDetect = { enabled -> viewModel.toggleAutoMoodDetect(enabled) },
            onSetPasswordAndLock = { pw -> viewModel.setPasswordAndLock(pw) },
            onLockAppNow = { viewModel.lockAppNow() },
            onClearPasswordLock = { viewModel.clearPasswordLock() },
            onSaveCustomApi = { cfg -> viewModel.saveCustomApiConfig(cfg) },
            onTestCustomApi = { cfg -> viewModel.testCustomApiConnection(cfg) },
            onSave = { display, companion, lang, pitch, speed ->
                viewModel.saveSettings(display, companion, lang, pitch, speed)
            },
            onDismiss = {
                viewModel.clearCustomApiNotice()
                showSettings = false
            }
        )
    }
}
