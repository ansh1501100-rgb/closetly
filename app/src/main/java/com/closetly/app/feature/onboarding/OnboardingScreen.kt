package com.closetly.app.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.closetly.app.R

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    onComplete: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    var currentPage by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf("") }
    var selectedStyleGoals by remember { mutableStateOf(setOf<String>()) }
    var selectedFit by remember { mutableStateOf("Regular") }
    var favouriteColours by remember { mutableStateOf(setOf<String>()) }
    var avoidedColours by remember { mutableStateOf(setOf<String>()) }
    var city by remember { mutableStateOf("") }
    var photoConsent by remember { mutableStateOf(false) }

    val styleGoalOptions = listOf(
        "Casual", "Smart Casual", "Formal", "Streetwear",
        "Minimal", "Sporty", "Traditional/Ethnic", "Vintage",
        "Modest", "Creative", "Other"
    )
    val fitOptions = listOf("Relaxed", "Regular", "Fitted", "Modest", "Loose")
    val colourOptions = listOf(
        "Ivory", "Black", "Charcoal", "Navy", "Sage", "Olive",
        "Terracotta", "Beige", "Camel", "Burgundy", "Slate Blue", "Lavender"
    )
    val totalPages = 5

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
        ) {
            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repeat(totalPages) { page ->
                        Box(
                            modifier = Modifier
                                .height(3.dp)
                                .weight(1f)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (page <= currentPage) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                TextButton(
                    onClick = {
                        viewModel.completeOnboarding(
                            name, selectedStyleGoals, selectedFit,
                            favouriteColours, avoidedColours, city, photoConsent
                        )
                        onComplete()
                    }
                ) {
                    Text("Skip", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            AnimatedContent(
                modifier = Modifier.weight(1f),
                targetState = currentPage,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally { it / 3 } + fadeIn(tween(220))).togetherWith(
                            slideOutHorizontally { -it / 3 } + fadeOut(tween(180))
                        )
                    } else {
                        (slideInHorizontally { -it / 3 } + fadeIn(tween(220))).togetherWith(
                            slideOutHorizontally { it / 3 } + fadeOut(tween(180))
                        )
                    }
                },
                label = "onboarding_page"
            ) { page ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    when (page) {
                        0 -> WelcomePage(name = name, onNameChange = { name = it })
                        1 -> StyleGoalsPage(
                            options = styleGoalOptions,
                            selected = selectedStyleGoals,
                            onToggle = { goal ->
                                selectedStyleGoals = if (goal in selectedStyleGoals)
                                    selectedStyleGoals - goal else selectedStyleGoals + goal
                            }
                        )
                        2 -> FitPreferencePage(
                            options = fitOptions,
                            selected = selectedFit,
                            onSelect = { selectedFit = it }
                        )
                        3 -> ColoursPage(
                            options = colourOptions,
                            favourites = favouriteColours,
                            avoided = avoidedColours,
                            onToggleFav = { col ->
                                avoidedColours = avoidedColours - col
                                favouriteColours = if (col in favouriteColours)
                                    favouriteColours - col else favouriteColours + col
                            },
                            onToggleAvoid = { col ->
                                favouriteColours = favouriteColours - col
                                avoidedColours = if (col in avoidedColours)
                                    avoidedColours - col else avoidedColours + col
                            }
                        )
                        4 -> ContextAndPrivacyPage(
                            city = city,
                            onCityChange = { city = it },
                            photoConsent = photoConsent,
                            onPhotoConsentChange = { photoConsent = it }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentPage > 0) {
                    TextButton(
                        onClick = { currentPage-- },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Back", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    Spacer(Modifier.width(72.dp))
                }

                Button(
                    onClick = {
                        if (currentPage < totalPages - 1) {
                            currentPage++
                        } else {
                            viewModel.completeOnboarding(
                                name, selectedStyleGoals, selectedFit,
                                favouriteColours, avoidedColours, city, photoConsent
                            )
                            onComplete()
                        }
                    },
                    modifier = Modifier
                        .height(52.dp)
                        .widthIn(min = 148.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        text = if (currentPage < totalPages - 1) "Continue" else "Enter Closetly",
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.Outlined.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomePage(name: String, onNameChange: (String) -> Unit) {
    Column {
        Image(
            painter = painterResource(id = R.drawable.closetly_logo),
            contentDescription = "Closetly Logo",
            modifier = Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(20.dp))
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Welcome to\nClosetly",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "A calm digital wardrobe to catalogue what you already own, build outfits for real occasions, and dress with clarity.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "What should we call you?",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Your name (optional)") },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "No account or photos required. Everything stays private on your device.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StyleGoalsPage(
    options: List<String>,
    selected: Set<String>,
    onToggle: (String) -> Unit
) {
    Column {
        Text(
            text = "Your style goals",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Choose any styles that feel like you. You can update these anytime.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            options.forEach { goal ->
                val isSelected = goal in selected
                FilterChip(
                    selected = isSelected,
                    onClick = { onToggle(goal) },
                    label = { Text(goal) },
                    leadingIcon = if (isSelected) {
                        {
                            Icon(
                                Icons.Outlined.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }
    }
}

@Composable
private fun FitPreferencePage(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Column {
        Text(
            text = "Comfort & fit preferences",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Suggestions follow how you prefer clothes to feel and drape — never body judgements.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))
        options.forEach { fit ->
            val isSelected = fit == selected
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .clickable { onSelect(fit) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant
                ),
                border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = fit,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurface
                    )
                    if (isSelected) {
                        Icon(
                            Icons.Outlined.Check,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColoursPage(
    options: List<String>,
    favourites: Set<String>,
    avoided: Set<String>,
    onToggleFav: (String) -> Unit,
    onToggleAvoid: (String) -> Unit
) {
    Column {
        Text(
            text = "Colour preferences",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Pick colours you love wearing and any you prefer to skip.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text("Colours I love", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { col ->
                FilterChip(
                    selected = col in favourites,
                    onClick = { onToggleFav(col) },
                    label = { Text(col) }
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text("Prefer not to wear", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { col ->
                FilterChip(
                    selected = col in avoided,
                    onClick = { onToggleAvoid(col) },
                    label = { Text(col) }
                )
            }
        }
    }
}

@Composable
private fun ContextAndPrivacyPage(
    city: String,
    onCityChange: (String) -> Unit,
    photoConsent: Boolean,
    onPhotoConsentChange: (Boolean) -> Unit
) {
    Column {
        Text(
            text = "Weather & optional colour exploration",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Both options are completely optional — Closetly works fully offline without them.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))
        OutlinedTextField(
            value = city,
            onValueChange = onCityChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("City name (e.g. Delhi, London)") },
            label = { Text("City for weather chip (optional)") },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(20.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Optional image colour exploration",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Estimates tentative warm/cool palette notes on-device from a photo you pick. Photos are never stored or used to judge appearance.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = photoConsent,
                    onCheckedChange = onPhotoConsentChange
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            )
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "You control every permission and can export or delete all data anytime in Profile.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
