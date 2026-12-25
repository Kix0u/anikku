/*
 * Adapted from Anikku (https://github.com/Kix0u/anikku), licensed under Apache-2.0
 * (see LICENSE, NOTICE and docs/LICENCES.md).
 *
 * Source: app/src/main/java/eu/kanade/presentation/library/components/LibraryTabs.kt
 *
 * Modifications for Milestone 1: fake category model, local TabText/Pill without
 * moko-resources strings.
 */
package app.anikku.ios.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import app.anikku.ios.data.FakeCategory
import app.anikku.ios.ui.components.Pill

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryTabs(
    categories: List<FakeCategory>,
    pagerState: PagerState,
    getItemCountForCategory: (FakeCategory) -> Int?,
    onTabItemClick: (Int) -> Unit,
) {
    val currentPageIndex = pagerState.currentPage.coerceAtMost(categories.lastIndex)
    Column(modifier = Modifier.zIndex(2f).background(MaterialTheme.colorScheme.background)) {
        PrimaryScrollableTabRow(
            selectedTabIndex = currentPageIndex,
            edgePadding = 0.dp,
            divider = {},
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            categories.forEachIndexed { index, category ->
                Tab(
                    selected = currentPageIndex == index,
                    onClick = { onTabItemClick(index) },
                    text = {
                        TabText(
                            text = category.displayName,
                            badgeCount = getItemCountForCategory(category),
                        )
                    },
                    unselectedContentColor = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        HorizontalDivider()
    }
}

@Composable
private fun TabText(
    text: String,
    badgeCount: Int?,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = text, maxLines = 1)
        if (badgeCount != null && badgeCount > 0) {
            Spacer(Modifier.width(6.dp))
            Pill(
                text = "$badgeCount",
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                fontSize = 11.sp,
            )
        }
    }
}
