package com.example.overlay

import com.example.ocr.FollowButtonState
import com.example.ocr.OcrAnalysisResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class OverlayRuntimeState(
    val isOverlayRunning: Boolean = false,
    val isScreenCaptureReady: Boolean = false,
    val isAutoScanActive: Boolean = true,
    val isScanningNow: Boolean = false,
    val activeTargetHandle: String = "tiktok",
    val activeTargetName: String = "TikTok Official",
    val activeTargetReward: Int = 150,
    val currentPointsBalance: Int = 0,
    val scanCount: Int = 0,
    val lastAnalysis: OcrAnalysisResult? = null,
    val statusHeadline: String = "Ready to scan TikTok profiles",
    val lastAwardMessage: String? = null,
    val lastAwardTimestamp: Long = 0L
)

object OverlayStateBus {
    private val _state = MutableStateFlow(OverlayRuntimeState())
    val state: StateFlow<OverlayRuntimeState> = _state.asStateFlow()

    fun update(transform: (OverlayRuntimeState) -> OverlayRuntimeState) {
        _state.update(transform)
    }

    fun recordManualAnalysis(result: OcrAnalysisResult, awardMessage: String? = null) {
        _state.update { current ->
            current.copy(
                scanCount = current.scanCount + 1,
                lastAnalysis = result,
                statusHeadline = awardMessage ?: result.reason,
                lastAwardMessage = awardMessage ?: current.lastAwardMessage,
                lastAwardTimestamp = if (awardMessage != null) System.currentTimeMillis() else current.lastAwardTimestamp
            )
        }
    }

    fun resetOnServiceStop() {
        _state.update { current ->
            current.copy(
                isOverlayRunning = false,
                isScreenCaptureReady = false,
                isScanningNow = false,
                statusHeadline = "Overlay stopped"
            )
        }
    }

    fun isVerified(result: OcrAnalysisResult?): Boolean {
        return result?.state == FollowButtonState.FOLLOWING_VERIFIED
    }
}
