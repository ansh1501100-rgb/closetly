package com.closetly.app.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class UserProfilePreferences(
    val isOnboarded: Boolean = false,
    val theme: String = "system",
    val displayName: String = "",
    val styleGoals: Set<String> = emptySet(),
    val fitPreference: String = "Regular",
    val favouriteColours: Set<String> = emptySet(),
    val avoidedColours: Set<String> = emptySet(),
    val colourContrast: String = "Balanced",
    val colourBrightness: String = "Medium",
    val locationCity: String = "",
    val photoConsent: Boolean = false,
    val locationConsent: Boolean = false,
    val analyticsConsent: Boolean = false,
    val notificationsEnabled: Boolean = false,
    val quietHours: String = "22:00 - 07:00",
    val reducedMotion: Boolean = false,
    val dismissedGaps: Set<String> = emptySet()
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    companion object {
        val IS_ONBOARDED = booleanPreferencesKey("is_onboarded")
        val THEME = stringPreferencesKey("theme")
        val STYLE_GOALS = stringSetPreferencesKey("style_goals")
        val FIT_PREFERENCE = stringPreferencesKey("fit_preference")
        val FAVOURITE_COLOURS = stringSetPreferencesKey("favourite_colours")
        val AVOIDED_COLOURS = stringSetPreferencesKey("avoided_colours")
        val COLOUR_CONTRAST = stringPreferencesKey("colour_contrast")
        val COLOUR_BRIGHTNESS = stringPreferencesKey("colour_brightness")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val LOCATION_CITY = stringPreferencesKey("location_city")
        val PHOTO_CONSENT = booleanPreferencesKey("photo_consent")
        val ANALYTICS_CONSENT = booleanPreferencesKey("analytics_consent")
        val LOCATION_CONSENT = booleanPreferencesKey("location_consent")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val QUIET_HOURS = stringPreferencesKey("quiet_hours")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val DISMISSED_GAPS = stringSetPreferencesKey("dismissed_gaps")
    }

    val preferencesFlow: Flow<UserProfilePreferences> = dataStore.data.map { prefs ->
        UserProfilePreferences(
            isOnboarded = prefs[IS_ONBOARDED] ?: false,
            theme = prefs[THEME] ?: "system",
            displayName = prefs[DISPLAY_NAME] ?: "",
            styleGoals = prefs[STYLE_GOALS] ?: emptySet(),
            fitPreference = prefs[FIT_PREFERENCE] ?: "Regular",
            favouriteColours = prefs[FAVOURITE_COLOURS] ?: emptySet(),
            avoidedColours = prefs[AVOIDED_COLOURS] ?: emptySet(),
            colourContrast = prefs[COLOUR_CONTRAST] ?: "Balanced",
            colourBrightness = prefs[COLOUR_BRIGHTNESS] ?: "Medium",
            locationCity = prefs[LOCATION_CITY] ?: "",
            photoConsent = prefs[PHOTO_CONSENT] ?: false,
            locationConsent = prefs[LOCATION_CONSENT] ?: false,
            analyticsConsent = prefs[ANALYTICS_CONSENT] ?: false,
            notificationsEnabled = prefs[NOTIFICATIONS_ENABLED] ?: false,
            quietHours = prefs[QUIET_HOURS] ?: "22:00 - 07:00",
            reducedMotion = prefs[REDUCED_MOTION] ?: false,
            dismissedGaps = prefs[DISMISSED_GAPS] ?: emptySet()
        )
    }

    val isOnboarded: Flow<Boolean> = preferencesFlow.map { it.isOnboarded }
    val theme: Flow<String> = preferencesFlow.map { it.theme }
    val styleGoals: Flow<Set<String>> = preferencesFlow.map { it.styleGoals }
    val fitPreference: Flow<String> = preferencesFlow.map { it.fitPreference }
    val displayName: Flow<String> = preferencesFlow.map { it.displayName }
    val locationCity: Flow<String> = preferencesFlow.map { it.locationCity }

    suspend fun getSnapshot(): UserProfilePreferences = preferencesFlow.first()

    suspend fun setOnboarded(value: Boolean) {
        dataStore.edit { it[IS_ONBOARDED] = value }
    }

    suspend fun setTheme(theme: String) {
        dataStore.edit { it[THEME] = theme }
    }

    suspend fun setStyleGoals(goals: Set<String>) {
        dataStore.edit { it[STYLE_GOALS] = goals }
    }

    suspend fun setFitPreference(fit: String) {
        dataStore.edit { it[FIT_PREFERENCE] = fit }
    }

    suspend fun setColourPreferences(
        favourites: Set<String>,
        avoided: Set<String>,
        contrast: String = "Balanced",
        brightness: String = "Medium"
    ) {
        dataStore.edit {
            it[FAVOURITE_COLOURS] = favourites
            it[AVOIDED_COLOURS] = avoided
            it[COLOUR_CONTRAST] = contrast
            it[COLOUR_BRIGHTNESS] = brightness
        }
    }

    suspend fun setDisplayName(name: String) {
        dataStore.edit { it[DISPLAY_NAME] = name }
    }

    suspend fun setLocationCity(city: String) {
        dataStore.edit { it[LOCATION_CITY] = city }
    }

    suspend fun setPhotoConsent(granted: Boolean) {
        dataStore.edit { it[PHOTO_CONSENT] = granted }
    }

    suspend fun setLocationConsent(granted: Boolean) {
        dataStore.edit { it[LOCATION_CONSENT] = granted }
    }

    suspend fun setAnalyticsConsent(granted: Boolean) {
        dataStore.edit { it[ANALYTICS_CONSENT] = granted }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        dataStore.edit { it[REDUCED_MOTION] = enabled }
    }

    suspend fun dismissGap(gapId: String) {
        dataStore.edit { prefs ->
            val current = prefs[DISMISSED_GAPS] ?: emptySet()
            prefs[DISMISSED_GAPS] = current + gapId
        }
    }

    suspend fun clearAll() {
        dataStore.edit { it.clear() }
    }
}
