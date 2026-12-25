package com.closetly.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.closetly.app.data.local.dao.OutfitDao
import com.closetly.app.data.local.dao.OutfitWearLogDao
import com.closetly.app.data.local.dao.PlannedOutfitDao
import com.closetly.app.data.local.dao.RecommendationFeedbackDao
import com.closetly.app.data.local.dao.WardrobeItemDao
import com.closetly.app.data.local.dao.WishlistItemDao
import com.closetly.app.data.local.entity.OutfitEntity
import com.closetly.app.data.local.entity.OutfitWearLogEntity
import com.closetly.app.data.local.entity.PlannedOutfitEntity
import com.closetly.app.data.local.entity.RecommendationFeedbackEntity
import com.closetly.app.data.local.entity.WardrobeItemEntity
import com.closetly.app.data.local.entity.WishlistItemEntity

@Database(
    entities = [
        WardrobeItemEntity::class,
        OutfitEntity::class,
        OutfitWearLogEntity::class,
        PlannedOutfitEntity::class,
        WishlistItemEntity::class,
        RecommendationFeedbackEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class ClosetlyDatabase : RoomDatabase() {
    abstract fun wardrobeItemDao(): WardrobeItemDao
    abstract fun outfitDao(): OutfitDao
    abstract fun outfitWearLogDao(): OutfitWearLogDao
    abstract fun plannedOutfitDao(): PlannedOutfitDao
    abstract fun wishlistItemDao(): WishlistItemDao
    abstract fun recommendationFeedbackDao(): RecommendationFeedbackDao
}
