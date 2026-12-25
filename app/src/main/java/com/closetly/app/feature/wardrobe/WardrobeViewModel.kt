package com.closetly.app.feature.wardrobe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.closetly.app.data.local.dao.WardrobeItemDao
import com.closetly.app.data.local.entity.WardrobeItemEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class WardrobeSort(val label: String) {
    NEWEST("Newest"),
    NAME_ASC("Name A–Z"),
    CATEGORY("Category")
}

data class WardrobeUiState(
    val items: List<WardrobeItemEntity> = emptyList(),
    val isLoading: Boolean = false,
    val searchQuery: String = "",
    val selectedCategory: String = "All",
    val favouritesOnly: Boolean = false,
    val showArchived: Boolean = false,
    val sortBy: WardrobeSort = WardrobeSort.NEWEST,
    val isGridView: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class WardrobeViewModel @Inject constructor(
    private val wardrobeDao: WardrobeItemDao
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedCategory = MutableStateFlow("All")
    private val favouritesOnly = MutableStateFlow(false)
    private val showArchived = MutableStateFlow(false)
    private val sortBy = MutableStateFlow(WardrobeSort.NEWEST)
    private val isGridView = MutableStateFlow(true)

    val categories = listOf(
        "All", "Tops", "Bottoms", "Dresses/One-pieces",
        "Outerwear", "Footwear", "Bags", "Accessories",
        "Traditional/Occasion", "Other"
    )

    private data class FilterParams(
        val query: String,
        val category: String,
        val favOnly: Boolean,
        val archived: Boolean,
        val sort: WardrobeSort,
        val grid: Boolean
    )

    private val filterFlow = combine(
        searchQuery,
        selectedCategory,
        favouritesOnly,
        showArchived,
        sortBy
    ) { query, category, favOnly, archived, sort ->
        FilterParams(query, category, favOnly, archived, sort, true)
    }.combine(isGridView) { params, grid ->
        params.copy(grid = grid)
    }

    val uiState: StateFlow<WardrobeUiState> = filterFlow.flatMapLatest { params ->
        val baseFlow = if (params.archived) {
            wardrobeDao.getArchivedItems()
        } else {
            wardrobeDao.getAllItems()
        }
        baseFlow.map { items ->
            val filtered = items.filter { item ->
                val matchesQuery = params.query.isBlank() ||
                    item.name.contains(params.query, ignoreCase = true) ||
                    item.category.contains(params.query, ignoreCase = true) ||
                    item.brand.contains(params.query, ignoreCase = true) ||
                    item.colours.any { it.contains(params.query, ignoreCase = true) } ||
                    item.styleTags.any { it.contains(params.query, ignoreCase = true) }
                val matchesCat = params.category == "All" || item.category == params.category
                val matchesFav = !params.favOnly || item.isFavourite
                matchesQuery && matchesCat && matchesFav
            }
            val sorted = when (params.sort) {
                WardrobeSort.NEWEST -> filtered.sortedByDescending { it.createdAt }
                WardrobeSort.NAME_ASC -> filtered.sortedBy { it.name.lowercase() }
                WardrobeSort.CATEGORY -> filtered.sortedBy { it.category }
            }
            WardrobeUiState(
                items = sorted,
                searchQuery = params.query,
                selectedCategory = params.category,
                favouritesOnly = params.favOnly,
                showArchived = params.archived,
                sortBy = params.sort,
                isGridView = params.grid,
                isLoading = false
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WardrobeUiState(isLoading = true))

    fun onSearchQueryChange(query: String) { searchQuery.value = query }
    fun onCategorySelect(category: String) { selectedCategory.value = category }
    fun toggleFavouritesOnly() { favouritesOnly.value = !favouritesOnly.value }
    fun toggleShowArchived() { showArchived.value = !showArchived.value }
    fun onSortChange(sort: WardrobeSort) { sortBy.value = sort }
    fun toggleGridView() { isGridView.value = !isGridView.value }

    fun toggleFavourite(item: WardrobeItemEntity) {
        viewModelScope.launch {
            wardrobeDao.updateItem(item.copy(isFavourite = !item.isFavourite, updatedAt = System.currentTimeMillis()))
        }
    }

    fun unarchiveItem(item: WardrobeItemEntity) {
        viewModelScope.launch {
            wardrobeDao.unarchiveItem(item.id)
        }
    }
}
