package com.closetly.app.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.closetly.app.core.network.WeatherRepository
import com.closetly.app.core.network.WeatherSummary
import com.closetly.app.data.local.dao.OutfitDao
import com.closetly.app.data.local.dao.OutfitWearLogDao
import com.closetly.app.data.local.dao.PlannedOutfitDao
import com.closetly.app.data.local.dao.RecommendationFeedbackDao
import com.closetly.app.data.local.dao.WardrobeItemDao
import com.closetly.app.data.local.entity.OutfitEntity
import com.closetly.app.data.local.entity.OutfitWearLogEntity
import com.closetly.app.data.local.entity.PlannedOutfitEntity
import com.closetly.app.data.local.entity.WardrobeItemEntity
import com.closetly.app.data.repository.UserPreferencesRepository
import com.closetly.app.domain.recommendation.OutfitRecommendationEngine
import com.closetly.app.domain.recommendation.OutfitSuggestion
import com.closetly.app.domain.recommendation.WardrobeGapInsight
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class TodayUiState(
    val displayName: String = "",
    val city: String = "",
    val weather: WeatherSummary? = null,
    val weatherLoading: Boolean = false,
    val weatherError: String? = null,
    val wardrobeCount: Int = 0,
    val outfitCount: Int = 0,
    val recentItems: List<WardrobeItemEntity> = emptyList(),
    val todayPlannedOutfit: PlannedOutfitEntity? = null,
    val plannedOutfitEntity: OutfitEntity? = null,
    val plannedOutfitItems: List<WardrobeItemEntity> = emptyList(),
    val topSuggestion: OutfitSuggestion? = null,
    val recentlyWorn: OutfitWearLogEntity? = null,
    val topInsight: WardrobeGapInsight? = null,
    val wearLoggedMessage: String? = null
)

@HiltViewModel
class TodayViewModel @Inject constructor(
    private val wardrobeDao: WardrobeItemDao,
    private val outfitDao: OutfitDao,
    private val wearLogDao: OutfitWearLogDao,
    private val plannedOutfitDao: PlannedOutfitDao,
    private val feedbackDao: RecommendationFeedbackDao,
    private val prefs: UserPreferencesRepository,
    private val weatherRepository: WeatherRepository
) : ViewModel() {

    private val todayIso = LocalDate.now().toString()
    private val weatherState = MutableStateFlow<Triple<WeatherSummary?, Boolean, String?>>(Triple(null, false, null))
    private val suggestionIndex = MutableStateFlow(0)
    private val snackbarMessage = MutableStateFlow<String?>(null)

    private data class CoreInputs(
        val items: List<WardrobeItemEntity>,
        val outfits: List<OutfitEntity>,
        val logs: List<OutfitWearLogEntity>,
        val planned: PlannedOutfitEntity?,
        val userPrefs: com.closetly.app.data.repository.UserProfilePreferences
    )

    private val coreFlow = combine(
        wardrobeDao.getAllItems(),
        outfitDao.getAllOutfits(),
        wearLogDao.getRecentWearLogs(10),
        plannedOutfitDao.getPlannedOutfitForDate(todayIso),
        prefs.preferencesFlow
    ) { items, outfits, logs, planned, userPrefs ->
        CoreInputs(items, outfits, logs, planned, userPrefs)
    }

    val uiState: StateFlow<TodayUiState> = combine(
        coreFlow,
        weatherState,
        suggestionIndex,
        feedbackDao.getAllFeedback(),
        snackbarMessage
    ) { core, (weather, loading, error), idx, feedbackList, snack ->
        val itemsById = core.items.associateBy { it.id.toString() }
        val plannedOutfit = core.planned?.let { p -> core.outfits.find { it.id == p.outfitId } }
        val plannedItems = plannedOutfit?.itemIds?.mapNotNull { itemsById[it] } ?: emptyList()

        val suggestions = OutfitRecommendationEngine.generateSuggestions(
            items = core.items,
            preferences = core.userPrefs,
            occasion = "Casual",
            weatherBand = weather?.weatherBand ?: "Mild",
            recentLogs = core.logs,
            feedbackList = feedbackList
        )
        val pickedSuggestion = if (suggestions.isNotEmpty()) {
            suggestions[idx % suggestions.size]
        } else null

        val insights = OutfitRecommendationEngine.analyzeWardrobeGaps(core.items, core.userPrefs)

        TodayUiState(
            displayName = core.userPrefs.displayName,
            city = core.userPrefs.locationCity,
            weather = weather,
            weatherLoading = loading,
            weatherError = error,
            wardrobeCount = core.items.size,
            outfitCount = core.outfits.size,
            recentItems = core.items.take(6),
            todayPlannedOutfit = core.planned,
            plannedOutfitEntity = plannedOutfit,
            plannedOutfitItems = plannedItems,
            topSuggestion = pickedSuggestion,
            recentlyWorn = core.logs.firstOrNull(),
            topInsight = insights.firstOrNull(),
            wearLoggedMessage = snack
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TodayUiState())

    init {
        viewModelScope.launch {
            prefs.locationCity.distinctUntilChanged().collect { city ->
                if (city.isNotBlank()) {
                    refreshWeather(city)
                } else {
                    weatherState.value = Triple(null, false, null)
                }
            }
        }
    }

    fun refreshWeather(cityOverride: String? = null) {
        val city = cityOverride ?: uiState.value.city
        if (city.isBlank()) return
        viewModelScope.launch {
            weatherState.value = Triple(weatherState.value.first, true, null)
            val result = weatherRepository.getWeatherForCity(city)
            result.onSuccess { summary ->
                weatherState.value = Triple(summary, false, null)
            }.onFailure { err ->
                weatherState.value = Triple(
                    weatherState.value.first,
                    false,
                    err.message ?: "Offline — weather unavailable"
                )
            }
        }
    }

    fun cycleSuggestion() {
        suggestionIndex.value += 1
    }

    fun logWearForSuggestion(suggestion: OutfitSuggestion) {
        viewModelScope.launch {
            val outfitId = outfitDao.insertOutfit(
                OutfitEntity(
                    name = suggestion.title,
                    itemIds = suggestion.items.map { it.id.toString() },
                    occasion = "Daily",
                    notes = suggestion.reason
                )
            )
            wearLogDao.logWear(
                OutfitWearLogEntity(
                    outfitId = outfitId,
                    outfitName = suggestion.title,
                    feedback = "Worn today"
                )
            )
            snackbarMessage.value = "Saved & logged \"${suggestion.title}\" for today"
        }
    }

    fun logWearForPlanned(outfit: OutfitEntity) {
        viewModelScope.launch {
            wearLogDao.logWear(
                OutfitWearLogEntity(
                    outfitId = outfit.id,
                    outfitName = outfit.name,
                    feedback = "Worn today"
                )
            )
            snackbarMessage.value = "Logged \"${outfit.name}\" as worn today"
        }
    }

    fun dismissInsight(gapId: String) {
        viewModelScope.launch {
            prefs.dismissGap(gapId)
        }
    }

    fun clearMessage() {
        snackbarMessage.value = null
    }
}
