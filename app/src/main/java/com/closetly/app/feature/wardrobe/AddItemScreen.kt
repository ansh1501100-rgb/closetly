package com.closetly.app.feature.wardrobe

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.closetly.app.core.util.ImageStorageHelper
import com.closetly.app.data.local.entity.WardrobeItemEntity

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddItemScreen(
    editItemId: Long? = null,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: AddItemViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val existingItem by if (editItemId != null) {
        viewModel.getItemById(editItemId).collectAsState(initial = null)
    } else {
        remember { mutableStateOf(null) }
    }

    var initializedForId by remember { mutableStateOf<Long?>(null) }
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var subcategory by remember { mutableStateOf("") }
    var colour by remember { mutableStateOf("") }
    var pattern by remember { mutableStateOf("") }
    var material by remember { mutableStateOf("") }
    var formality by remember { mutableStateOf("") }
    var warmth by remember { mutableStateOf("Medium") }
    var brand by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var existingImageUri by remember { mutableStateOf("") }
    var pendingNewImageUri by remember { mutableStateOf<Uri?>(null) }
    var isFavourite by remember { mutableStateOf(false) }
    var selectedTags by remember { mutableStateOf(setOf<String>()) }
    var selectedSeasons by remember { mutableStateOf(setOf<String>()) }
    var selectedCollections by remember { mutableStateOf(setOf<String>()) }
    var showCategoryDropdown by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf(false) }
    var categoryError by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    var permissionDeniedMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(permissionDeniedMessage) {
        permissionDeniedMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            permissionDeniedMessage = null
        }
    }

    LaunchedEffect(existingItem) {
        val loaded = existingItem
        if (loaded != null && initializedForId != loaded.id) {
            initializedForId = loaded.id
            name = loaded.name
            category = loaded.category
            subcategory = loaded.subcategory
            colour = loaded.colours.joinToString(", ")
            pattern = loaded.pattern
            material = loaded.material
            formality = loaded.formality
            warmth = loaded.warmth.ifBlank { "Medium" }
            brand = loaded.brand
            priceText = loaded.price?.toString() ?: ""
            notes = loaded.notes
            existingImageUri = loaded.imageUri
            isFavourite = loaded.isFavourite
            selectedTags = loaded.styleTags.toSet()
            selectedSeasons = loaded.seasonTags.toSet()
            selectedCollections = loaded.collectionTags.toSet()
        }
    }

    val categories = listOf(
        "Tops", "Bottoms", "Dresses/One-pieces", "Outerwear",
        "Footwear", "Bags", "Accessories", "Traditional/Occasion", "Other"
    )
    val styleTagOptions = listOf("Casual", "Formal", "Smart Casual", "Sporty", "Minimal", "Streetwear", "Vintage", "Modest", "Creative")
    val seasonOptions = listOf("Spring", "Summer", "Autumn", "Winter", "All Season")
    val collectionOptions = listOf("Work", "College", "Weekend", "Travel", "Festive", "Essentials")
    val warmthOptions = listOf("Light", "Medium", "Warm")

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> if (uri != null) pendingNewImageUri = uri }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && cameraUri != null) {
            pendingNewImageUri = cameraUri
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = ImageStorageHelper.createTempCameraUri(context)
            cameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            permissionDeniedMessage = "Camera permission is needed to take a photo. You can still pick from Gallery or enter details manually."
        }
    }

    val duplicateMatch = viewModel.checkPossibleDuplicate(name, category, editItemId ?: -1L)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (editItemId != null) "Edit Item" else "Add Item",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, "Back")
                    }
                },
                actions = {
                    TextButton(
                        enabled = !isSaving,
                        onClick = {
                            nameError = name.isBlank()
                            categoryError = category.isBlank()
                            if (!nameError && !categoryError) {
                                isSaving = true
                                val parsedColours = colour.split(",")
                                    .map { it.trim() }
                                    .filter { it.isNotBlank() }
                                val base = existingItem
                                val itemToSave = WardrobeItemEntity(
                                    id = base?.id ?: 0L,
                                    name = name.trim(),
                                    category = category,
                                    subcategory = subcategory.trim(),
                                    colours = parsedColours,
                                    pattern = pattern.trim(),
                                    material = material.trim(),
                                    seasonTags = selectedSeasons.toList(),
                                    formality = formality.trim(),
                                    styleTags = selectedTags.toList(),
                                    warmth = warmth,
                                    imageUri = existingImageUri,
                                    condition = base?.condition ?: "Good",
                                    laundryStatus = base?.laundryStatus ?: "Clean",
                                    notes = notes.trim(),
                                    isFavourite = isFavourite,
                                    isArchived = base?.isArchived ?: false,
                                    brand = brand.trim(),
                                    purchaseDate = base?.purchaseDate ?: "",
                                    price = priceText.toDoubleOrNull(),
                                    collectionTags = selectedCollections.toList(),
                                    createdAt = base?.createdAt ?: System.currentTimeMillis()
                                )
                                viewModel.saveItem(itemToSave, pendingNewImageUri) {
                                    isSaving = false
                                    onSaved()
                                }
                            }
                        }
                    ) {
                        Text(if (isSaving) "Saving…" else "Save", fontWeight = FontWeight.SemiBold)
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Image preview + Camera / Gallery buttons
            val displayModel: Any? = pendingNewImageUri ?: existingImageUri.takeIf { it.isNotBlank() }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (displayModel != null) {
                    AsyncImage(
                        model = displayModel,
                        contentDescription = "Item photo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Outlined.Checkroom,
                            null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Add photo or enter details below",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { galleryLauncher.launch("image/*") },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Gallery")
                }
                OutlinedButton(
                    onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.CameraAlt, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Camera")
                }
            }

            if (duplicateMatch != null) {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Info, null, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Possible duplicate: you already have \"${duplicateMatch.name}\" in ${duplicateMatch.category}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; nameError = false },
                label = { Text("Item name *") },
                placeholder = { Text("e.g. Linen Overshirt") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                isError = nameError,
                supportingText = if (nameError) {{ Text("Name is required") }} else null,
                singleLine = true
            )

            ExposedDropdownMenuBox(
                expanded = showCategoryDropdown,
                onExpandedChange = { showCategoryDropdown = it }
            ) {
                OutlinedTextField(
                    value = category,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Category *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(showCategoryDropdown) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    shape = RoundedCornerShape(12.dp),
                    isError = categoryError,
                    supportingText = if (categoryError) {{ Text("Please choose a category") }} else null
                )
                ExposedDropdownMenu(
                    expanded = showCategoryDropdown,
                    onDismissRequest = { showCategoryDropdown = false }
                ) {
                    categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat) },
                            onClick = { category = cat; showCategoryDropdown = false; categoryError = false }
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = colour,
                    onValueChange = { colour = it },
                    label = { Text("Colour(s)") },
                    placeholder = { Text("Ivory, Navy") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                OutlinedTextField(
                    value = pattern,
                    onValueChange = { pattern = it },
                    label = { Text("Pattern") },
                    placeholder = { Text("Solid, Striped") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = material,
                    onValueChange = { material = it },
                    label = { Text("Material") },
                    placeholder = { Text("Cotton, Linen") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                OutlinedTextField(
                    value = formality,
                    onValueChange = { formality = it },
                    label = { Text("Formality") },
                    placeholder = { Text("Casual / Formal") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
            }

            Text("Warmth", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                warmthOptions.forEach { w ->
                    FilterChip(
                        selected = warmth == w,
                        onClick = { warmth = w },
                        label = { Text(w) }
                    )
                }
            }

            Text("Style Tags", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                styleTagOptions.forEach { tag ->
                    FilterChip(
                        selected = tag in selectedTags,
                        onClick = {
                            selectedTags = if (tag in selectedTags) selectedTags - tag else selectedTags + tag
                        },
                        label = { Text(tag) }
                    )
                }
            }

            Text("Season", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                seasonOptions.forEach { season ->
                    FilterChip(
                        selected = season in selectedSeasons,
                        onClick = {
                            selectedSeasons = if (season in selectedSeasons) selectedSeasons - season else selectedSeasons + season
                        },
                        label = { Text(season) }
                    )
                }
            }

            Text("Collections", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                collectionOptions.forEach { col ->
                    FilterChip(
                        selected = col in selectedCollections,
                        onClick = {
                            selectedCollections = if (col in selectedCollections) selectedCollections - col else selectedCollections + col
                        },
                        label = { Text(col) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text("Brand (optional)") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Price (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (fit, comfort, care)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                minLines = 2,
                maxLines = 4
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Add to Favourites", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = isFavourite, onCheckedChange = { isFavourite = it })
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
