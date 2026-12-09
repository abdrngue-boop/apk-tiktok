package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "follow_missions")
data class FollowMissionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val handle: String,
    val displayName: String,
    val category: String,
    val rewardPoints: Int,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val addedByUser: Boolean = false
)

@Entity(tableName = "prizes")
data class PrizeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subtitle: String,
    val category: String,
    val pointsCost: Int,
    val imageKey: String,
    val stockLabel: String
)

@Entity(tableName = "redemptions")
data class RedemptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val prizeId: Long,
    val prizeTitle: String,
    val pointsSpent: Int,
    val voucherCode: String,
    val imageKey: String,
    val redeemedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "point_transactions")
data class PointTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subtitle: String,
    val pointsDelta: Int,
    val type: String, // "EARN" or "REDEEM"
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "ocr_scan_logs")
data class OcrScanLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val targetHandle: String,
    val detectedHandle: String,
    val followState: String,
    val confidenceScore: Int,
    val rawSnippet: String,
    val awardedPoints: Int,
    val scannedAt: Long = System.currentTimeMillis()
)
