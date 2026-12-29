package com.example

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsInputAntenna
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SettingsInputAntenna
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.example.ui.NexoraViewModel
import com.example.ui.UiFeedback
import com.example.ui.components.NexoraScreenBackground
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NetworkControlScreen
import com.example.ui.screens.PhoneInfoScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SignalAnalyzerScreen
import com.example.ui.screens.SpeedTestScreen
import com.example.ui.theme.LocalNexoraStrings
import com.example.ui.theme.NexoraCardBorder
import com.example.ui.theme.NexoraCyanGlow
import com.example.ui.theme.NexoraDeepNavy
import com.example.ui.theme.NexoraElectricBlue
import com.example.ui.theme.NexoraMidnightBg
import com.example.ui.theme.NexoraTextMuted
import com.example.ui.theme.NexoraTheme
import kotlinx.coroutines.delay

object NexoraRoutes {
    const val HOME = "home"
    const val NETWORK = "network"
    const val ANALYZER = "analyzer"
    const val SPEED_TEST = "speed_test"
    const val SETTINGS = "settings"
    const val PHONE_INFO = "phone_info"
}

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val container = (application as NexoraApplication).container
        setContent {
            val vm: NexoraViewModel = viewModel(factory = NexoraViewModel.Factory(container))
            val prefs by vm.preferences.collectAsStateWithLifecycle()

            NexoraTheme(languageCode = prefs.languageCode) {
                NexoraAppRoot(vm = vm)
            }
        }
    }
}

@Composable
private fun NexoraAppRoot(vm: NexoraViewModel) {
    val s = LocalNexoraStrings.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val snapshot by vm.snapshot.collectAsStateWithLifecycle()
    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val samples by vm.signalSamples.collectAsStateWithLifecycle()
    val diagnostic by vm.diagnostic.collectAsStateWithLifecycle()
    val engineState by vm.engineState.collectAsStateWithLifecycle()
    val speedTest by vm.speedTest.collectAsStateWithLifecycle()
    val speedHistory by vm.speedHistory.collectAsStateWithLifecycle()
    val engineEvents by vm.engineEvents.collectAsStateWithLifecycle()
    val isRefreshing by vm.isRefreshing.collectAsStateWithLifecycle()

    var showSplash by remember { mutableStateOf(true) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        vm.refreshNow(showSpinner = true)
    }

    val requestAllPermissions = {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.READ_PHONE_STATE,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        )
    }

    val requestLocationOnly = {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        )
    }

    // Re-read real telephony status whenever returning from Android System Settings
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshNow(showSpinner = false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        delay(1250)
        showSplash = false
    }

    LaunchedEffect(vm.feedback, prefs.languageCode) {
        vm.feedback.collect { item ->
            if (item is UiFeedback.Message) {
                val text = if (prefs.languageCode == "ar") item.ar else item.en
                snackbarHostState.showSnackbar(text)
            }
        }
    }

    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route ?: NexoraRoutes.HOME

    val tabs = remember(s) {
        listOf(
            NavTab(NexoraRoutes.HOME, s.navHome, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
            NavTab(NexoraRoutes.NETWORK, s.navNetwork, Icons.Filled.SettingsInputAntenna, Icons.Outlined.SettingsInputAntenna, "nav_network"),
            NavTab(NexoraRoutes.ANALYZER, s.navAnalyzer, Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq, "nav_analyzer"),
            NavTab(NexoraRoutes.SPEED_TEST, s.navSpeedTest, Icons.Filled.Speed, Icons.Outlined.Speed, "nav_speed_test"),
            NavTab(NexoraRoutes.SETTINGS, s.navSettings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
        )
    }

    val navigateTab: (String) -> Unit = { route ->
        if (route != currentRoute) {
            navController.navigate(route) {
                popUpTo(NexoraRoutes.HOME) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NexoraScreenBackground(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail && currentRoute != NexoraRoutes.PHONE_INFO) {
                        NavigationRail(
                            containerColor = NexoraDeepNavy.copy(alpha = 0.96f),
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            Spacer(Modifier.height(12.dp))
                            tabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTab(tab.route) },
                                    icon = {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            fontSize = 9.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = NexoraCyanGlow,
                                        selectedTextColor = NexoraCyanGlow,
                                        indicatorColor = NexoraElectricBlue.copy(alpha = 0.25f),
                                        unselectedIconColor = NexoraTextMuted,
                                        unselectedTextColor = NexoraTextMuted
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    Scaffold(
                        modifier = Modifier.weight(1f),
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets.statusBars,
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        bottomBar = {
                            if (!useRail && currentRoute != NexoraRoutes.PHONE_INFO) {
                                NavigationBar(
                                    containerColor = NexoraDeepNavy.copy(alpha = 0.96f),
                                    tonalElevation = 8.dp,
                                    windowInsets = WindowInsets.navigationBars,
                                    modifier = Modifier.border(
                                        width = 0.5.dp,
                                        color = NexoraCardBorder.copy(alpha = 0.5f)
                                    )
                                ) {
                                    tabs.forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateTab(tab.route) },
                                            icon = {
                                                Icon(
                                                    if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = tab.label,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 9.sp,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = NexoraCyanGlow,
                                                selectedTextColor = NexoraCyanGlow,
                                                indicatorColor = NexoraElectricBlue.copy(alpha = 0.26f),
                                                unselectedIconColor = NexoraTextMuted,
                                                unselectedTextColor = NexoraTextMuted
                                            ),
                                            modifier = Modifier.testTag(tab.testTag)
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = NexoraRoutes.HOME,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            composable(NexoraRoutes.HOME) {
                                HomeScreen(
                                    snapshot = snapshot,
                                    selectedMode = prefs.selectedModeId,
                                    engineState = engineState,
                                    isRefreshing = isRefreshing,
                                    languageCode = prefs.languageCode,
                                    onToggleLanguage = {
                                        vm.setLanguage(if (prefs.languageCode == "ar") "en" else "ar")
                                    },
                                    onRefresh = { vm.refreshNow(showSpinner = true) },
                                    onRequestPermissions = requestAllPermissions,
                                    onOpenMethod1 = { vm.openMethod1RadioInfo() },
                                    onOpenMethod2 = { vm.openMethod2Android11() },
                                    onOpenMobileSettings = { vm.openMobileNetworkSettings() },
                                    onOpenInternetPanel = { vm.openInternetQuickPanel() },
                                    onOpenDialerCode = { vm.openDialerWithCode() },
                                    onCopyCode = { vm.copyRadioCode() },
                                    onSelectQuickMode = { vm.selectNetworkMode(it) },
                                    onRestoreDefault = { vm.restoreDefaultMode() },
                                    onNavigateNetwork = { navigateTab(NexoraRoutes.NETWORK) },
                                    onNavigateAnalyzer = { navigateTab(NexoraRoutes.ANALYZER) },
                                    onNavigateSpeedTest = { navigateTab(NexoraRoutes.SPEED_TEST) },
                                    onNavigatePhoneInfo = { navController.navigate(NexoraRoutes.PHONE_INFO) },
                                    onNavigateSettings = { navigateTab(NexoraRoutes.SETTINGS) }
                                )
                            }

                            composable(NexoraRoutes.NETWORK) {
                                NetworkControlScreen(
                                    snapshot = snapshot,
                                    selectedMode = prefs.selectedModeId,
                                    previousMode = prefs.previousModeId,
                                    diagnostic = diagnostic,
                                    isModeSupported = { vm.isModeSupported(it) },
                                    onSelectMode = { vm.selectNetworkMode(it) },
                                    onRestoreDefault = { vm.restoreDefaultMode() },
                                    onOpenRadioInfo = { vm.openRadioInfo() },
                                    onOpenMobileSettings = { vm.openMobileNetworkSettings() },
                                    onOpenInternetPanel = { vm.openInternetQuickPanel() },
                                    onCopyRadioCode = { vm.copyRadioCode() }
                                )
                            }

                            composable(NexoraRoutes.ANALYZER) {
                                SignalAnalyzerScreen(
                                    snapshot = snapshot,
                                    samples = samples,
                                    engineState = engineState,
                                    events = engineEvents,
                                    onRequestLocation = requestLocationOnly,
                                    onClearLogs = { vm.clearEventLogs() }
                                )
                            }

                            composable(NexoraRoutes.SPEED_TEST) {
                                SpeedTestScreen(
                                    snapshot = snapshot,
                                    liveState = speedTest,
                                    history = speedHistory,
                                    onStartTest = { vm.startSpeedTest() },
                                    onStopTest = { vm.stopSpeedTest() },
                                    onDeleteItem = { vm.deleteSpeedTest(it) },
                                    onClearHistory = { vm.clearSpeedHistory() }
                                )
                            }

                            composable(NexoraRoutes.SETTINGS) {
                                SettingsScreen(
                                    snapshot = snapshot,
                                    prefs = prefs,
                                    onLanguageChange = { vm.setLanguage(it) },
                                    onSimSlotChange = { vm.setSelectedSimSlot(it) },
                                    onSmartEngineToggle = { vm.setSmartEngineEnabled(it) },
                                    onCallProtectionToggle = { vm.setCallProtectionEnabled(it) },
                                    onRefreshIntervalChange = { vm.setRefreshInterval(it) },
                                    onRequestPermissions = requestAllPermissions,
                                    onOpenAppSettings = { vm.openAppSettings() },
                                    onOpenPhoneInfo = { navController.navigate(NexoraRoutes.PHONE_INFO) },
                                    onTriggerRecovery = { vm.triggerRecoveryCheck() },
                                    onRestoreDefaultMode = { vm.restoreDefaultMode() }
                                )
                            }

                            composable(NexoraRoutes.PHONE_INFO) {
                                PhoneInfoScreen(
                                    snapshot = snapshot,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Animated Branded Splash Overlay
        AnimatedVisibility(
            visible = showSplash,
            exit = fadeOut(animationSpec = tween(420))
        ) {
            NexoraSplashOverlay()
        }
    }
}

@Composable
private fun NexoraSplashOverlay() {
    val scale = remember { Animatable(0.84f) }
    val previewLogo = if (LocalInspectionMode.current) painterResource(R.drawable.ic_nexora_emblem) else null

    LaunchedEffect(Unit) {
        scale.animateTo(
            targetValue = 1f,
            animationSpec = tween(650, easing = FastOutSlowInEasing)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(NexoraMidnightBg, NexoraDeepNavy, Color(0xFF040812))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp)
        ) {
            AsyncImage(
                model = R.drawable.ic_nexora_emblem,
                contentDescription = "NEXORA 5G Emblem",
                placeholder = previewLogo,
                error = previewLogo,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(116.dp)
                    .scale(scale.value)
                    .clip(RoundedCornerShape(28.dp))
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(listOf(NexoraCyanGlow, NexoraElectricBlue)),
                        shape = RoundedCornerShape(28.dp)
                    )
            )
            Spacer(Modifier.height(22.dp))
            Text(
                text = "NEXORA 5G",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 3.sp
                ),
                color = Color.White
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "ULTIMATE NETWORK MASTER",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                color = NexoraCyanGlow
            )
            Spacer(Modifier.height(28.dp))
            LinearProgressIndicator(
                color = NexoraCyanGlow,
                trackColor = Color(0xFF132240),
                modifier = Modifier
                    .fillMaxWidth(0.45f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
            )
        }
    }
}
