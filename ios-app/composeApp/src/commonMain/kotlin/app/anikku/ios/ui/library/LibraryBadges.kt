/*
 * Adapted from Anikku (https://github.com/Kix0u/anikku), licensed under Apache-2.0
 * (see LICENSE, NOTICE and docs/LICENCES.md).
 *
 * Source: app/src/main/java/eu/kanade/presentation/library/components/LibraryBadges.kt
 *
 * Modifications for Milestone 1: text language badge (no drawable flag/globe resource)
 * and a fake source badge showing the source short name instead of a fetched icon.
 */
package app.anikku.ios.ui.library

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import app.anikku.ios.ui.components.Badge

@Composable
internal fun DownloadsBadge(count: Long) {
    if (count > 0) {
        Badge(
            text = "$count",
            color = MaterialTheme.colorScheme.tertiary,
            textColor = MaterialTheme.colorScheme.onTertiary,
        )
    }
}

@Composable
internal fun UnreadBadge(count: Long) {
    if (count > 0) {
        Badge(text = "$count")
    }
}

@Composable
internal fun LanguageBadge(
    isLocal: Boolean,
    sourceLanguage: String,
) {
    if (!isLocal && sourceLanguage.isNotEmpty()) {
        Badge(
            text = sourceLanguage.uppercase(),
            color = MaterialTheme.colorScheme.tertiary,
            textColor = MaterialTheme.colorScheme.onTertiary,
        )
    }
}

@Composable
internal fun SourceBadge(sourceShortName: String) {
    if (sourceShortName.isNotEmpty()) {
        Badge(
            text = sourceShortName,
            color = MaterialTheme.colorScheme.tertiary,
            textColor = MaterialTheme.colorScheme.onTertiary,
        )
    }
}
