package com.closetly.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "outfits")
data class OutfitEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val itemIds: List<String> = emptyList(),
    val occasion: String = "",
    val styleTags: List<String> = emptyList(),
    val seasonTags: List<String> = emptyList(),
    val weatherRange: String = "",
    val notes: String = "",
    val isFavourite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "outfit_wear_logs")
data class OutfitWearLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val outfitId: Long,
    val outfitName: String = "",
    val wornAt: Long = System.currentTimeMillis(),
    val feedback: String = ""
)

@Entity(tableName = "planned_outfits")
data class PlannedOutfitEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val outfitId: Long,
    val outfitName: String,
    val plannedDateIso: String, // YYYY-MM-DD
    val occasion: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "wishlist_items")
data class WishlistItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val category: String = "",
    val colour: String = "",
    val targetPrice: Double? = null,
    val currency: String = "INR",
    val priority: String = "Medium",
    val sourceUrl: String = "",
    val sourceName: String = "",
    val status: String = "Saved",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recommendation_feedback")
data class RecommendationFeedbackEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val signature: String,
    val action: String, // "LIKE", "DISLIKE", "SWAP"
    val styleTag: String = "",
    val occasion: String = "",
    val optionalReason: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
