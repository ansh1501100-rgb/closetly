package com.closetly.app.feature.discover

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiscoverScreen(
    onOpenOutfitIdeas: () -> Unit = {},
    viewModel: DiscoverViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var showAddWishlistDialog by remember { mutableStateOf(false) }
    var showColourQuizDialog by remember { mutableStateOf(false) }
    var showPhotoConsentDialog by remember { mutableStateOf(false) }

    val colourPhotoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.analyzePhotoForColours(uri)
        }
    }

    if (showAddWishlistDialog) {
        AddWishlistDialog(
            onDismiss = { showAddWishlistDialog = false },
            onAdd = { title, cat, col, price, source, notes ->
                viewModel.addWishlistItem(title, cat, col, price, source, notes)
                showAddWishlistDialog = false
            }
        )
    }

    if (showPhotoConsentDialog) {
        AlertDialog(
            onDismissRequest = { showPhotoConsentDialog = false },
            title = { Text("Optional Photo Colour Exploration") },
            text = {
                Text(
                    "If you allow this, Closetly samples coarse colour tones on-device from a photo you pick to suggest tentative warm/cool palette notes. Your photo is never saved, uploaded, or used to judge appearance, age, or body shape. Lighting and camera white balance affect results."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.grantPhotoConsent(true)
                    showPhotoConsentDialog = false
                }) { Text("Allow On-Device Sampling") }
            },
            dismissButton = {
                TextButton(onClick = { showPhotoConsentDialog = false }) { Text("Keep Disabled") }
            }
        )
    }

    if (showColourQuizDialog) {
        ColourQuizDialog(
            initialFavs = state.preferences.favouriteColours,
            initialAvoided = state.preferences.avoidedColours,
            initialContrast = state.preferences.colourContrast,
            initialBrightness = state.preferences.colourBrightness,
            onDismiss = { showColourQuizDialog = false },
            onSave = { favs, avoided, contrast, brightness ->
                viewModel.saveColourPreferences(favs, avoided, contrast, brightness)
                showColourQuizDialog = false
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Discover", fontWeight = FontWeight.Bold) },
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
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Use What You Own first
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Checkroom, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Use What You Own",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Closetly prioritises reusing what is already in your wardrobe before suggesting anything new.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(0.85f)
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = onOpenOutfitIdeas,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Explore Outfit Ideas")
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Outlined.ArrowForward, null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // 2. Personal Style & Colour Assistant
            item {
                Text("Personal Colour Assistant", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "Manual Palette & Pairing Guide",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        val favs = state.preferences.favouriteColours
                        Text(
                            if (favs.isNotEmpty()) "Loved: ${favs.joinToString(", ")}"
                            else "No favourite colours set yet — take the quick manual quiz anytime.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Contrast: ${state.preferences.colourContrast} · Brightness: ${state.preferences.colourBrightness}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showColourQuizDialog = true },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Outlined.Palette, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Colour Quiz")
                            }
                            if (state.preferences.photoConsent) {
                                FilledTonalButton(
                                    onClick = { colourPhotoLauncher.launch("image/*") },
                                    shape = RoundedCornerShape(12.dp),
                                    enabled = !state.analyzingImage
                                ) {
                                    Icon(Icons.Outlined.Colorize, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (state.analyzingImage) "Sampling…" else "Sample Photo")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { showPhotoConsentDialog = true },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Enable Photo Sample")
                                }
                            }
                        }

                        // Tentative on-device palette result
                        state.paletteResult?.let { result ->
                            HorizontalDivider()
                            Text(
                                "Tentative Observation: ${result.undertoneLeaning} (${result.contrastHint})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Suggested harmonious tones: ${result.suggestedColours.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                result.confidenceNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.applySuggestedPalette(result.suggestedColours) },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Add to My Palette")
                                }
                                TextButton(onClick = viewModel::clearPaletteResult) {
                                    Text("Dismiss")
                                }
                            }
                        }

                        HorizontalDivider()
                        Text(
                            "Pairing Concepts: Neutral + Accent anchors bright pieces with ivory/charcoal; Analogous blends neighbouring hues softly; Monochrome layers shades of one colour.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 3. Wardrobe Gap Analysis (inventory-based)
            item {
                Text("Wardrobe Gap Analysis", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                if (state.gaps.isEmpty()) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Balanced for your current items",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "As your wardrobe grows, Closetly checks your actual items to note optional missing staples — never pressuring you to shop.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(0.85f)
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.gaps.forEach { gap ->
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            gap.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = { viewModel.dismissGap(gap.id) }) {
                                            Text("Not relevant")
                                        }
                                    }
                                    Text(
                                        "${gap.evidence} (Confidence: ${gap.confidence})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(0.85f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Thoughtful Wishlist with "Already own something similar?"
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Mindful Wishlist", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    FilledTonalButton(
                        onClick = { showAddWishlistDialog = true },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }

            if (state.wishlist.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Pause before purchasing",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Save items you're considering with a target price. Closetly will automatically check if you already own something similar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(state.wishlist, key = { it.item.id }) { entry ->
                    val w = entry.item
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(w.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    val meta = listOfNotNull(
                                        w.category.takeIf { it.isNotBlank() },
                                        w.colour.takeIf { it.isNotBlank() },
                                        w.targetPrice?.let { "Target: ${w.currency} ${it.toInt()}" }
                                    ).joinToString(" · ")
                                    if (meta.isNotBlank()) {
                                        Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(onClick = { viewModel.deleteWishlistItem(w) }) {
                                    Icon(Icons.Outlined.DeleteOutline, "Remove", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (entry.similarOwned.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        "Already own something similar: ${entry.similarOwned.joinToString(", ") { it.name }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun AddWishlistDialog(
    onDismiss: () -> Unit,
    onAdd: (title: String, category: String, colour: String, price: Double?, source: String, notes: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Tops") }
    var colour by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to Mindful Wishlist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Item title *") }, singleLine = true)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                OutlinedTextField(value = colour, onValueChange = { colour = it }, label = { Text("Colour") }, singleLine = true)
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it },
                    label = { Text("Target price") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(value = source, onValueChange = { source = it }, label = { Text("Store / Source (optional)") }, singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Why do I need this?") })
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = { onAdd(title, category, colour, price.toDoubleOrNull(), source, notes) }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColourQuizDialog(
    initialFavs: Set<String>,
    initialAvoided: Set<String>,
    initialContrast: String,
    initialBrightness: String,
    onDismiss: () -> Unit,
    onSave: (Set<String>, Set<String>, String, String) -> Unit
) {
    var favs by remember { mutableStateOf(initialFavs) }
    var avoided by remember { mutableStateOf(initialAvoided) }
    var contrast by remember { mutableStateOf(initialContrast) }
    var brightness by remember { mutableStateOf(initialBrightness) }

    val palette = listOf("Ivory", "Black", "Charcoal", "Navy", "Sage", "Olive", "Terracotta", "Beige", "Camel", "Burgundy", "Slate Blue", "Lavender")
    val contrasts = listOf("Soft", "Balanced", "High")
    val brightnesses = listOf("Light", "Medium", "Deep")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Colour Preference Quiz") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Colours you love", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    palette.forEach { col ->
                        FilterChip(
                            selected = col in favs,
                            onClick = {
                                avoided = avoided - col
                                favs = if (col in favs) favs - col else favs + col
                            },
                            label = { Text(col) }
                        )
                    }
                }
                Text("Contrast preference", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    contrasts.forEach { c ->
                        FilterChip(selected = contrast == c, onClick = { contrast = c }, label = { Text(c) })
                    }
                }
                Text("Preferred brightness", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    brightnesses.forEach { b ->
                        FilterChip(selected = brightness == b, onClick = { brightness = b }, label = { Text(b) })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(favs, avoided, contrast, brightness) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
