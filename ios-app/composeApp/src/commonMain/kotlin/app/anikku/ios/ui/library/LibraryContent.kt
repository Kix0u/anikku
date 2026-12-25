/*
 * Adapted from Anikku (https://github.com/Kix0u/anikku), licensed under Apache-2.0
 * (see LICENSE, NOTICE and docs/LICENCES.md).
 *
 * Sources: app/src/main/java/eu/kanade/presentation/library/components/LibraryContent.kt,
 * LibraryPager.kt, LibraryCompactGrid.kt and LazyLibraryGrid.kt.
 *
 * Modifications for Milestone 1: fake in-memory items, no preference state, no pull
 * refresh, no fast scroller, no orientation-dependent columns, no global search item.
 * Tabs, pager, compact grid and empty state follow the Anikku originals.
 */
package app.anikku.ios.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.anikku.ios.data.FakeCategory
import app.anikku.ios.data.FakeLibrary
import app.anikku.ios.data.FakeLibraryItem
import kotlinx.coroutines.launch

@Composable
fun LibraryContent(
    categories: List<FakeCategory>,
    items: List<FakeLibraryItem>,
    pagerState: PagerState,
    selectedIds: Set<Long>,
    showOnlyUnread: Boolean,
    contentPadding: PaddingValues,
    onToggleSelection: (Long) -> Unit,
    onContinueReading: (FakeLibraryItem) -> Unit,
) {
    val scope = rememberCoroutineScope()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding()),
    ) {
        if (categories.isNotEmpty() && (categories.size > 1 || !categories.first().isSystemCategory)) {
            LibraryTabs(
                categories = categories,
                pagerState = pagerState,
                getItemCountForCategory = { category ->
                    FakeLibrary.itemsForCategory(items, category.id).size
                },
                onTabItemClick = { index ->
                    scope.launch {
                        pagerState.animateScrollToPage(index)
                    }
                },
            )
        }

        HorizontalPager(
            modifier = Modifier.fillMaxSize(),
            state = pagerState,
            verticalAlignment = Alignment.Top,
        ) { page ->
            val category = categories[page]
            val pageItems = FakeLibrary.itemsForCategory(items, category.id).filter { item ->
                !showOnlyUnread || item.manga.unreadCount > 0
            }
            if (pageItems.isEmpty()) {
                EmptyLibraryPage(showOnlyUnread = showOnlyUnread)
            } else {
                LibraryCompactGrid(
                    items = pageItems,
                    selectedIds = selectedIds,
                    bottomPadding = contentPadding.calculateBottomPadding(),
                    onToggleSelection = onToggleSelection,
                    onContinueReading = onContinueReading,
                )
            }
        }
    }
}

@Composable
private fun LibraryCompactGrid(
    items: List<FakeLibraryItem>,
    selectedIds: Set<Long>,
    bottomPadding: Dp,
    onToggleSelection: (Long) -> Unit,
    onContinueReading: (FakeLibraryItem) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 8.dp,
            end = 8.dp,
            top = 8.dp,
            bottom = 8.dp + bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(CommonMangaItemDefaults.GridVerticalSpacer),
        horizontalArrangement = Arrangement.spacedBy(CommonMangaItemDefaults.GridHorizontalSpacer),
    ) {
        items(
            items = items,
            key = { it.manga.id },
            contentType = { "library_compact_grid_item" },
        ) { libraryItem ->
            val manga = libraryItem.manga
            MangaCompactGridItem(
                manga = manga,
                isSelected = manga.id in selectedIds,
                title = manga.title,
                onLongClick = { onToggleSelection(manga.id) },
                onClick = { onToggleSelection(manga.id) },
                coverBadgeStart = {
                    DownloadsBadge(count = manga.downloadCount)
                    UnreadBadge(count = manga.unreadCount)
                },
                coverBadgeEnd = {
                    LanguageBadge(isLocal = false, sourceLanguage = manga.sourceLanguage)
                    SourceBadge(sourceShortName = manga.sourceShortName)
                },
                onClickContinueReading = if (manga.unreadCount > 0) {
                    { onContinueReading(libraryItem) }
                } else {
                    null
                },
            )
        }
    }
}

@Composable
private fun EmptyLibraryPage(showOnlyUnread: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (showOnlyUnread) {
                "Aucun résultat trouvé"
            } else {
                "Aucun manga dans cette catégorie"
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
