package com.closetly.app.feature.profile

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.closetly.app.core.util.ClosetlyExportPayload
import com.closetly.app.core.util.DataExportHelper
import com.closetly.app.core.util.ImageStorageHelper
import com.closetly.app.data.local.dao.OutfitDao
import com.closetly.app.data.local.dao.OutfitWearLogDao
import com.closetly.app.data.local.dao.PlannedOutfitDao
import com.closetly.app.data.local.dao.RecommendationFeedbackDao
import com.closetly.app.data.local.dao.WardrobeItemDao
import com.closetly.app.data.local.dao.WishlistItemDao
import com.closetly.app.data.repository.UserPreferencesRepository
import com.closetly.app.data.repository.UserProfilePreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val prefs: UserPreferencesRepository,
    private val wardrobeDao: WardrobeItemDao,
    private val outfitDao: OutfitDao,
    private val wearLogDao: OutfitWearLogDao,
    private val plannedOutfitDao: PlannedOutfitDao,
    private val wishlistDao: WishlistItemDao,
    private val feedbackDao: RecommendationFeedbackDao,
    @ApplicationContext private val context: Context
) : ViewModel() {

    val userPrefs: StateFlow<UserProfilePreferences> = prefs.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfilePreferences())

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage

    fun clearMessage() { _statusMessage.value = null }

    fun updateNameAndCity(name: String, city: String) {
        viewModelScope.launch {
            prefs.setDisplayName(name.trim())
            prefs.setLocationCity(city.trim())
            prefs.setLocationConsent(city.isNotBlank())
            _statusMessage.value = "Profile updated"
        }
    }

    fun updateStyleGoals(goals: Set<String>) {
        viewModelScope.launch {
            prefs.setStyleGoals(goals)
            _statusMessage.value = "Style preferences updated"
        }
    }

    fun updateFitPreference(fit: String) {
        viewModelScope.launch {
            prefs.setFitPreference(fit)
            _statusMessage.value = "Fit preference updated"
        }
    }

    fun updateColourPreferences(favs: Set<String>, avoided: Set<String>) {
        viewModelScope.launch {
            val cur = prefs.getSnapshot()
            prefs.setColourPreferences(favs, avoided, cur.colourContrast, cur.colourBrightness)
            _statusMessage.value = "Colour palette updated"
        }
    }

    fun setTheme(theme: String) {
        viewModelScope.launch { prefs.setTheme(theme) }
    }

    fun setPhotoConsent(granted: Boolean) {
        viewModelScope.launch { prefs.setPhotoConsent(granted) }
    }

    fun setLocationConsent(granted: Boolean) {
        viewModelScope.launch {
            prefs.setLocationConsent(granted)
            if (!granted) prefs.setLocationCity("")
        }
    }

    fun setAnalyticsConsent(granted: Boolean) {
        viewModelScope.launch { prefs.setAnalyticsConsent(granted) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setNotificationsEnabled(enabled) }
    }

    fun setReducedMotion(enabled: Boolean) {
        viewModelScope.launch { prefs.setReducedMotion(enabled) }
    }

    fun exportAllData() {
        viewModelScope.launch {
            val payload = ClosetlyExportPayload(
                exportedAtMillis = System.currentTimeMillis(),
                preferences = prefs.getSnapshot(),
                wardrobeItems = wardrobeDao.getAllItemsOnce(),
                outfits = outfitDao.getAllOutfitsOnce(),
                wearLogs = wearLogDao.getAllWearLogsOnce(),
                wishlistItems = wishlistDao.getAllWishlistItemsOnce()
            )
            val result = DataExportHelper.exportAndShare(context, payload)
            _statusMessage.value = result.fold(
                onSuccess = { "Export ready: ${it.name}" },
                onFailure = { "Export failed: ${it.message}" }
            )
        }
    }

    fun deleteSavedImagesOnly() {
        viewModelScope.launch {
            ImageStorageHelper.deleteAllSavedImages(context)
            val items = wardrobeDao.getAllItemsOnce()
            items.forEach { item ->
                if (item.imageUri.isNotBlank()) {
                    wardrobeDao.updateItem(item.copy(imageUri = ""))
                }
            }
            _statusMessage.value = "All stored garment photos deleted"
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            wardrobeDao.deleteAll()
            outfitDao.deleteAll()
            wearLogDao.deleteAll()
            plannedOutfitDao.deleteAll()
            wishlistDao.deleteAll()
            feedbackDao.deleteAll()
            ImageStorageHelper.deleteAllSavedImages(context)
            prefs.clearAll()
            _statusMessage.value = "All local data cleared"
        }
    }
}
