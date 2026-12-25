package com.closetly.app.feature.discover

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.closetly.app.core.util.CoarsePaletteResult
import com.closetly.app.core.util.ImageStorageHelper
import com.closetly.app.data.local.dao.WardrobeItemDao
import com.closetly.app.data.local.dao.WishlistItemDao
import com.closetly.app.data.local.entity.WardrobeItemEntity
import com.closetly.app.data.local.entity.WishlistItemEntity
import com.closetly.app.data.repository.UserPreferencesRepository
import com.closetly.app.data.repository.UserProfilePreferences
import com.closetly.app.domain.recommendation.OutfitRecommendationEngine
import com.closetly.app.domain.recommendation.WardrobeGapInsight
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WishlistWithMatches(
    val item: WishlistItemEntity,
    val similarOwned: List<WardrobeItemEntity>
)

data class DiscoverUiState(
    val preferences: UserProfilePreferences = UserProfilePreferences(),
    val wardrobeItems: List<WardrobeItemEntity> = emptyList(),
    val gaps: List<WardrobeGapInsight> = emptyList(),
    val wishlist: List<WishlistWithMatches> = emptyList(),
    val paletteResult: CoarsePaletteResult? = null,
    val analyzingImage: Boolean = false
)

@HiltViewModel
class DiscoverViewModel @Inject constructor(
    private val wardrobeDao: WardrobeItemDao,
    private val wishlistDao: WishlistItemDao,
    private val prefs: UserPreferencesRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val paletteResult = MutableStateFlow<CoarsePaletteResult?>(null)
    private val analyzingImage = MutableStateFlow(false)

    val uiState: StateFlow<DiscoverUiState> = combine(
        prefs.preferencesFlow,
        wardrobeDao.getAllItems(),
        wishlistDao.getAllWishlistItems(),
        paletteResult,
        analyzingImage
    ) { userPrefs, wardrobe, wishlist, palette, analyzing ->
        val gaps = OutfitRecommendationEngine.analyzeWardrobeGaps(wardrobe, userPrefs)
        val enrichedWishlist = wishlist.map { w ->
            WishlistWithMatches(
                item = w,
                similarOwned = OutfitRecommendationEngine.findSimilarWardrobeItems(w, wardrobe)
            )
        }
        DiscoverUiState(
            preferences = userPrefs,
            wardrobeItems = wardrobe,
            gaps = gaps,
            wishlist = enrichedWishlist,
            paletteResult = palette,
            analyzingImage = analyzing
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DiscoverUiState())

    fun grantPhotoConsent(granted: Boolean) {
        viewModelScope.launch { prefs.setPhotoConsent(granted) }
    }

    fun analyzePhotoForColours(uri: Uri) {
        viewModelScope.launch {
            analyzingImage.value = true
            val result = ImageStorageHelper.extractCoarsePaletteFromUri(context, uri)
            paletteResult.value = result
            analyzingImage.value = false
        }
    }

    fun clearPaletteResult() {
        paletteResult.value = null
    }

    fun applySuggestedPalette(colours: List<String>) {
        viewModelScope.launch {
            val current = prefs.getSnapshot()
            prefs.setColourPreferences(
                favourites = current.favouriteColours + colours.toSet(),
                avoided = current.avoidedColours,
                contrast = current.colourContrast,
                brightness = current.colourBrightness
            )
            paletteResult.value = null
        }
    }

    fun saveColourPreferences(
        favourites: Set<String>,
        avoided: Set<String>,
        contrast: String,
        brightness: String
    ) {
        viewModelScope.launch {
            prefs.setColourPreferences(favourites, avoided, contrast, brightness)
        }
    }

    fun dismissGap(gapId: String) {
        viewModelScope.launch { prefs.dismissGap(gapId) }
    }

    fun addWishlistItem(
        title: String,
        category: String,
        colour: String,
        targetPrice: Double?,
        sourceName: String,
        notes: String
    ) {
        viewModelScope.launch {
            wishlistDao.insertWishlistItem(
                WishlistItemEntity(
                    title = title.trim(),
                    category = category,
                    colour = colour.trim(),
                    targetPrice = targetPrice,
                    sourceName = sourceName.trim(),
                    notes = notes.trim()
                )
            )
        }
    }

    fun deleteWishlistItem(item: WishlistItemEntity) {
        viewModelScope.launch { wishlistDao.deleteWishlistItem(item) }
    }
}
