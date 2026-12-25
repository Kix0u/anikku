/*
 * Adapted from Anikku (https://github.com/Kix0u/anikku), licensed under Apache-2.0
 * (see LICENSE, NOTICE and docs/LICENCES.md).
 *
 * Sources: LibraryTab.kt and LibraryScreenModel.kt (toolbar title, selection and
 * current-category behaviour).
 *
 * Modifications for Milestone 1: fake repository in memory, no Voyager navigation,
 * no library updates/filters dialog/search/sync. Tapping a cover toggles selection
 * because the manga details screen does not exist yet; the filter button toggles
 * an "unread only" filter; the continue-reading button marks the fake entry as read.
 */
package app.anikku.ios.ui.library

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.anikku.ios.data.FakeCategory
import app.anikku.ios.data.FakeLibrary
import app.anikku.ios.data.FakeLibraryItem

@Composable
fun LibraryScreen() {
    val categories = FakeLibrary.categories
    var items by remember { mutableStateOf(FakeLibrary.initialItems) }
    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
    var showOnlyUnread by remember { mutableStateOf(false) }
    val pagerState = rememberPagerState(initialPage = 0) { categories.size }

    fun visibleItems(category: FakeCategory?): List<FakeLibraryItem> {
        val resolved = category ?: return emptyList()
        val categoryItems = FakeLibrary.itemsForCategory(items, resolved.id)
        return if (showOnlyUnread) {
            categoryItems.filter { it.manga.unreadCount > 0 }
        } else {
            categoryItems
        }
    }

    val currentCategory = categories.getOrNull(pagerState.currentPage.coerceIn(0, categories.lastIndex))
    val visibleIds = visibleItems(currentCategory).map { it.manga.id }.toSet()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            if (selectedIds.isNotEmpty()) {
                LibrarySelectionToolbar(
                    selectedCount = selectedIds.size,
                    onClearSelection = { selectedIds = emptySet() },
                    onSelectAll = { selectedIds = selectedIds + visibleIds },
                    onInvertSelection = {
                        selectedIds = (selectedIds - visibleIds) + (visibleIds - selectedIds)
                    },
                )
            } else {
                LibraryToolbar(
                    // With category tabs shown, Anikku's toolbar shows the whole library count.
                    title = LibraryToolbarTitle(text = "Bibliothèque", numberOfManga = items.size),
                    hasActiveFilters = showOnlyUnread,
                    onToggleFilter = { showOnlyUnread = !showOnlyUnread },
                )
            }
        },
    ) { innerPadding ->
        LibraryContent(
            categories = categories,
            items = items,
            pagerState = pagerState,
            selectedIds = selectedIds,
            showOnlyUnread = showOnlyUnread,
            contentPadding = innerPadding,
            onToggleSelection = { mangaId ->
                selectedIds = if (mangaId in selectedIds) {
                    selectedIds - mangaId
                } else {
                    selectedIds + mangaId
                }
            },
            onContinueReading = { libraryItem ->
                items = items.map { item ->
                    if (item.manga.id == libraryItem.manga.id) {
                        item.copy(manga = item.manga.copy(unreadCount = 0))
                    } else {
                        item
                    }
                }
            },
        )
    }
}
