package com.closetly.app.feature.wardrobe

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.closetly.app.core.util.ImageStorageHelper
import com.closetly.app.data.local.dao.OutfitDao
import com.closetly.app.data.local.dao.OutfitWearLogDao
import com.closetly.app.data.local.dao.WardrobeItemDao
import com.closetly.app.data.local.entity.OutfitEntity
import com.closetly.app.data.local.entity.WardrobeItemEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AddItemViewModel @Inject constructor(
    private val wardrobeDao: WardrobeItemDao,
    @ApplicationContext private val context: Context
) : ViewModel() {

    val existingItems: StateFlow<List<WardrobeItemEntity>> = wardrobeDao.getAllItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun getItemById(id: Long): Flow<WardrobeItemEntity?> = wardrobeDao.getItemById(id)

    fun saveItem(
        item: WardrobeItemEntity,
        pendingNewImageUri: Uri?,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            val finalUri = if (pendingNewImageUri != null) {
                ImageStorageHelper.saveImageToInternalStorage(context, pendingNewImageUri)
                    ?: pendingNewImageUri.toString()
            } else {
                item.imageUri
            }
            val finalItem = item.copy(
                imageUri = finalUri,
                updatedAt = System.currentTimeMillis()
            )
            if (item.id > 0L) {
                wardrobeDao.updateItem(finalItem)
            } else {
                wardrobeDao.insertItem(finalItem)
            }
            onSaved()
        }
    }

    fun checkPossibleDuplicate(name: String, category: String, editingId: Long): WardrobeItemEntity? {
        val trimmed = name.trim()
        if (trimmed.length < 3 || category.isBlank()) return null
        return existingItems.value.firstOrNull {
            it.id != editingId &&
                it.category.equals(category, ignoreCase = true) &&
                it.name.equals(trimmed, ignoreCase = true)
        }
    }
}

data class ItemDetailUiState(
    val item: WardrobeItemEntity? = null,
    val outfitsContainingItem: List<OutfitEntity> = emptyList(),
    val wearCount: Int = 0
)

@HiltViewModel
class ItemDetailViewModel @Inject constructor(
    private val wardrobeDao: WardrobeItemDao,
    private val outfitDao: OutfitDao,
    private val wearLogDao: OutfitWearLogDao
) : ViewModel() {

    fun observeDetail(id: Long): Flow<ItemDetailUiState> = combine(
        wardrobeDao.getItemById(id),
        outfitDao.getAllOutfits(),
        wearLogDao.getRecentWearLogs(100)
    ) { item, outfits, logs ->
        val matchingOutfits = outfits.filter { it.itemIds.contains(id.toString()) }
        val matchingOutfitIds = matchingOutfits.map { it.id }.toSet()
        val wears = logs.count { it.outfitId in matchingOutfitIds }
        ItemDetailUiState(
            item = item,
            outfitsContainingItem = matchingOutfits,
            wearCount = wears
        )
    }

    fun deleteItem(item: WardrobeItemEntity) {
        viewModelScope.launch { wardrobeDao.deleteItem(item) }
    }

    fun archiveItem(id: Long) {
        viewModelScope.launch { wardrobeDao.archiveItem(id) }
    }

    fun unarchiveItem(id: Long) {
        viewModelScope.launch { wardrobeDao.unarchiveItem(id) }
    }

    fun toggleLaundryStatus(item: WardrobeItemEntity) {
        viewModelScope.launch {
            val next = if (item.laundryStatus.equals("Clean", ignoreCase = true)) "In Laundry" else "Clean"
            wardrobeDao.updateLaundryStatus(item.id, next)
        }
    }

    fun updateItem(item: WardrobeItemEntity) {
        viewModelScope.launch { wardrobeDao.updateItem(item.copy(updatedAt = System.currentTimeMillis())) }
    }
}
