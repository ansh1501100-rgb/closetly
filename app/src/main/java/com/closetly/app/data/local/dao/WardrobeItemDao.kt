package com.closetly.app.data.local.dao

import androidx.room.*
import com.closetly.app.data.local.entity.WardrobeItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WardrobeItemDao {
    @Query("SELECT * FROM wardrobe_items WHERE isArchived = 0 ORDER BY createdAt DESC")
    fun getAllItems(): Flow<List<WardrobeItemEntity>>

    @Query("SELECT * FROM wardrobe_items WHERE isArchived = 1 ORDER BY updatedAt DESC")
    fun getArchivedItems(): Flow<List<WardrobeItemEntity>>

    @Query("SELECT * FROM wardrobe_items ORDER BY createdAt DESC")
    suspend fun getAllItemsOnce(): List<WardrobeItemEntity>

    @Query("SELECT * FROM wardrobe_items WHERE id = :id LIMIT 1")
    fun getItemById(id: Long): Flow<WardrobeItemEntity?>

    @Query("SELECT * FROM wardrobe_items WHERE isArchived = 0 AND (name LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' OR brand LIKE '%' || :query || '%' OR notes LIKE '%' || :query || '%') ORDER BY createdAt DESC")
    fun searchItems(query: String): Flow<List<WardrobeItemEntity>>

    @Query("SELECT * FROM wardrobe_items WHERE isArchived = 0 AND category = :category ORDER BY createdAt DESC")
    fun getItemsByCategory(category: String): Flow<List<WardrobeItemEntity>>

    @Query("SELECT * FROM wardrobe_items WHERE isArchived = 0 AND isFavourite = 1 ORDER BY createdAt DESC")
    fun getFavouriteItems(): Flow<List<WardrobeItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: WardrobeItemEntity): Long

    @Update
    suspend fun updateItem(item: WardrobeItemEntity)

    @Query("UPDATE wardrobe_items SET isArchived = 1, updatedAt = :timestamp WHERE id = :id")
    suspend fun archiveItem(id: Long, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE wardrobe_items SET isArchived = 0, updatedAt = :timestamp WHERE id = :id")
    suspend fun unarchiveItem(id: Long, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE wardrobe_items SET laundryStatus = :status, updatedAt = :timestamp WHERE id = :id")
    suspend fun updateLaundryStatus(id: Long, status: String, timestamp: Long = System.currentTimeMillis())

    @Delete
    suspend fun deleteItem(item: WardrobeItemEntity)

    @Query("DELETE FROM wardrobe_items WHERE id = :id")
    suspend fun deleteItemById(id: Long)

    @Query("DELETE FROM wardrobe_items")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM wardrobe_items WHERE isArchived = 0")
    fun getItemCount(): Flow<Int>
}
