/*
 * Adapted from Anikku (https://github.com/Kix0u/anikku), licensed under Apache-2.0
 * (see LICENSE, NOTICE and docs/LICENCES.md).
 *
 * Sources: domain/src/main/java/tachiyomi/domain/manga/model/Manga.kt,
 * domain/src/main/java/tachiyomi/domain/library/model/LibraryManga.kt,
 * domain/src/main/java/tachiyomi/domain/category/model/Category.kt.
 *
 * Modifications for Milestone 1: in-memory fake library, no database, no Android APIs,
 * original placeholder titles and local gradient colors for covers.
 */
package app.anikku.ios.data

data class FakeCategory(
    val id: Long,
    val name: String,
    val isSystemCategory: Boolean = false,
) {
    /** Mirrors Anikku's CategoryExtensions.visualName. */
    val displayName: String
        get() = if (isSystemCategory) "Par défaut" else name
}

data class FakeManga(
    val id: Long,
    val title: String,
    val sourceName: String,
    val sourceShortName: String,
    val sourceLanguage: String,
    val unreadCount: Long,
    val downloadCount: Long,
    val coverStartColor: Long,
    val coverEndColor: Long,
    val coverInitials: String,
)

data class FakeLibraryItem(
    val manga: FakeManga,
    val categoryIds: Set<Long>,
)

object FakeLibrary {
    const val DEFAULT_CATEGORY_ID = 0L

    val categories = listOf(
        FakeCategory(id = DEFAULT_CATEGORY_ID, name = "Par défaut", isSystemCategory = true),
        FakeCategory(id = 1L, name = "En cours"),
        FakeCategory(id = 2L, name = "À voir"),
        FakeCategory(id = 3L, name = "Terminés"),
    )

    val initialItems: List<FakeLibraryItem> = listOf(
        FakeLibraryItem(
            manga = FakeManga(
                id = 1L,
                title = "L'Aube des Cerisiers",
                sourceName = "MangaDex",
                sourceShortName = "MD",
                sourceLanguage = "FR",
                unreadCount = 3,
                downloadCount = 2,
                coverStartColor = 0xFF1F6F5C,
                coverEndColor = 0xFF58B09C,
                coverInitials = "AC",
            ),
            categoryIds = setOf(1L, 2L),
        ),
        FakeLibraryItem(
            manga = FakeManga(
                id = 2L,
                title = "Mémoires d'Ether",
                sourceName = "Scan VF",
                sourceShortName = "SVF",
                sourceLanguage = "FR",
                unreadCount = 12,
                downloadCount = 0,
                coverStartColor = 0xFF4A3A8A,
                coverEndColor = 0xFF9C6ADE,
                coverInitials = "ME",
            ),
            categoryIds = setOf(1L),
        ),
        FakeLibraryItem(
            manga = FakeManga(
                id = 3L,
                title = "Le Dernier Samouraï",
                sourceName = "JapScan",
                sourceShortName = "JS",
                sourceLanguage = "FR",
                unreadCount = 0,
                downloadCount = 5,
                coverStartColor = 0xFF8C2F2F,
                coverEndColor = 0xFFE07A3F,
                coverInitials = "DS",
            ),
            categoryIds = setOf(2L),
        ),
        FakeLibraryItem(
            manga = FakeManga(
                id = 4L,
                title = "Chroniques de Kira",
                sourceName = "MangaDex",
                sourceShortName = "MD",
                sourceLanguage = "FR",
                unreadCount = 1,
                downloadCount = 0,
                coverStartColor = 0xFF1F4E79,
                coverEndColor = 0xFF52A8D9,
                coverInitials = "CK",
            ),
            categoryIds = setOf(1L, 2L),
        ),
        FakeLibraryItem(
            manga = FakeManga(
                id = 5L,
                title = "Sous la Pluie de Juin",
                sourceName = "Scan VF",
                sourceShortName = "SVF",
                sourceLanguage = "FR",
                unreadCount = 24,
                downloadCount = 0,
                coverStartColor = 0xFF7A2E5C,
                coverEndColor = 0xFFE07AA8,
                coverInitials = "PJ",
            ),
            categoryIds = setOf(2L),
        ),
        FakeLibraryItem(
            manga = FakeManga(
                id = 6L,
                title = "L'Éclat des Étoiles",
                sourceName = "MANGA Plus",
                sourceShortName = "MP",
                sourceLanguage = "EN",
                unreadCount = 0,
                downloadCount = 1,
                coverStartColor = 0xFF1D3557,
                coverEndColor = 0xFF6FA8DC,
                coverInitials = "EE",
            ),
            categoryIds = setOf(1L),
        ),
        FakeLibraryItem(
            manga = FakeManga(
                id = 7L,
                title = "Ronin des Brumes",
                sourceName = "JapScan",
                sourceShortName = "JS",
                sourceLanguage = "FR",
                unreadCount = 7,
                downloadCount = 3,
                coverStartColor = 0xFF5B3A29,
                coverEndColor = 0xFFC89B4B,
                coverInitials = "RB",
            ),
            categoryIds = setOf(1L),
        ),
        FakeLibraryItem(
            manga = FakeManga(
                id = 8L,
                title = "Le Jardin des Murmures",
                sourceName = "MangaDex",
                sourceShortName = "MD",
                sourceLanguage = "FR",
                unreadCount = 5,
                downloadCount = 0,
                coverStartColor = 0xFF2D6A4F,
                coverEndColor = 0xFF95D5B2,
                coverInitials = "JM",
            ),
            categoryIds = setOf(2L),
        ),
        FakeLibraryItem(
            manga = FakeManga(
                id = 9L,
                title = "Les Lames du Crépuscule",
                sourceName = "Scan VF",
                sourceShortName = "SVF",
                sourceLanguage = "FR",
                unreadCount = 0,
                downloadCount = 0,
                coverStartColor = 0xFF2B2D42,
                coverEndColor = 0xFFD90429,
                coverInitials = "LC",
            ),
            categoryIds = setOf(3L),
        ),
        FakeLibraryItem(
            manga = FakeManga(
                id = 10L,
                title = "Voyage au Bout du Ciel",
                sourceName = "MangaDex",
                sourceShortName = "MD",
                sourceLanguage = "FR",
                unreadCount = 2,
                downloadCount = 0,
                coverStartColor = 0xFF006D77,
                coverEndColor = 0xFF83C5BE,
                coverInitials = "VC",
            ),
            categoryIds = setOf(1L),
        ),
        FakeLibraryItem(
            manga = FakeManga(
                id = 11L,
                title = "Le Chant des Vagues",
                sourceName = "MANGA Plus",
                sourceShortName = "MP",
                sourceLanguage = "EN",
                unreadCount = 0,
                downloadCount = 0,
                coverStartColor = 0xFF023E8A,
                coverEndColor = 0xFF48CAE4,
                coverInitials = "CV",
            ),
            categoryIds = setOf(3L),
        ),
        FakeLibraryItem(
            manga = FakeManga(
                id = 12L,
                title = "La Cité des Masques",
                sourceName = "MangaDex",
                sourceShortName = "MD",
                sourceLanguage = "JP",
                unreadCount = 9,
                downloadCount = 0,
                coverStartColor = 0xFF5A189A,
                coverEndColor = 0xFFE0AAFF,
                coverInitials = "CM",
            ),
            categoryIds = setOf(2L),
        ),
    )

    fun itemsForCategory(items: List<FakeLibraryItem>, categoryId: Long): List<FakeLibraryItem> =
        if (categoryId == DEFAULT_CATEGORY_ID) {
            items
        } else {
            items.filter { categoryId in it.categoryIds }
        }
}
