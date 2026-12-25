package com.closetly.app.feature.outfits

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.closetly.app.data.local.entity.WardrobeItemEntity
import com.closetly.app.domain.recommendation.OutfitRecommendationEngine

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OutfitBuilderScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: OutfitBuilderViewModel = hiltViewModel()
) {
    val wardrobeItems by viewModel.wardrobeItems.collectAsState()
    val userPrefs by viewModel.userPrefs.collectAsState()
    var selectedItems by remember { mutableStateOf(listOf<WardrobeItemEntity>()) }
    var outfitName by remember { mutableStateOf("") }
    var occasion by remember { mutableStateOf("") }
    var season by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedTags by remember { mutableStateOf(setOf<String>()) }
    var activeCategoryRail by remember { mutableStateOf("All") }

    val categoryRails = listOf("All", "Tops", "Bottoms", "Dresses/One-pieces", "Outerwear", "Footwear", "Bags", "Accessories")
    val tagOptions = listOf("Casual", "Formal", "Smart Casual", "Sporty", "Minimal", "Weekend", "Evening")
    val filteredItems = remember(wardrobeItems, activeCategoryRail) {
        if (activeCategoryRail == "All") wardrobeItems
        else wardrobeItems.filter { it.category == activeCategoryRail }
    }

    val harmonyNote = remember(selectedItems, userPrefs) {
        if (selectedItems.size >= 2) {
            OutfitRecommendationEngine.evaluateColourHarmony(selectedItems, userPrefs).second
        } else null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Build Outfit", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, "Back")
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            if (selectedItems.isNotEmpty()) {
                                viewModel.saveOutfit(
                                    name = outfitName,
                                    selectedItems = selectedItems,
                                    occasion = occasion,
                                    season = season,
                                    notes = notes,
                                    tags = selectedTags.toList()
                                )
                                onSaved()
                            }
                        },
                        enabled = selectedItems.isNotEmpty()
                    ) {
                        Text("Save", fontWeight = FontWeight.SemiBold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Selected Outfit Board
            if (selectedItems.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Outfit Board (${selectedItems.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(selectedItems, key = { it.id }) { item ->
                                val idx = selectedItems.indexOf(item)
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.surface)
                                        ) {
                                            if (item.imageUri.isNotBlank()) {
                                                AsyncImage(item.imageUri, item.name, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                            } else {
                                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                    Icon(Icons.Outlined.Checkroom, null, modifier = Modifier.size(24.dp))
                                                }
                                            }
                                        }
                                        IconButton(
                                            onClick = { selectedItems = selectedItems - item },
                                            modifier = Modifier
                                                .size(22.dp)
                                                .align(Alignment.TopEnd)
                                                .clip(RoundedCornerShape(50))
                                                .background(MaterialTheme.colorScheme.error)
                                        ) {
                                            Icon(Icons.Outlined.Close, "Remove", tint = MaterialTheme.colorScheme.onError, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                    Row {
                                        IconButton(
                                            onClick = {
                                                if (idx > 0) {
                                                    val mutable = selectedItems.toMutableList()
                                                    mutable[idx] = mutable[idx - 1]
                                                    mutable[idx - 1] = item
                                                    selectedItems = mutable
                                                }
                                            },
                                            enabled = idx > 0,
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Outlined.ArrowBack, "Move earlier", modifier = Modifier.size(14.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                if (idx < selectedItems.lastIndex) {
                                                    val mutable = selectedItems.toMutableList()
                                                    mutable[idx] = mutable[idx + 1]
                                                    mutable[idx + 1] = item
                                                    selectedItems = mutable
                                                }
                                            },
                                            enabled = idx < selectedItems.lastIndex,
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Outlined.ArrowForward, "Move later", modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                        if (harmonyNote != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Colour note: $harmonyNote",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = outfitName,
                    onValueChange = { outfitName = it },
                    label = { Text("Outfit name") },
                    placeholder = { Text("e.g. Weekend Linen Look") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = occasion,
                        onValueChange = { occasion = it },
                        label = { Text("Occasion") },
                        placeholder = { Text("Work, Casual…") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = season,
                        onValueChange = { season = it },
                        label = { Text("Season") },
                        placeholder = { Text("Spring, All…") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                }

                Text("Style Tags", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    tagOptions.forEach { tag ->
                        FilterChip(
                            selected = tag in selectedTags,
                            onClick = { selectedTags = if (tag in selectedTags) selectedTags - tag else selectedTags + tag },
                            label = { Text(tag) }
                        )
                    }
                }

                HorizontalDivider()
                Text("Pick from Wardrobe", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }

            // Category rails
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categoryRails) { cat ->
                    FilterChip(
                        selected = activeCategoryRail == cat,
                        onClick = { activeCategoryRail = cat },
                        label = { Text(cat) }
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filteredItems.isEmpty()) {
                    Text(
                        "No items in this category yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    filteredItems.forEach { item ->
                        val isSelected = item in selectedItems
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedItems = if (isSelected) selectedItems - item else selectedItems + item
                                },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                if (isSelected) 1.5.dp else 1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                ) {
                                    if (item.imageUri.isNotBlank()) {
                                        AsyncImage(item.imageUri, item.name, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                    } else {
                                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Outlined.Checkroom, null, modifier = Modifier.size(24.dp))
                                        }
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                                    Text(
                                        listOfNotNull(item.category, item.colours.firstOrNull()).joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isSelected) Icon(Icons.Outlined.Check, "Selected", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    minLines = 2
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
