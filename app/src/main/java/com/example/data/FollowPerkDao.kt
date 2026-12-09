package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface FollowPerkDao {
    @Query("SELECT * FROM follow_missions ORDER BY isCompleted ASC, id ASC")
    fun observeMissions(): Flow<List<FollowMissionEntity>>

    @Query("SELECT * FROM follow_missions")
    suspend fun getAllMissionsOnce(): List<FollowMissionEntity>

    @Query("SELECT * FROM follow_missions WHERE id = :id LIMIT 1")
    suspend fun getMissionById(id: Long): FollowMissionEntity?

    @Query("SELECT * FROM follow_missions WHERE LOWER(handle) = LOWER(:handle) LIMIT 1")
    suspend fun getMissionByHandle(handle: String): FollowMissionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMissions(missions: List<FollowMissionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMission(mission: FollowMissionEntity): Long

    @Query("UPDATE follow_missions SET isCompleted = 1, completedAt = :completedAt WHERE id = :missionId AND isCompleted = 0")
    suspend fun markMissionCompleted(missionId: Long, completedAt: Long): Int

    @Query("DELETE FROM follow_missions WHERE id = :missionId AND addedByUser = 1")
    suspend fun deleteCustomMission(missionId: Long)

    @Query("SELECT * FROM prizes ORDER BY pointsCost ASC")
    fun observePrizes(): Flow<List<PrizeEntity>>

    @Query("SELECT COUNT(*) FROM prizes")
    suspend fun getPrizeCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrizes(prizes: List<PrizeEntity>)

    @Query("SELECT * FROM redemptions ORDER BY redeemedAt DESC")
    fun observeRedemptions(): Flow<List<RedemptionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRedemption(redemption: RedemptionEntity): Long

    @Query("SELECT * FROM point_transactions ORDER BY timestamp DESC")
    fun observeTransactions(): Flow<List<PointTransactionEntity>>

    @Query("SELECT COALESCE(SUM(pointsDelta), 0) FROM point_transactions")
    fun observeTotalPoints(): Flow<Int>

    @Query("SELECT COALESCE(SUM(pointsDelta), 0) FROM point_transactions")
    suspend fun getTotalPointsOnce(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: PointTransactionEntity): Long

    @Query("SELECT * FROM ocr_scan_logs ORDER BY scannedAt DESC LIMIT 50")
    fun observeScanLogs(): Flow<List<OcrScanLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScanLog(log: OcrScanLogEntity): Long

    @Query("DELETE FROM ocr_scan_logs")
    suspend fun clearScanLogs()

    @Transaction
    suspend fun completeMissionAndAward(missionId: Long, detectedHandle: String): FollowMissionEntity? {
        val mission = getMissionById(missionId) ?: return null
        if (mission.isCompleted) return null
        val now = System.currentTimeMillis()
        val updated = markMissionCompleted(missionId, now)
        if (updated <= 0) return null
        insertTransaction(
            PointTransactionEntity(
                title = "Followed @${mission.handle}",
                subtitle = "Verified via ML Kit OCR ($detectedHandle)",
                pointsDelta = mission.rewardPoints,
                type = "EARN",
                timestamp = now
            )
        )
        return mission.copy(isCompleted = true, completedAt = now)
    }

    @Transaction
    suspend fun redeemPrizeAtomically(prize: PrizeEntity, voucherCode: String): RedemptionEntity? {
        val currentBalance = getTotalPointsOnce()
        if (currentBalance < prize.pointsCost) return null
        val now = System.currentTimeMillis()
        insertTransaction(
            PointTransactionEntity(
                title = "Redeemed ${prize.title}",
                subtitle = "Voucher $voucherCode",
                pointsDelta = -prize.pointsCost,
                type = "REDEEM",
                timestamp = now
            )
        )
        val redemption = RedemptionEntity(
            prizeId = prize.id,
            prizeTitle = prize.title,
            pointsSpent = prize.pointsCost,
            voucherCode = voucherCode,
            imageKey = prize.imageKey,
            redeemedAt = now
        )
        val rowId = insertRedemption(redemption)
        return redemption.copy(id = rowId)
    }
}
