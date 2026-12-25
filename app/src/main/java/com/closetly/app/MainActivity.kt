package com.closetly.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.closetly.app.core.designsystem.theme.ClosetlyTheme
import com.closetly.app.data.repository.UserPreferencesRepository
import com.closetly.app.data.repository.UserProfilePreferences
import com.closetly.app.navigation.ClosetlyNavHost
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    prefs: UserPreferencesRepository
) : ViewModel() {
    val userPrefs: StateFlow<UserProfilePreferences?> = prefs.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val mainVm: MainViewModel = hiltViewModel()
            val userPrefs by mainVm.userPrefs.collectAsState()

            userPrefs?.let { prefs ->
                ClosetlyTheme(themeMode = prefs.theme) {
                    ClosetlyNavHost(
                        isOnboarded = prefs.isOnboarded,
                        reducedMotion = prefs.reducedMotion
                    )
                }
            }
        }
    }
}
