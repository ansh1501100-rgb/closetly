package com.closetly.app.data.local.dao

import androidx.room.*
import com.closetly.app.data.local.entity.OutfitEntity
import com.closetly.app.data.local.entity.OutfitWearLogEntity
import com.closetly.app.data.local.entity.PlannedOutfitEntity
import com.closetly.app.data.local.entity.RecommendationFeedbackEntity
import com.closetly.app.data.local.entity.WishlistItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OutfitDao {
    @Query("SELECT * FROM outfits ORDER BY updatedAt DESC")
    fun getAllOutfits(): Flow<List<OutfitEntity>>

    @Query("SELECT * FROM outfits")
    suspend fun getAllOutfitsOnce(): List<OutfitEntity>

    @Query("SELECT * FROM outfits WHERE id = :id LIMIT 1")
    fun getOutfitById(id: Long): Flow<OutfitEntity?>

    @Query("SELECT * FROM outfits WHERE isFavourite = 1 ORDER BY updatedAt DESC")
    fun getFavouriteOutfits(): Flow<List<OutfitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOutfit(outfit: OutfitEntity): Long

    @Update
    suspend fun updateOutfit(outfit: OutfitEntity)

    @Delete
    suspend fun deleteOutfit(outfit: OutfitEntity)

    @Query("DELETE FROM outfits")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM outfits")
    fun getOutfitCount(): Flow<Int>
}

@Dao
interface OutfitWearLogDao {
    @Query("SELECT * FROM outfit_wear_logs WHERE outfitId = :outfitId ORDER BY wornAt DESC")
    fun getWearLogForOutfit(outfitId: Long): Flow<List<OutfitWearLogEntity>>

    @Query("SELECT * FROM outfit_wear_logs ORDER BY wornAt DESC LIMIT :limit")
    fun getRecentWearLogs(limit: Int = 20): Flow<List<OutfitWearLogEntity>>

    @Query("SELECT * FROM outfit_wear_logs ORDER BY wornAt DESC")
    suspend fun getAllWearLogsOnce(): List<OutfitWearLogEntity>

    @Insert
    suspend fun logWear(log: OutfitWearLogEntity): Long

    @Delete
    suspend fun deleteLog(log: OutfitWearLogEntity)

    @Query("DELETE FROM outfit_wear_logs")
    suspend fun deleteAll()
}

@Dao
interface PlannedOutfitDao {
    @Query("SELECT * FROM planned_outfits ORDER BY plannedDateIso ASC")
    fun getAllPlannedOutfits(): Flow<List<PlannedOutfitEntity>>

    @Query("SELECT * FROM planned_outfits WHERE plannedDateIso = :dateIso LIMIT 1")
    fun getPlannedOutfitForDate(dateIso: String): Flow<PlannedOutfitEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlannedOutfit(plan: PlannedOutfitEntity): Long

    @Delete
    suspend fun deletePlannedOutfit(plan: PlannedOutfitEntity)

    @Query("DELETE FROM planned_outfits")
    suspend fun deleteAll()
}

@Dao
interface WishlistItemDao {
    @Query("SELECT * FROM wishlist_items ORDER BY createdAt DESC")
    fun getAllWishlistItems(): Flow<List<WishlistItemEntity>>

    @Query("SELECT * FROM wishlist_items ORDER BY createdAt DESC")
    suspend fun getAllWishlistItemsOnce(): List<WishlistItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWishlistItem(item: WishlistItemEntity): Long

    @Update
    suspend fun updateWishlistItem(item: WishlistItemEntity)

    @Delete
    suspend fun deleteWishlistItem(item: WishlistItemEntity)

    @Query("DELETE FROM wishlist_items")
    suspend fun deleteAll()
}

@Dao
interface RecommendationFeedbackDao {
    @Query("SELECT * FROM recommendation_feedback ORDER BY createdAt DESC")
    fun getAllFeedback(): Flow<List<RecommendationFeedbackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeedback(feedback: RecommendationFeedbackEntity): Long

    @Query("DELETE FROM recommendation_feedback")
    suspend fun deleteAll()
}
