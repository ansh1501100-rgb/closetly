package com.closetly.app.feature.outfits

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.closetly.app.data.local.entity.OutfitEntity
import com.closetly.app.data.local.entity.OutfitWearLogEntity
import com.closetly.app.data.local.entity.PlannedOutfitEntity
import com.closetly.app.data.local.entity.WardrobeItemEntity
import com.closetly.app.domain.recommendation.OutfitSuggestion
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OutfitsScreen(
    initialTab: Int = 0,
    onCreateOutfit: () -> Unit,
    viewModel: OutfitsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val tabs = listOf("Saved", "Ideas", "Calendar")
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
                TopAppBar(
                    title = { Text("Outfits", fontWeight = FontWeight.Bold) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                )
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.background
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title, fontWeight = if (selectedTab == index) FontWeight.SemiBold else FontWeight.Normal) }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateOutfit,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Outlined.Add, "Create outfit")
            }
        }
    ) { padding ->
        when (selectedTab) {
            0 -> SavedOutfitsTab(
                outfits = state.outfits,
                wardrobeById = state.wardrobeById,
                onCreateOutfit = onCreateOutfit,
                onFavourite = viewModel::toggleFavourite,
                onDelete = viewModel::deleteOutfit,
                onWearToday = viewModel::logWear,
                onPlanDate = { outfit, date -> viewModel.planForDate(outfit, date) },
                modifier = Modifier.padding(padding)
            )
            1 -> IdeasTab(
                state = state,
                onSelectOccasion = viewModel::setOccasion,
                onSelectWeather = viewModel::setWeather,
                onTryDifferentStyle = viewModel::tryDifferentStyle,
                onSaveSuggestion = viewModel::saveSuggestion,
                onFeedback = viewModel::recordFeedback,
                onResetLearning = viewModel::resetLearning,
                modifier = Modifier.padding(padding)
            )
            2 -> CalendarHistoryTab(
                planned = state.plannedOutfits,
                wearLogs = state.wearLogs,
                outfits = state.outfits,
                onDeletePlanned = viewModel::deletePlanned,
                onWearAgain = viewModel::logWear,
                modifier = Modifier.padding(padding)
            )
        }
    }
}

@Composable
private fun SavedOutfitsTab(
    outfits: List<OutfitEntity>,
    wardrobeById: Map<String, WardrobeItemEntity>,
    onCreateOutfit: () -> Unit,
    onFavourite: (OutfitEntity) -> Unit,
    onDelete: (OutfitEntity) -> Unit,
    onWearToday: (OutfitEntity) -> Unit,
    onPlanDate: (OutfitEntity, String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (outfits.isEmpty()) {
        Column(
            modifier = modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Outlined.Style, null, modifier = Modifier.size(68.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.25f))
            Spacer(Modifier.height(16.dp))
            Text("No saved outfits yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text(
                "Build your first look manually or explore Ideas from your wardrobe.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            Button(onClick = onCreateOutfit, shape = RoundedCornerShape(14.dp), modifier = Modifier.height(52.dp)) {
                Icon(Icons.Outlined.Add, null)
                Spacer(Modifier.width(8.dp))
                Text("Build Outfit")
            }
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(outfits, key = { it.id }) { outfit ->
                val resolvedItems = outfit.itemIds.mapNotNull { wardrobeById[it] }
                OutfitCard(
                    outfit = outfit,
                    resolvedItems = resolvedItems,
                    onFavourite = { onFavourite(outfit) },
                    onDelete = { onDelete(outfit) },
                    onWearToday = { onWearToday(outfit) },
                    onPlanToday = { onPlanDate(outfit, LocalDate.now().toString()) },
                    onPlanTomorrow = { onPlanDate(outfit, LocalDate.now().plusDays(1).toString()) }
                )
            }
        }
    }
}

@Composable
private fun OutfitCard(
    outfit: OutfitEntity,
    resolvedItems: List<WardrobeItemEntity>,
    onFavourite: () -> Unit,
    onDelete: () -> Unit,
    onWearToday: () -> Unit,
    onPlanToday: () -> Unit,
    onPlanTomorrow: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(outfit.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    if (outfit.occasion.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(outfit.occasion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row {
                    IconButton(onClick = onFavourite) {
                        Icon(
                            if (outfit.isFavourite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favourite",
                            tint = if (outfit.isFavourite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "Options")
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Plan for Today") },
                                leadingIcon = { Icon(Icons.Outlined.Today, null) },
                                onClick = { showMenu = false; onPlanToday() }
                            )
                            DropdownMenuItem(
                                text = { Text("Plan for Tomorrow") },
                                leadingIcon = { Icon(Icons.Outlined.Event, null) },
                                onClick = { showMenu = false; onPlanTomorrow() }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                onClick = { showMenu = false; onDelete() },
                                leadingIcon = { Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.error) }
                            )
                        }
                    }
                }
            }

            if (resolvedItems.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(resolvedItems) { item ->
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface)
                        ) {
                            if (item.imageUri.isNotBlank()) {
                                AsyncImage(item.imageUri, item.name, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            } else {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Checkroom, null, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            if (outfit.styleTags.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    outfit.styleTags.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = onWearToday, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.CheckCircle, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Wear Today")
                }
                OutlinedButton(onClick = onPlanToday, shape = RoundedCornerShape(12.dp)) {
                    Text("Plan")
                }
            }
        }
    }
}

@Composable
private fun IdeasTab(
    state: OutfitsUiState,
    onSelectOccasion: (String) -> Unit,
    onSelectWeather: (String) -> Unit,
    onTryDifferentStyle: () -> Unit,
    onSaveSuggestion: (OutfitSuggestion) -> Unit,
    onFeedback: (OutfitSuggestion, String) -> Unit,
    onResetLearning: () -> Unit,
    modifier: Modifier = Modifier
) {
    val occasions = listOf("Casual", "Work", "Smart Casual", "Formal", "Weekend", "Sporty")
    val weathers = listOf("Warm", "Mild", "Cool", "Cold", "Rainy")

    LazyColumn(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Occasion", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(occasions) { occ ->
                    FilterChip(
                        selected = state.selectedOccasion == occ,
                        onClick = { onSelectOccasion(occ) },
                        label = { Text(occ) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("Weather", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(weathers) { w ->
                    FilterChip(
                        selected = state.selectedWeather == w,
                        onClick = { onSelectWeather(w) },
                        label = { Text(w) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = onTryDifferentStyle, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.AutoAwesome, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(state.requestedStyle?.let { "Style: $it" } ?: "Try a different style")
                }
                TextButton(onClick = onResetLearning) {
                    Text("Reset learning", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (state.suggestions.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Outlined.Checkroom, null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(10.dp))
                        Text("Add at least a top or dress to get offline suggestions", style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Closetly generates explainable outfit ideas strictly from items you already own — no purchase pressure.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(state.suggestions, key = { it.signature }) { suggestion ->
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                suggestion.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    "${suggestion.confidence} · ${suggestion.scorePercent}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(suggestion.items) { item ->
                                Column(modifier = Modifier.width(68.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surface)
                                    ) {
                                        if (item.imageUri.isNotBlank()) {
                                            AsyncImage(item.imageUri, item.name, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                        } else {
                                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                Icon(Icons.Outlined.Checkroom, null, modifier = Modifier.size(22.dp))
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(item.name, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Why: ${suggestion.reason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(4.dp))
                        Text(suggestion.colourHarmonyExplanation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        if (suggestion.optionalSwap != null) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Optional layer swap: ${suggestion.optionalSwap.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onSaveSuggestion(suggestion) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Save Look")
                            }
                            OutlinedButton(
                                onClick = { onFeedback(suggestion, "LIKE") },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Outlined.ThumbUp, "More like this", modifier = Modifier.size(16.dp))
                            }
                            OutlinedButton(
                                onClick = { onFeedback(suggestion, "DISLIKE") },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Outlined.ThumbDown, "Less like this", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarHistoryTab(
    planned: List<PlannedOutfitEntity>,
    wearLogs: List<OutfitWearLogEntity>,
    outfits: List<OutfitEntity>,
    onDeletePlanned: (PlannedOutfitEntity) -> Unit,
    onWearAgain: (OutfitEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val sdf = remember { SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()) }
    LazyColumn(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Planned Outfits", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        if (planned.isEmpty()) {
            item {
                Text(
                    "No outfits planned yet. Tap Plan on any saved outfit to schedule it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(planned, key = { it.id }) { plan ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(plan.plannedDateIso, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(plan.outfitName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        }
                        IconButton(onClick = { onDeletePlanned(plan) }) {
                            Icon(Icons.Outlined.Close, "Remove plan")
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            Text("Wear History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        if (wearLogs.isEmpty()) {
            item {
                Text(
                    "No wear history logged yet. Repeating outfits is normal and sustainable!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(wearLogs, key = { it.id }) { log ->
                val matchingOutfit = outfits.find { it.id == log.outfitId }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.outfitName.ifBlank { "Outfit" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(sdf.format(Date(log.wornAt)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (matchingOutfit != null) {
                            TextButton(onClick = { onWearAgain(matchingOutfit) }) {
                                Text("Wear again")
                            }
                        }
                    }
                }
            }
        }
    }
}
