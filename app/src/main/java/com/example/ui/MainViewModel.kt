package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.FollowMissionEntity
import com.example.data.FollowPerkRepository
import com.example.data.OcrScanLogEntity
import com.example.data.PointTransactionEntity
import com.example.data.PrizeEntity
import com.example.data.RedemptionEntity
import com.example.data.ScannerPreferences
import com.example.ocr.FollowButtonState
import com.example.ocr.MlKitOcrEngine
import com.example.overlay.OverlayRuntimeState
import com.example.overlay.OverlayStateBus
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MainUiState(
    val totalPoints: Int = 0,
    val missions: List<FollowMissionEntity> = emptyList(),
    val prizes: List<PrizeEntity> = emptyList(),
    val redemptions: List<RedemptionEntity> = emptyList(),
    val transactions: List<PointTransactionEntity> = emptyList(),
    val scanLogs: List<OcrScanLogEntity> = emptyList(),
    val preferences: ScannerPreferences = ScannerPreferences(),
    val overlayState: OverlayRuntimeState = OverlayRuntimeState(),
    val isPhotoScanning: Boolean = false
) {
    val activeMission: FollowMissionEntity?
        get() = missions.firstOrNull { it.id == preferences.activeMissionId }
            ?: missions.firstOrNull { !it.isCompleted }
            ?: missions.firstOrNull()

    val completedMissionCount: Int
        get() = missions.count { it.isCompleted }
}

class MainViewModel(
    private val repository: FollowPerkRepository
) : ViewModel() {

    private val ocrEngine = MlKitOcrEngine()
    private val _isPhotoScanning = MutableStateFlow(false)
    private val _latestRedemption = MutableStateFlow<RedemptionEntity?>(null)
    val latestRedemption: StateFlow<RedemptionEntity?> = _latestRedemption.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    val uiState: StateFlow<MainUiState> = combine(
        combine(
            repository.totalPoints,
            repository.missions,
            repository.prizes,
            repository.redemptions,
            repository.transactions
        ) { points, missions, prizes, redemptions, transactions ->
            DataBundle(points, missions, prizes, redemptions, transactions)
        },
        combine(
            repository.scanLogs,
            repository.scannerPreferences,
            OverlayStateBus.state,
            _isPhotoScanning
        ) { logs, prefs, overlay, photoScanning ->
            ScannerBundle(logs, prefs, overlay, photoScanning)
        }
    ) { data, scanner ->
        MainUiState(
            totalPoints = data.points,
            missions = data.missions,
            prizes = data.prizes,
            redemptions = data.redemptions,
            transactions = data.transactions,
            scanLogs = scanner.logs,
            preferences = scanner.prefs,
            overlayState = scanner.overlay.copy(currentPointsBalance = data.points),
            isPhotoScanning = scanner.photoScanning
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = MainUiState()
    )

    fun selectActiveMission(mission: FollowMissionEntity) {
        viewModelScope.launch {
            repository.setActiveMission(mission.id)
            _snackbarMessages.tryEmit("Scanner target set to @${mission.handle}")
        }
    }

    fun addCustomMission(handle: String, displayName: String, rewardPoints: Int) {
        viewModelScope.launch {
            repository.addCustomMission(handle, displayName, rewardPoints)
                .onSuccess { created ->
                    _snackbarMessages.tryEmit("Added @${created.handle} (+${created.rewardPoints} pts)")
                }
                .onFailure { error ->
                    _snackbarMessages.tryEmit(error.message ?: "Could not add profile")
                }
        }
    }

    fun deleteCustomMission(missionId: Long) {
        viewModelScope.launch {
            repository.deleteCustomMission(missionId)
            _snackbarMessages.tryEmit("Removed custom mission")
        }
    }

    fun setScanInterval(intervalMs: Long) {
        viewModelScope.launch {
            repository.setScanIntervalMs(intervalMs)
        }
    }

    fun setAutoScanEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoScanEnabled(enabled)
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setHapticsEnabled(enabled)
        }
    }

    fun clearScanLogs() {
        viewModelScope.launch {
            repository.clearScanLogs()
            _snackbarMessages.tryEmit("OCR scan log cleared")
        }
    }

    fun analyzePickedScreenshot(
        context: Context,
        uri: Uri,
        specificMissionId: Long? = null
    ) {
        if (_isPhotoScanning.value) return
        viewModelScope.launch {
            _isPhotoScanning.value = true
            try {
                val missions = repository.getAllMissionsOnce()
                val preferredMission = specificMissionId?.let { id ->
                    missions.firstOrNull { it.id == id }
                } ?: uiState.value.activeMission

                val analysis = ocrEngine.analyzeUri(
                    context = context,
                    uri = uri,
                    trackedHandles = missions.map { it.handle },
                    preferredTargetHandle = preferredMission?.handle
                )

                var awardedPoints = 0
                var awardMessage: String? = null

                if (analysis.state == FollowButtonState.FOLLOWING_VERIFIED) {
                    val target = analysis.matchedTrackedHandle?.let { matched ->
                        missions.firstOrNull { it.handle.equals(matched, ignoreCase = true) && !it.isCompleted }
                    } ?: preferredMission?.takeIf { !it.isCompleted }

                    if (target != null) {
                        val completed = repository.awardMissionFollow(
                            missionId = target.id,
                            detectedHandle = analysis.detectedHandle?.let { "@$it" } ?: "@${target.handle}"
                        )
                        if (completed != null) {
                            awardedPoints = completed.rewardPoints
                            awardMessage = "ML Kit verified Following @${completed.handle}! +${completed.rewardPoints} pts"
                        } else {
                            awardMessage = "@${target.handle} was already claimed."
                        }
                    } else {
                        awardMessage = "Following detected, and all matched missions are already claimed!"
                    }
                }

                repository.recordOcrScan(
                    targetHandle = preferredMission?.handle ?: "screenshot",
                    detectedHandle = analysis.detectedHandle ?: "none",
                    followState = analysis.state.label,
                    confidenceScore = analysis.confidenceScore,
                    rawSnippet = analysis.rawSnippet,
                    awardedPoints = awardedPoints
                )

                OverlayStateBus.recordManualAnalysis(analysis, awardMessage)
                _snackbarMessages.tryEmit(awardMessage ?: analysis.reason)
            } catch (e: Exception) {
                Log.e(TAG, "Screenshot ML Kit OCR failed", e)
                _snackbarMessages.tryEmit("OCR scan failed: ${e.localizedMessage ?: "try another screenshot"}")
            } finally {
                _isPhotoScanning.value = false
            }
        }
    }

    fun redeemPrize(prize: PrizeEntity) {
        viewModelScope.launch {
            repository.redeemPrize(prize)
                .onSuccess { redemption ->
                    _latestRedemption.value = redemption
                }
                .onFailure { error ->
                    _snackbarMessages.tryEmit(error.message ?: "Not enough points yet")
                }
        }
    }

    fun dismissRedemptionDialog() {
        _latestRedemption.value = null
    }

    override fun onCleared() {
        ocrEngine.close()
        super.onCleared()
    }

    private data class DataBundle(
        val points: Int,
        val missions: List<FollowMissionEntity>,
        val prizes: List<PrizeEntity>,
        val redemptions: List<RedemptionEntity>,
        val transactions: List<PointTransactionEntity>
    )

    private data class ScannerBundle(
        val logs: List<OcrScanLogEntity>,
        val prefs: ScannerPreferences,
        val overlay: OverlayRuntimeState,
        val photoScanning: Boolean
    )

    companion object {
        private const val TAG = "MainViewModel"

        fun factory(repository: FollowPerkRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MainViewModel(repository) as T
                }
            }
        }
    }
}
