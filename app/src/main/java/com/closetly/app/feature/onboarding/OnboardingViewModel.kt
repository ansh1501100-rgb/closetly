package com.closetly.app.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.closetly.app.data.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val prefs: UserPreferencesRepository
) : ViewModel() {

    val isOnboarded: StateFlow<Boolean?> = prefs.isOnboarded
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun completeOnboarding(
        name: String,
        styleGoals: Set<String>,
        fitPreference: String,
        favouriteColours: Set<String>,
        avoidedColours: Set<String>,
        city: String,
        photoConsent: Boolean
    ) {
        viewModelScope.launch {
            if (name.isNotBlank()) prefs.setDisplayName(name.trim())
            if (styleGoals.isNotEmpty()) prefs.setStyleGoals(styleGoals)
            if (fitPreference.isNotBlank()) prefs.setFitPreference(fitPreference)
            if (favouriteColours.isNotEmpty() || avoidedColours.isNotEmpty()) {
                prefs.setColourPreferences(favouriteColours, avoidedColours)
            }
            if (city.isNotBlank()) {
                prefs.setLocationCity(city.trim())
                prefs.setLocationConsent(true)
            }
            prefs.setPhotoConsent(photoConsent)
            prefs.setOnboarded(true)
        }
    }
}
