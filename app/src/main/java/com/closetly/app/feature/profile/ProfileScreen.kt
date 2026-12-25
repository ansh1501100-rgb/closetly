package com.closetly.app.feature.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.closetly.app.R

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val prefs by viewModel.userPrefs.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showEditIdentityDialog by remember { mutableStateOf(false) }
    var showStyleDialog by remember { mutableStateOf(false) }
    var showFitDialog by remember { mutableStateOf(false) }
    var showColourDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Reset all data?") },
            text = { Text("This clears your wardrobe items, outfits, wear logs, wishlist, photos, and preferences from this device. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearAllData()
                    showDeleteDialog = false
                }) { Text("Reset Everything", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showEditIdentityDialog) {
        var name by remember { mutableStateOf(prefs.displayName) }
        var city by remember { mutableStateOf(prefs.locationCity) }
        AlertDialog(
            onDismissRequest = { showEditIdentityDialog = false },
            title = { Text("Profile & City") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display name") }, singleLine = true)
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City for weather (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateNameAndCity(name, city)
                    showEditIdentityDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditIdentityDialog = false }) { Text("Cancel") } }
        )
    }

    if (showStyleDialog) {
        val options = listOf("Casual", "Smart Casual", "Formal", "Streetwear", "Minimal", "Sporty", "Traditional/Ethnic", "Vintage", "Modest", "Creative")
        var selected by remember { mutableStateOf(prefs.styleGoals) }
        AlertDialog(
            onDismissRequest = { showStyleDialog = false },
            title = { Text("Style Preferences") },
            text = {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    options.forEach { goal ->
                        FilterChip(
                            selected = goal in selected,
                            onClick = { selected = if (goal in selected) selected - goal else selected + goal },
                            label = { Text(goal) }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.updateStyleGoals(selected); showStyleDialog = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showStyleDialog = false }) { Text("Cancel") } }
        )
    }

    if (showFitDialog) {
        val options = listOf("Relaxed", "Regular", "Fitted", "Modest", "Loose")
        var selected by remember { mutableStateOf(prefs.fitPreference) }
        AlertDialog(
            onDismissRequest = { showFitDialog = false },
            title = { Text("Comfort & Fit Preference") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    options.forEach { fit ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { selected = fit }.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selected == fit, onClick = { selected = fit })
                            Spacer(Modifier.width(8.dp))
                            Text(fit, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.updateFitPreference(selected); showFitDialog = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showFitDialog = false }) { Text("Cancel") } }
        )
    }

    if (showColourDialog) {
        val palette = listOf("Ivory", "Black", "Charcoal", "Navy", "Sage", "Olive", "Terracotta", "Beige", "Camel", "Burgundy", "Slate Blue", "Lavender")
        var favs by remember { mutableStateOf(prefs.favouriteColours) }
        AlertDialog(
            onDismissRequest = { showColourDialog = false },
            title = { Text("Favourite Colours") },
            text = {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    palette.forEach { col ->
                        FilterChip(
                            selected = col in favs,
                            onClick = { favs = if (col in favs) favs - col else favs + col },
                            label = { Text(col) }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.updateColourPreferences(favs, prefs.avoidedColours); showColourDialog = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showColourDialog = false }) { Text("Cancel") } }
        )
    }

    if (showThemeDialog) {
        val modes = listOf("system" to "System default", "light" to "Light (Warm Ivory)", "dark" to "Dark (Charcoal)")
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("Choose Theme") },
            text = {
                Column {
                    modes.forEach { (key, label) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                viewModel.setTheme(key)
                                showThemeDialog = false
                            }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = prefs.theme == key, onClick = {
                                viewModel.setTheme(key)
                                showThemeDialog = false
                            })
                            Spacer(Modifier.width(8.dp))
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) { Text("Close") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy & Accessibility") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ConsentSwitchRow("Photo colour exploration", prefs.photoConsent, viewModel::setPhotoConsent)
                    ConsentSwitchRow("City weather lookup", prefs.locationConsent, viewModel::setLocationConsent)
                    ConsentSwitchRow("Privacy-safe diagnostics", prefs.analyticsConsent, viewModel::setAnalyticsConsent)
                    ConsentSwitchRow("Calm daily reminders", prefs.notificationsEnabled, viewModel::setNotificationsEnabled)
                    ConsentSwitchRow("Reduce motion", prefs.reducedMotion, viewModel::setReducedMotion)
                    HorizontalDivider()
                    TextButton(onClick = {
                        viewModel.deleteSavedImagesOnly()
                        showPrivacyDialog = false
                    }) {
                        Text("Delete all stored photos", color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Done") }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Profile", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { showEditIdentityDialog = true },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.closetly_logo),
                            contentDescription = "Closetly",
                            modifier = Modifier.size(56.dp).clip(CircleShape)
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                prefs.displayName.ifBlank { "Your Wardrobe Profile" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                prefs.locationCity.ifBlank { "Tap to set name & city" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit profile", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item {
                SettingsSectionHeader("Style & Comfort")
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column {
                        SettingsRow(
                            icon = Icons.Outlined.Palette,
                            title = "Style Preferences",
                            subtitle = prefs.styleGoals.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: "Not set",
                            onClick = { showStyleDialog = true }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsRow(
                            icon = Icons.Outlined.Straighten,
                            title = "Fit & Comfort",
                            subtitle = prefs.fitPreference,
                            onClick = { showFitDialog = true }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsRow(
                            icon = Icons.Outlined.ColorLens,
                            title = "Colour Palette",
                            subtitle = prefs.favouriteColours.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: "Not set",
                            onClick = { showColourDialog = true }
                        )
                    }
                }
            }

            item {
                SettingsSectionHeader("Appearance")
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    SettingsRow(
                        icon = Icons.Outlined.DarkMode,
                        title = "Theme",
                        subtitle = prefs.theme.replaceFirstChar { it.uppercase() },
                        onClick = { showThemeDialog = true }
                    )
                }
            }

            item {
                SettingsSectionHeader("Privacy & Data")
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column {
                        SettingsRow(
                            icon = Icons.Outlined.Lock,
                            title = "Privacy & Accessibility Centre",
                            subtitle = "Consents, notifications & reduced motion",
                            onClick = { showPrivacyDialog = true }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsRow(
                            icon = Icons.Outlined.Download,
                            title = "Export My Data",
                            subtitle = "Share JSON backup of wardrobe & outfits",
                            onClick = { viewModel.exportAllData() }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsRow(
                            icon = Icons.Outlined.DeleteForever,
                            title = "Reset All Data",
                            subtitle = "Erase wardrobe, photos & preferences",
                            tint = MaterialTheme.colorScheme.error,
                            onClick = { showDeleteDialog = true }
                        )
                    }
                }
            }

            item {
                SettingsSectionHeader("About")
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column {
                        SettingsInfoRow("Version", "1.0.0")
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsInfoRow("Storage", "Offline-first (Room + DataStore)")
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Closetly never scores, ranks, or judges your body or appearance. Fit and style recommendations follow only the preferences you choose.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun ConsentSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 6.dp, top = 4.dp)
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = tint)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (tint == MaterialTheme.colorScheme.error) tint else MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
        Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.5f))
    }
}

@Composable
private fun SettingsInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
