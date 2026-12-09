package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Database(
    entities = [
        FollowMissionEntity::class,
        PrizeEntity::class,
        RedemptionEntity::class,
        PointTransactionEntity::class,
        OcrScanLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FollowPerkDatabase : RoomDatabase() {
    abstract fun dao(): FollowPerkDao

    companion object {
        @Volatile
        private var INSTANCE: FollowPerkDatabase? = null

        fun getInstance(context: Context): FollowPerkDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FollowPerkDatabase::class.java,
                    "followperk.db"
                ).build().also { INSTANCE = it }
            }
        }

        suspend fun seedDefaultsIfNeeded(dao: FollowPerkDao) = withContext(Dispatchers.IO) {
            if (dao.getAllMissionsOnce().isEmpty()) {
                dao.insertMissions(
                    listOf(
                        FollowMissionEntity(
                            handle = "tiktok",
                            displayName = "TikTok Official",
                            category = "Featured",
                            rewardPoints = 150
                        ),
                        FollowMissionEntity(
                            handle = "khaby.lame",
                            displayName = "Khaby Lame",
                            category = "Comedy",
                            rewardPoints = 120
                        ),
                        FollowMissionEntity(
                            handle = "zachking",
                            displayName = "Zach King",
                            category = "Visual FX",
                            rewardPoints = 140
                        ),
                        FollowMissionEntity(
                            handle = "mrbeast",
                            displayName = "MrBeast",
                            category = "Challenges",
                            rewardPoints = 160
                        ),
                        FollowMissionEntity(
                            handle = "nasa",
                            displayName = "NASA Space",
                            category = "Science",
                            rewardPoints = 180
                        ),
                        FollowMissionEntity(
                            handle = "gordonramsayofficial",
                            displayName = "Gordon Ramsay",
                            category = "Culinary",
                            rewardPoints = 150
                        )
                    )
                )
            }

            if (dao.getPrizeCount() == 0) {
                dao.insertPrizes(
                    listOf(
                        PrizeEntity(
                            title = "Creator Pro Badge",
                            subtitle = "Instant digital flair & priority OCR queue",
                            category = "Perks",
                            pointsCost = 250,
                            imageKey = "merch",
                            stockLabel = "Instant Unlock"
                        ),
                        PrizeEntity(
                            title = "$5 Digital Gift Card",
                            subtitle = "Redeemable across popular app & gaming stores",
                            category = "Gift Cards",
                            pointsCost = 450,
                            imageKey = "giftcard",
                            stockLabel = "In Stock"
                        ),
                        PrizeEntity(
                            title = "$10 Gaming Credit",
                            subtitle = "Universal top-up code delivered instantly to Vault",
                            category = "Gift Cards",
                            pointsCost = 850,
                            imageKey = "giftcard",
                            stockLabel = "Popular"
                        ),
                        PrizeEntity(
                            title = "VIP Creator Merch Pack",
                            subtitle = "Limited obsidian hoodie & collectible pin voucher",
                            category = "Merch",
                            pointsCost = 1400,
                            imageKey = "merch",
                            stockLabel = "Limited Drop"
                        ),
                        PrizeEntity(
                            title = "Studio Wireless Headphones",
                            subtitle = "Matte-black ANC studio headset redemption voucher",
                            category = "Gear",
                            pointsCost = 2200,
                            imageKey = "tech",
                            stockLabel = "Flagship Prize"
                        )
                    )
                )
            }
        }
    }
}
