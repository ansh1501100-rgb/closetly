package com.closetly.app.feature.wardrobe

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ItemDetailScreen(
    itemId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit = {},
    viewModel: ItemDetailViewModel = hiltViewModel()
) {
    val detailState by viewModel.observeDetail(itemId).collectAsState(initial = ItemDetailUiState())
    val item = detailState.item
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete item?") },
            text = { Text("This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    item?.let { viewModel.deleteItem(it) }
                    showDeleteDialog = false
                    onBack()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(item?.name ?: "Item", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, "Back")
                    }
                },
                actions = {
                    item?.let { currentItem ->
                        IconButton(onClick = { onEdit(currentItem.id) }) {
                            Icon(Icons.Outlined.Edit, "Edit")
                        }
                        IconButton(onClick = {
                            viewModel.updateItem(currentItem.copy(isFavourite = !currentItem.isFavourite))
                        }) {
                            Icon(
                                if (currentItem.isFavourite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Favourite",
                                tint = if (currentItem.isFavourite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = {
                            if (currentItem.isArchived) {
                                viewModel.unarchiveItem(currentItem.id)
                            } else {
                                viewModel.archiveItem(currentItem.id)
                            }
                            onBack()
                        }) {
                            Icon(
                                if (currentItem.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                if (currentItem.isArchived) "Restore" else "Archive"
                            )
                        }
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Outlined.Delete, "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        if (item == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    if (item.imageUri.isNotBlank()) {
                        AsyncImage(
                            model = item.imageUri,
                            contentDescription = item.name,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.Checkroom,
                                null,
                                modifier = Modifier.size(80.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.25f)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text(
                                item.category + if (item.subcategory.isNotBlank()) " · ${item.subcategory}" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { viewModel.toggleLaundryStatus(item) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                if (item.laundryStatus.equals("Clean", true)) Icons.Outlined.CheckCircle else Icons.Outlined.LocalLaundryService,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(item.laundryStatus)
                        }
                    }

                    HorizontalDivider()

                    DetailSection("Details") {
                        if (item.colours.isNotEmpty()) DetailRow("Colours", item.colours.joinToString(", "))
                        if (item.pattern.isNotBlank()) DetailRow("Pattern", item.pattern)
                        if (item.material.isNotBlank()) DetailRow("Material", item.material)
                        if (item.formality.isNotBlank()) DetailRow("Formality", item.formality)
                        if (item.warmth.isNotBlank()) DetailRow("Warmth", item.warmth)
                        DetailRow("Condition", item.condition)
                        DetailRow("Laundry", item.laundryStatus)
                        if (item.brand.isNotBlank()) DetailRow("Brand", item.brand)
                        if (item.price != null && detailState.wearCount > 0) {
                            val cpw = item.price / detailState.wearCount
                            DetailRow(
                                "Cost per wear (estimate)",
                                String.format(Locale.getDefault(), "%.2f (%d wears)", cpw, detailState.wearCount)
                            )
                        }
                    }

                    if (item.styleTags.isNotEmpty() || item.seasonTags.isNotEmpty() || item.collectionTags.isNotEmpty()) {
                        DetailSection("Tags & Collections") {
                            if (item.styleTags.isNotEmpty()) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    item.styleTags.forEach { tag -> TagChip(tag) }
                                }
                            }
                            if (item.seasonTags.isNotEmpty()) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    item.seasonTags.forEach { season -> TagChip(season, isSecondary = true) }
                                }
                            }
                            if (item.collectionTags.isNotEmpty()) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    item.collectionTags.forEach { col -> TagChip(col, isSecondary = true) }
                                }
                            }
                        }
                    }

                    if (detailState.outfitsContainingItem.isNotEmpty()) {
                        DetailSection("Outfits Using This Item") {
                            detailState.outfitsContainingItem.forEach { outfit ->
                                Card(
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(outfit.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text(outfit.occasion.ifBlank { "Outfit" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }

                    if (item.notes.isNotBlank()) {
                        DetailSection("Notes") {
                            Text(item.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    val sdf = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
                    Text(
                        "Added ${sdf.format(Date(item.createdAt))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.6f)
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun DetailSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        content()
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onBackground)
    }
}

@Composable
private fun TagChip(text: String, isSecondary: Boolean = false) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (isSecondary) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.clip(RoundedCornerShape(50))
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = if (isSecondary) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
