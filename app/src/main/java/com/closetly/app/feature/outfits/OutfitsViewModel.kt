package com.closetly.app.feature.outfits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.closetly.app.data.local.dao.OutfitDao
import com.closetly.app.data.local.dao.OutfitWearLogDao
import com.closetly.app.data.local.dao.PlannedOutfitDao
import com.closetly.app.data.local.dao.RecommendationFeedbackDao
import com.closetly.app.data.local.dao.WardrobeItemDao
import com.closetly.app.data.local.entity.OutfitEntity
import com.closetly.app.data.local.entity.OutfitWearLogEntity
import com.closetly.app.data.local.entity.PlannedOutfitEntity
import com.closetly.app.data.local.entity.RecommendationFeedbackEntity
import com.closetly.app.data.local.entity.WardrobeItemEntity
import com.closetly.app.data.repository.UserPreferencesRepository
import com.closetly.app.data.repository.UserProfilePreferences
import com.closetly.app.domain.recommendation.OutfitRecommendationEngine
import com.closetly.app.domain.recommendation.OutfitSuggestion
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class OutfitsUiState(
    val outfits: List<OutfitEntity> = emptyList(),
    val wardrobeById: Map<String, WardrobeItemEntity> = emptyMap(),
    val suggestions: List<OutfitSuggestion> = emptyList(),
    val wearLogs: List<OutfitWearLogEntity> = emptyList(),
    val plannedOutfits: List<PlannedOutfitEntity> = emptyList(),
    val selectedOccasion: String = "Casual",
    val selectedWeather: String = "Mild",
    val requestedStyle: String? = null,
    val statusMessage: String? = null
)

@HiltViewModel
class OutfitsViewModel @Inject constructor(
    private val outfitDao: OutfitDao,
    private val wardrobeDao: WardrobeItemDao,
    private val wearLogDao: OutfitWearLogDao,
    private val plannedOutfitDao: PlannedOutfitDao,
    private val feedbackDao: RecommendationFeedbackDao,
    private val prefs: UserPreferencesRepository
) : ViewModel() {

    private val selectedOccasion = MutableStateFlow("Casual")
    private val selectedWeather = MutableStateFlow("Mild")
    private val requestedStyle = MutableStateFlow<String?>(null)
    private val allowRepeat = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow<String?>(null)

    private val baseDataFlow = combine(
        outfitDao.getAllOutfits(),
        wardrobeDao.getAllItems(),
        wearLogDao.getRecentWearLogs(30),
        plannedOutfitDao.getAllPlannedOutfits(),
        feedbackDao.getAllFeedback()
    ) { outfits, items, logs, planned, feedback ->
        BaseData(outfits, items, logs, planned, feedback)
    }

    private val filterFlow = combine(
        selectedOccasion,
        selectedWeather,
        requestedStyle,
        allowRepeat,
        prefs.preferencesFlow
    ) { occ, weather, style, repeat, userPrefs ->
        FilterState(occ, weather, style, repeat, userPrefs)
    }

    val uiState: StateFlow<OutfitsUiState> = combine(
        baseDataFlow,
        filterFlow,
        statusMessage
    ) { base, filter, msg ->
        val suggestions = OutfitRecommendationEngine.generateSuggestions(
            items = base.items,
            preferences = filter.userPrefs,
            occasion = filter.occasion,
            weatherBand = filter.weather,
            requestedStyle = filter.style,
            recentLogs = base.logs,
            feedbackList = base.feedback,
            allowRepeat = filter.allowRepeat
        )
        OutfitsUiState(
            outfits = base.outfits,
            wardrobeById = base.items.associateBy { it.id.toString() },
            suggestions = suggestions,
            wearLogs = base.logs,
            plannedOutfits = base.planned,
            selectedOccasion = filter.occasion,
            selectedWeather = filter.weather,
            requestedStyle = filter.style,
            statusMessage = msg
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OutfitsUiState())

    private data class BaseData(
        val outfits: List<OutfitEntity>,
        val items: List<WardrobeItemEntity>,
        val logs: List<OutfitWearLogEntity>,
        val planned: List<PlannedOutfitEntity>,
        val feedback: List<RecommendationFeedbackEntity>
    )

    private data class FilterState(
        val occasion: String,
        val weather: String,
        val style: String?,
        val allowRepeat: Boolean,
        val userPrefs: UserProfilePreferences
    )

    fun setOccasion(occasion: String) { selectedOccasion.value = occasion }
    fun setWeather(weather: String) { selectedWeather.value = weather }
    fun tryDifferentStyle() {
        val options = listOf("Minimal", "Casual", "Smart Casual", "Streetwear", "Formal", null)
        val curIdx = options.indexOf(requestedStyle.value)
        requestedStyle.value = options[(curIdx + 1) % options.size]
    }
    fun toggleAllowRepeat() { allowRepeat.value = !allowRepeat.value }
    fun clearMessage() { statusMessage.value = null }

    fun deleteOutfit(outfit: OutfitEntity) {
        viewModelScope.launch { outfitDao.deleteOutfit(outfit) }
    }

    fun toggleFavourite(outfit: OutfitEntity) {
        viewModelScope.launch {
            outfitDao.updateOutfit(outfit.copy(isFavourite = !outfit.isFavourite, updatedAt = System.currentTimeMillis()))
        }
    }

    fun logWear(outfit: OutfitEntity) {
        viewModelScope.launch {
            wearLogDao.logWear(
                OutfitWearLogEntity(
                    outfitId = outfit.id,
                    outfitName = outfit.name,
                    feedback = "Worn"
                )
            )
            statusMessage.value = "Logged \"${outfit.name}\" to wear history"
        }
    }

    fun planForDate(outfit: OutfitEntity, dateIso: String = LocalDate.now().toString()) {
        viewModelScope.launch {
            plannedOutfitDao.upsertPlannedOutfit(
                PlannedOutfitEntity(
                    outfitId = outfit.id,
                    outfitName = outfit.name,
                    plannedDateIso = dateIso,
                    occasion = outfit.occasion
                )
            )
            statusMessage.value = "Planned \"${outfit.name}\" for $dateIso"
        }
    }

    fun deletePlanned(plan: PlannedOutfitEntity) {
        viewModelScope.launch { plannedOutfitDao.deletePlannedOutfit(plan) }
    }

    fun saveSuggestion(suggestion: OutfitSuggestion) {
        viewModelScope.launch {
            outfitDao.insertOutfit(
                OutfitEntity(
                    name = suggestion.title,
                    itemIds = suggestion.items.map { it.id.toString() },
                    occasion = selectedOccasion.value,
                    styleTags = suggestion.items.flatMap { it.styleTags }.distinct().take(3),
                    notes = suggestion.reason
                )
            )
            statusMessage.value = "Saved \"${suggestion.title}\" to Outfits"
        }
    }

    fun recordFeedback(suggestion: OutfitSuggestion, action: String) {
        viewModelScope.launch {
            feedbackDao.insertFeedback(
                RecommendationFeedbackEntity(
                    signature = suggestion.signature,
                    action = action,
                    styleTag = suggestion.items.firstOrNull()?.styleTags?.firstOrNull() ?: "",
                    occasion = selectedOccasion.value
                )
            )
            statusMessage.value = when (action) {
                "LIKE" -> "Noted — we'll surface more looks like this"
                "DISLIKE" -> "Hidden — we'll adjust future suggestions"
                else -> "Feedback recorded"
            }
        }
    }

    fun resetLearning() {
        viewModelScope.launch {
            feedbackDao.deleteAll()
            requestedStyle.value = null
            statusMessage.value = "Recommendation feedback reset"
        }
    }
}

@HiltViewModel
class OutfitBuilderViewModel @Inject constructor(
    private val outfitDao: OutfitDao,
    private val wardrobeDao: WardrobeItemDao,
    private val prefs: UserPreferencesRepository
) : ViewModel() {
    val wardrobeItems: StateFlow<List<WardrobeItemEntity>> = wardrobeDao.getAllItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userPrefs: StateFlow<UserProfilePreferences> = prefs.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfilePreferences())

    fun saveOutfit(
        name: String,
        selectedItems: List<WardrobeItemEntity>,
        occasion: String,
        season: String,
        notes: String,
        tags: List<String>
    ) {
        viewModelScope.launch {
            outfitDao.insertOutfit(
                OutfitEntity(
                    name = name.ifBlank { "My Outfit" },
                    itemIds = selectedItems.map { it.id.toString() },
                    occasion = occasion.trim(),
                    styleTags = tags,
                    seasonTags = if (season.isNotBlank()) listOf(season) else emptyList(),
                    notes = notes.trim()
                )
            )
        }
    }
}
