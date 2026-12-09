package com.example.overlay

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.FollowPerkApplication
import com.example.MainActivity
import com.example.R
import com.example.data.FollowMissionEntity
import com.example.data.FollowPerkRepository
import com.example.ocr.FollowButtonState
import com.example.ocr.MlKitOcrEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class OverlayOcrService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var repository: FollowPerkRepository
    private lateinit var windowManager: WindowManager
    private lateinit var ocrEngine: MlKitOcrEngine
    private lateinit var captureController: ScreenCaptureController

    private var overlayView: OverlayWidgetView? = null
    private var autoScanJob: Job? = null
    private var scanIntervalMs: Long = 2500L
    private var hapticsEnabled: Boolean = true
    private var latestMissions: List<FollowMissionEntity> = emptyList()
    private var activeMissionId: Long = -1L

    override fun onCreate() {
        super.onCreate()
        repository = (application as FollowPerkApplication).repository
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        ocrEngine = MlKitOcrEngine()
        captureController = ScreenCaptureController(this) {
            serviceScope.launch {
                OverlayStateBus.update {
                    it.copy(
                        isScreenCaptureReady = false,
                        isScanningNow = false,
                        statusHeadline = "Screen OCR paused — tap Enable OCR to resume"
                    )
                }
                updateNotification(isProjectionActive = false)
            }
        }
        createNotificationChannel()
        observeDataAndRender()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_SCAN_ONCE -> {
                serviceScope.launch { performOcrScan(manualTrigger = true) }
                return START_STICKY
            }

            ACTION_START_PROJECTION -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                @Suppress("DEPRECATION")
                val data = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_PROJECTION_DATA, Intent::class.java)
                } else {
                    intent.getParcelableExtra(EXTRA_PROJECTION_DATA)
                }
                startForegroundSafe(withMediaProjection = true)
                ensureOverlayAttached()
                if (resultCode == Activity.RESULT_OK && data != null) {
                    val started = captureController.start(resultCode, data)
                    OverlayStateBus.update {
                        it.copy(
                            isOverlayRunning = overlayView != null,
                            isScreenCaptureReady = started,
                            statusHeadline = if (started) {
                                "ML Kit OCR active — open TikTok profile"
                            } else {
                                "Unable to start screen capture"
                            }
                        )
                    }
                    if (started) {
                        restartAutoScanLoop()
                    }
                }
                return START_STICKY
            }

            else -> {
                startForegroundSafe(withMediaProjection = captureController.isReady)
                ensureOverlayAttached()
                OverlayStateBus.update {
                    it.copy(
                        isOverlayRunning = overlayView != null,
                        statusHeadline = if (captureController.isReady) {
                            "ML Kit OCR active — open TikTok profile"
                        } else {
                            "Floating widget live — tap Enable OCR to auto-scan"
                        }
                    )
                }
                return START_STICKY
            }
        }
    }

    private fun startForegroundSafe(withMediaProjection: Boolean) {
        val notification = buildNotification(isProjectionActive = withMediaProjection)
        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (withMediaProjection) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            } else {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && withMediaProjection) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
        } else {
            0
        }
        try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)
        } catch (e: Exception) {
            Log.e(TAG, "startForeground failed for type=$serviceType", e)
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, 0)
        }
    }

    private fun updateNotification(isProjectionActive: Boolean) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(isProjectionActive))
    }

    private fun ensureOverlayAttached() {
        if (overlayView != null) return
        if (!Settings.canDrawOverlays(this)) {
            Log.w(TAG, "SYSTEM_ALERT_WINDOW not granted; cannot attach floating widget")
            return
        }

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (16 * resources.displayMetrics.density).toInt()
            y = (160 * resources.displayMetrics.density).toInt()
        }

        val widget = OverlayWidgetView(
            context = this,
            windowManager = windowManager,
            layoutParams = params,
            onScanNow = { serviceScope.launch { performOcrScan(manualTrigger = true) } },
            onToggleAutoScan = {
                serviceScope.launch {
                    val next = !OverlayStateBus.state.value.isAutoScanActive
                    repository.setAutoScanEnabled(next)
                }
            },
            onRequestOcrConsent = {
                startActivity(ScreenCaptureConsentActivity.createIntent(this))
            },
            onNextMission = { cycleToNextMission() },
            onOpenApp = {
                val launch = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                startActivity(launch)
            },
            onCloseOverlay = { stopSelf() }
        )

        try {
            windowManager.addView(widget, params)
            overlayView = widget
            widget.renderState(OverlayStateBus.state.value)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to add overlay view", e)
        }
    }

    private fun observeDataAndRender() {
        serviceScope.launch {
            combine(
                repository.missions,
                repository.totalPoints,
                repository.scannerPreferences
            ) { missions, points, prefs ->
                Triple(missions, points, prefs)
            }.collectLatest { (missions, points, prefs) ->
                latestMissions = missions
                scanIntervalMs = prefs.scanIntervalMs
                hapticsEnabled = prefs.hapticsEnabled

                val selected = missions.firstOrNull { it.id == prefs.activeMissionId }
                    ?: missions.firstOrNull { !it.isCompleted }
                    ?: missions.firstOrNull()
                activeMissionId = selected?.id ?: -1L

                OverlayStateBus.update { current ->
                    current.copy(
                        isAutoScanActive = prefs.autoScanEnabled,
                        activeTargetHandle = selected?.handle ?: "tiktok",
                        activeTargetName = selected?.displayName ?: "TikTok",
                        activeTargetReward = selected?.rewardPoints ?: 150,
                        currentPointsBalance = points
                    )
                }
                if (captureController.isReady) {
                    restartAutoScanLoop()
                }
            }
        }

        serviceScope.launch {
            OverlayStateBus.state.collectLatest { state ->
                overlayView?.renderState(state)
            }
        }
    }

    private fun restartAutoScanLoop() {
        autoScanJob?.cancel()
        if (!captureController.isReady || !OverlayStateBus.state.value.isAutoScanActive) return
        autoScanJob = serviceScope.launch {
            delay(800L)
            while (isActive && captureController.isReady && OverlayStateBus.state.value.isAutoScanActive) {
                performOcrScan(manualTrigger = false)
                delay(scanIntervalMs)
            }
        }
    }

    private suspend fun performOcrScan(manualTrigger: Boolean) {
        if (!captureController.isReady) {
            if (manualTrigger) {
                startActivity(ScreenCaptureConsentActivity.createIntent(this))
            }
            return
        }
        if (OverlayStateBus.state.value.isScanningNow) return

        OverlayStateBus.update { it.copy(isScanningNow = true) }

        try {
            val bitmap = captureController.captureFrame()
            if (bitmap == null) {
                OverlayStateBus.update {
                    it.copy(
                        isScanningNow = false,
                        statusHeadline = if (manualTrigger) "Waiting for next screen frame..." else it.statusHeadline
                    )
                }
                return
            }

            val excludeRect = overlayView?.let { view ->
                val loc = IntArray(2)
                view.getLocationOnScreen(loc)
                captureController.mapScreenRectToCapture(
                    left = loc[0],
                    top = loc[1],
                    right = loc[0] + view.width,
                    bottom = loc[1] + view.height
                )
            }

            val targetMission = latestMissions.firstOrNull { it.id == activeMissionId }
                ?: latestMissions.firstOrNull { !it.isCompleted }
            val trackedHandles = latestMissions.map { it.handle }

            val analysis = try {
                withContext(Dispatchers.Default) {
                    ocrEngine.analyzeBitmap(
                        bitmap = bitmap,
                        trackedHandles = trackedHandles,
                        preferredTargetHandle = targetMission?.handle,
                        overlayExcludeRect = excludeRect
                    )
                }
            } finally {
                if (!bitmap.isRecycled) bitmap.recycle()
            }

            var awardedPoints = 0
            var awardBanner: String? = null

            if (analysis.state == FollowButtonState.FOLLOWING_VERIFIED) {
                // Match either the handle detected on screen or the active target if on TikTok profile layout
                val matchedMission = analysis.matchedTrackedHandle?.let { matched ->
                    latestMissions.firstOrNull {
                        it.handle.equals(matched, ignoreCase = true) && !it.isCompleted
                    }
                } ?: targetMission?.takeIf { !it.isCompleted && analysis.isTikTokProfileLayout }

                if (matchedMission != null) {
                    val awarded = repository.awardMissionFollow(
                        missionId = matchedMission.id,
                        detectedHandle = analysis.detectedHandle?.let { "@$it" } ?: "@${matchedMission.handle}"
                    )
                    if (awarded != null) {
                        awardedPoints = awarded.rewardPoints
                        awardBanner = "✓ Following @${awarded.handle}! +${awarded.rewardPoints} pts"
                        triggerSuccessHaptic()
                        // Advance active target to next uncompleted mission
                        val nextPending = latestMissions.firstOrNull { !it.isCompleted && it.id != awarded.id }
                        if (nextPending != null) {
                            repository.setActiveMission(nextPending.id)
                        }
                    } else {
                        awardBanner = "Already claimed @${matchedMission.handle}"
                    }
                }
            }

            if (manualTrigger || analysis.isTikTokProfileLayout || awardedPoints > 0) {
                repository.recordOcrScan(
                    targetHandle = targetMission?.handle ?: "any",
                    detectedHandle = analysis.detectedHandle ?: "none",
                    followState = analysis.state.label,
                    confidenceScore = analysis.confidenceScore,
                    rawSnippet = analysis.rawSnippet,
                    awardedPoints = awardedPoints
                )
            }

            OverlayStateBus.update { current ->
                current.copy(
                    isScanningNow = false,
                    scanCount = current.scanCount + 1,
                    lastAnalysis = analysis,
                    statusHeadline = awardBanner ?: analysis.reason,
                    lastAwardMessage = awardBanner ?: current.lastAwardMessage,
                    lastAwardTimestamp = if (awardBanner != null) System.currentTimeMillis() else current.lastAwardTimestamp
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "ML Kit OCR scan error", e)
            OverlayStateBus.update {
                it.copy(
                    isScanningNow = false,
                    statusHeadline = "OCR scan error: ${e.localizedMessage ?: "retry"}"
                )
            }
        }
    }

    private fun cycleToNextMission() {
        val pending = latestMissions.filter { !it.isCompleted }.ifEmpty { latestMissions }
        if (pending.isEmpty()) return
        val currentIdx = pending.indexOfFirst { it.id == activeMissionId }
        val nextMission = pending[(currentIdx + 1) % pending.size]
        serviceScope.launch {
            repository.setActiveMission(nextMission.id)
        }
    }

    private fun triggerSuccessHaptic() {
        if (!hapticsEnabled) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(
                    VibrationEffect.createOneShot(90L, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(90L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(90L)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.overlay_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.overlay_channel_desc)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(isProjectionActive: Boolean): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, OverlayOcrService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val contentText = if (isProjectionActive) {
            getString(R.string.overlay_notif_text_ocr)
        } else {
            getString(R.string.overlay_notif_text_idle)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.overlay_notif_title))
            .setContentText(contentText)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, getString(R.string.overlay_notif_stop), stopIntent)
            .build()
    }

    override fun onDestroy() {
        autoScanJob?.cancel()
        captureController.stop()
        ocrEngine.close()
        overlayView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
        overlayView = null
        OverlayStateBus.resetOnServiceStop()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "OverlayOcrService"
        private const val CHANNEL_ID = "followperk_overlay_ocr"
        private const val NOTIFICATION_ID = 4201

        const val ACTION_START_OVERLAY = "com.example.action.START_OVERLAY"
        const val ACTION_START_PROJECTION = "com.example.action.START_PROJECTION"
        const val ACTION_SCAN_ONCE = "com.example.action.SCAN_ONCE"
        const val ACTION_STOP = "com.example.action.STOP"

        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_PROJECTION_DATA = "extra_projection_data"

        fun startOverlayOnly(context: Context) {
            val intent = Intent(context, OverlayOcrService::class.java).apply {
                action = ACTION_START_OVERLAY
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun startWithProjection(context: Context, resultCode: Int, projectionData: Intent) {
            val intent = Intent(context, OverlayOcrService::class.java).apply {
                action = ACTION_START_PROJECTION
                putExtra(EXTRA_RESULT_CODE, resultCode)
                putExtra(EXTRA_PROJECTION_DATA, projectionData)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun triggerSingleScan(context: Context) {
            val intent = Intent(context, OverlayOcrService::class.java).apply {
                action = ACTION_SCAN_ONCE
            }
            context.startService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, OverlayOcrService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
