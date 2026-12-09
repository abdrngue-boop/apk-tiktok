package com.example.data

import kotlinx.coroutines.flow.Flow
import java.security.SecureRandom

class FollowPerkRepository(
    private val dao: FollowPerkDao,
    private val prefs: PreferencesStore
) {
    val missions: Flow<List<FollowMissionEntity>> = dao.observeMissions()
    val prizes: Flow<List<PrizeEntity>> = dao.observePrizes()
    val redemptions: Flow<List<RedemptionEntity>> = dao.observeRedemptions()
    val transactions: Flow<List<PointTransactionEntity>> = dao.observeTransactions()
    val totalPoints: Flow<Int> = dao.observeTotalPoints()
    val scanLogs: Flow<List<OcrScanLogEntity>> = dao.observeScanLogs()
    val scannerPreferences: Flow<ScannerPreferences> = prefs.preferences

    suspend fun ensureSeeded() {
        FollowPerkDatabase.seedDefaultsIfNeeded(dao)
    }

    suspend fun getAllMissionsOnce(): List<FollowMissionEntity> = dao.getAllMissionsOnce()

    suspend fun getTotalPointsOnce(): Int = dao.getTotalPointsOnce()

    suspend fun addCustomMission(
        rawHandle: String,
        displayName: String,
        rewardPoints: Int
    ): Result<FollowMissionEntity> {
        val cleanedHandle = rawHandle.trim().removePrefix("@").replace(" ", "")
        if (cleanedHandle.length < 2) {
            return Result.failure(IllegalArgumentException("Enter a valid TikTok @username"))
        }
        val existing = dao.getMissionByHandle(cleanedHandle)
        if (existing != null) {
            return Result.failure(IllegalStateException("@$cleanedHandle is already in your missions"))
        }
        val cleanName = displayName.trim().ifBlank { "@$cleanedHandle" }
        val clampedReward = rewardPoints.coerceIn(50, 500)
        val entity = FollowMissionEntity(
            handle = cleanedHandle,
            displayName = cleanName,
            category = "Custom",
            rewardPoints = clampedReward,
            addedByUser = true
        )
        val id = dao.insertMission(entity)
        prefs.setActiveMissionId(id)
        return Result.success(entity.copy(id = id))
    }

    suspend fun deleteCustomMission(missionId: Long) {
        dao.deleteCustomMission(missionId)
    }

    suspend fun setActiveMission(missionId: Long) {
        prefs.setActiveMissionId(missionId)
    }

    suspend fun setScanIntervalMs(intervalMs: Long) {
        prefs.setScanIntervalMs(intervalMs)
    }

    suspend fun setAutoScanEnabled(enabled: Boolean) {
        prefs.setAutoScanEnabled(enabled)
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        prefs.setHapticsEnabled(enabled)
    }

    suspend fun recordOcrScan(
        targetHandle: String,
        detectedHandle: String,
        followState: String,
        confidenceScore: Int,
        rawSnippet: String,
        awardedPoints: Int
    ) {
        dao.insertScanLog(
            OcrScanLogEntity(
                targetHandle = targetHandle,
                detectedHandle = detectedHandle,
                followState = followState,
                confidenceScore = confidenceScore,
                rawSnippet = rawSnippet.take(260),
                awardedPoints = awardedPoints
            )
        )
    }

    suspend fun clearScanLogs() {
        dao.clearScanLogs()
    }

    suspend fun awardMissionFollow(
        missionId: Long,
        detectedHandle: String
    ): FollowMissionEntity? {
        return dao.completeMissionAndAward(missionId, detectedHandle)
    }

    suspend fun redeemPrize(prize: PrizeEntity): Result<RedemptionEntity> {
        val code = generateVoucherCode()
        val redemption = dao.redeemPrizeAtomically(prize, code)
            ?: return Result.failure(IllegalStateException("Not enough points to redeem ${prize.title}"))
        return Result.success(redemption)
    }

    private fun generateVoucherCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        fun block(len: Int): String = buildString(len) {
            repeat(len) { append(alphabet[random.nextInt(alphabet.length)]) }
        }
        return "FP-${block(4)}-${block(4)}"
    }
}
