/*
 * Adapted from Anikku (https://github.com/Kix0u/anikku), licensed under Apache-2.0
 * (see LICENSE, NOTICE and docs/LICENCES.md).
 *
 * Source: app/src/main/java/eu/kanade/presentation/library/components/LibraryToolbar.kt
 *
 * Modifications for Milestone 1: Material 3 TopAppBar replaces Anikku's AppBar/
 * SearchToolbar, overflow actions that need navigation/sync/cache are omitted, selection
 * actions use compact text buttons instead of Material Icons Extended vectors.
 */
package app.anikku.ios.ui.library

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.anikku.ios.ui.components.CloseGlyph
import app.anikku.ios.ui.components.FilterGlyph
import app.anikku.ios.ui.components.Pill
import app.anikku.ios.ui.theme.active

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryToolbar(
    title: LibraryToolbarTitle,
    hasActiveFilters: Boolean,
    onToggleFilter: () -> Unit,
) {
    val pillAlpha = if (isSystemInDarkTheme()) 0.12f else 0.08f
    val filterTint = if (hasActiveFilters) {
        MaterialTheme.colorScheme.active
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title.text,
                    maxLines = 1,
                    modifier = Modifier.weight(1f, fill = false),
                    overflow = TextOverflow.Ellipsis,
                )
                if (title.numberOfManga != null) {
                    Spacer(Modifier.width(8.dp))
                    Pill(
                        text = "${title.numberOfManga}",
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = pillAlpha),
                        fontSize = 14.sp,
                    )
                }
            }
        },
        actions = {
            IconButton(onClick = onToggleFilter) {
                FilterGlyph(tint = filterTint)
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
            actionIconContentColor = MaterialTheme.colorScheme.onSurface,
        ),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibrarySelectionToolbar(
    selectedCount: Int,
    onClearSelection: () -> Unit,
    onSelectAll: () -> Unit,
    onInvertSelection: () -> Unit,
) {
    TopAppBar(
        title = { Text(text = "$selectedCount") },
        navigationIcon = {
            IconButton(onClick = onClearSelection) {
                CloseGlyph(tint = MaterialTheme.colorScheme.onSurface)
            }
        },
        actions = {
            // Compact labels: full Anikku labels are "Tout sélectionner" and
            // "Inverser la sélection" (MR.strings.action_select_all / action_select_inverse).
            TextButton(onClick = onSelectAll) { Text(text = "Tout") }
            TextButton(onClick = onInvertSelection) { Text(text = "Inverser") }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
            actionIconContentColor = MaterialTheme.colorScheme.onSurface,
        ),
    )
}

@Immutable
data class LibraryToolbarTitle(
    val text: String,
    val numberOfManga: Int? = null,
)
