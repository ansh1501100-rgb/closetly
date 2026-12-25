package com.closetly.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "wardrobe_items")
data class WardrobeItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val category: String,
    val subcategory: String = "",
    val colours: List<String> = emptyList(),
    val pattern: String = "",
    val material: String = "",
    val seasonTags: List<String> = emptyList(),
    val formality: String = "",
    val styleTags: List<String> = emptyList(),
    val warmth: String = "",
    val imageUri: String = "",
    val condition: String = "Good",
    val laundryStatus: String = "Clean",
    val notes: String = "",
    val isFavourite: Boolean = false,
    val isArchived: Boolean = false,
    val brand: String = "",
    val purchaseDate: String = "",
    val price: Double? = null,
    val collectionTags: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
