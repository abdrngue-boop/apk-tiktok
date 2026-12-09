package com.example

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.overlay.OverlayOcrService
import com.example.ui.MainViewModel
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.RewardsStoreScreen
import com.example.ui.screens.ScannerLabScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.FollowPerkTheme
import com.example.ui.theme.HyperCoral
import com.example.ui.theme.HyperCoralSoft
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SnowWhite
import kotlinx.coroutines.launch

enum class FollowPerkTab(
    val route: String,
    val labelRes: Int,
    val filledIcon: ImageVector,
    val outlinedIcon: ImageVector
) {
    MISSIONS("missions", R.string.nav_missions, Icons.Filled.RocketLaunch, Icons.Outlined.RocketLaunch),
    SCANNER("scanner", R.string.nav_scanner, Icons.Filled.DocumentScanner, Icons.Outlined.DocumentScanner),
    PRIZES("prizes", R.string.nav_prizes, Icons.Filled.CardGiftcard, Icons.Outlined.CardGiftcard),
    VAULT("vault", R.string.nav_vault, Icons.Filled.Inventory2, Icons.Outlined.Inventory2)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        val repository = (application as FollowPerkApplication).repository
        setContent {
            FollowPerkTheme {
                FollowPerkApp(repository = repository)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FollowPerkApp(repository: com.example.data.FollowPerkRepository) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: MainViewModel = viewModel(
        factory = MainViewModel.factory(repository)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val latestRedemption by viewModel.latestRedemption.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(FollowPerkTab.MISSIONS) }
    var hasOverlayPermission by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var pendingPhotoMissionId by remember { mutableStateOf<Long?>(null) }

    // Refresh SYSTEM_ALERT_WINDOW status whenever user returns from Android system settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasOverlayPermission = Settings.canDrawOverlays(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Foreground service continues gracefully regardless */ }

    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        hasOverlayPermission = Settings.canDrawOverlays(context)
        if (hasOverlayPermission) {
            scope.launch { snackbarHostState.showSnackbar("Overlay permission granted! Tap Launch to start.") }
        }
    }

    val mediaProjectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            OverlayOcrService.startWithProjection(
                context = context,
                resultCode = result.resultCode,
                projectionData = result.data!!
            )
            scope.launch {
                snackbarHostState.showSnackbar("Floating widget + ML Kit OCR live! Open TikTok to scan.")
            }
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Screen capture cancelled. You can still launch the floating widget.")
            }
        }
    }

    // Zero-permission Android Photo Picker for verifying TikTok profile screenshots with ML Kit OCR
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val missionId = pendingPhotoMissionId
        pendingPhotoMissionId = null
        if (uri != null) {
            viewModel.analyzePickedScreenshot(context, uri, missionId)
        }
    }

    fun ensureNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    fun requestOverlayPermission() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        )
        overlayPermissionLauncher.launch(intent)
    }

    fun launchOverlayAndOcr() {
        if (!Settings.canDrawOverlays(context)) {
            requestOverlayPermission()
            return
        }
        ensureNotificationPermissionIfNeeded()
        val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        mediaProjectionLauncher.launch(manager.createScreenCaptureIntent())
    }

    fun launchOverlayOnly() {
        if (!Settings.canDrawOverlays(context)) {
            requestOverlayPermission()
            return
        }
        ensureNotificationPermissionIfNeeded()
        OverlayOcrService.startOverlayOnly(context)
        scope.launch {
            snackbarHostState.showSnackbar("Floating overlay launched! Drag it anywhere on screen.")
        }
    }

    fun openTikTokProfile(handle: String) {
        val clean = handle.removePrefix("@")
        val webUri = Uri.parse("https://www.tiktok.com/@$clean")
        val intent = Intent(Intent.ACTION_VIEW, webUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            scope.launch {
                snackbarHostState.showSnackbar("No browser or TikTok app found to open @$clean")
            }
        }
    }

    // Back press on secondary tabs navigates cleanly back to Missions
    BackHandler(enabled = currentTab != FollowPerkTab.MISSIONS) {
        currentTab = FollowPerkTab.MISSIONS
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianCanvas,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = SnowWhite
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = ObsidianCanvas,
                        titleContentColor = SnowWhite
                    )
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        tonalElevation = 0.dp
                    ) {
                        FollowPerkTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                modifier = Modifier.testTag("nav_${tab.route}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.filledIcon else tab.outlinedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(text = stringResource(tab.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = HyperCoral,
                                    selectedTextColor = SnowWhite,
                                    indicatorColor = HyperCoralSoft,
                                    unselectedIconColor = SlateMuted,
                                    unselectedTextColor = SlateMuted
                                )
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
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.weight(0.2f))
                        FollowPerkTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                modifier = Modifier.testTag("nav_rail_${tab.route}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.filledIcon else tab.outlinedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(text = stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = HyperCoral,
                                    selectedTextColor = SnowWhite,
                                    indicatorColor = HyperCoralSoft,
                                    unselectedIconColor = SlateMuted,
                                    unselectedTextColor = SlateMuted
                                )
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)

                    when (currentTab) {
                        FollowPerkTab.MISSIONS -> DashboardScreen(
                            uiState = uiState,
                            hasOverlayPermission = hasOverlayPermission,
                            onRequestOverlayPermission = ::requestOverlayPermission,
                            onLaunchOverlayAndOcr = ::launchOverlayAndOcr,
                            onLaunchOverlayOnly = ::launchOverlayOnly,
                            onStopOverlay = { OverlayOcrService.stop(context) },
                            onOpenTikTokProfile = ::openTikTokProfile,
                            onSelectMission = { viewModel.selectActiveMission(it) },
                            onVerifyMissionPhoto = { missionId ->
                                pendingPhotoMissionId = missionId
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onAddCustomMission = { handle, name, pts ->
                                viewModel.addCustomMission(handle, name, pts)
                            },
                            onDeleteCustomMission = { viewModel.deleteCustomMission(it) },
                            modifier = contentModifier
                        )

                        FollowPerkTab.SCANNER -> ScannerLabScreen(
                            uiState = uiState,
                            onTriggerLiveScan = { OverlayOcrService.triggerSingleScan(context) },
                            onRequestLiveOcr = ::launchOverlayAndOcr,
                            onPickScreenshotForOcr = {
                                pendingPhotoMissionId = uiState.activeMission?.id
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onSetScanInterval = { viewModel.setScanInterval(it) },
                            onToggleAutoScan = { viewModel.setAutoScanEnabled(it) },
                            onToggleHaptics = { viewModel.setHapticsEnabled(it) },
                            onClearLogs = { viewModel.clearScanLogs() },
                            modifier = contentModifier
                        )

                        FollowPerkTab.PRIZES -> RewardsStoreScreen(
                            uiState = uiState,
                            latestRedemption = latestRedemption,
                            onRedeemPrize = { viewModel.redeemPrize(it) },
                            onDismissRedemptionDialog = { viewModel.dismissRedemptionDialog() },
                            onCodeCopied = { code ->
                                scope.launch { snackbarHostState.showSnackbar("Copied voucher $code") }
                            },
                            modifier = contentModifier
                        )

                        FollowPerkTab.VAULT -> VaultScreen(
                            uiState = uiState,
                            onCodeCopied = { code ->
                                scope.launch { snackbarHostState.showSnackbar("Copied voucher $code") }
                            },
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }
}
