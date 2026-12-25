package suwayomi.tachidesk.manga.impl

/*
 * Copyright (C) 2026 Tachimanga
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

import mu.KotlinLogging
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction
import org.tachiyomi.Profiler
import suwayomi.tachidesk.manga.impl.util.source.GetCatalogueSource
import suwayomi.tachidesk.manga.impl.util.source.GetCatalogueSource.getCatalogueSourceOrNull
import suwayomi.tachidesk.manga.impl.util.source.GetCatalogueSource.getCatalogueSourceOrStub
import suwayomi.tachidesk.manga.model.dataclass.MangaWithChapterListDataClass
import suwayomi.tachidesk.manga.model.table.*

object MangaWithChapterList {
    private val logger = KotlinLogging.logger {}

    suspend fun get(
        mangaId: Int,
        onlineFetchManga: Boolean = false,
        onlineFetchChapter: Boolean = false,
    ): MangaWithChapterListDataClass {
        logger.info { "MangaWithChapterList.get mangaId:$mangaId, onlineFetchManga=$onlineFetchManga onlineFetchChapter=$onlineFetchChapter" }
        val mangaEntry = transaction { MangaTable.select { MangaTable.id eq mangaId }.first() }
        val initialized = mangaEntry[MangaTable.initialized]
        val dbChapters = transaction {
            ChapterTable.select { ChapterTable.manga eq mangaId }
                .orderBy(ChapterTable.sourceOrder to SortOrder.DESC)
                .toList()
        }
        Profiler.split("after query from db")

        val needFetchManga = onlineFetchManga || !initialized
        val needFetchChapter = onlineFetchChapter || dbChapters.isEmpty()

        if (!needFetchManga && !needFetchChapter) {
            val source = getCatalogueSourceOrNull(mangaEntry[MangaTable.sourceReference])
            val meta = if (source != null) {
                GetCatalogueSource.getCatalogueSourceMeta(source)
            } else {
                null
            }
            val mangaData = Manga.buildMangaData(mangaId, mangaEntry, meta)
            val chapterList = Chapter.buildChapterList(mangaId, dbChapters)
            return MangaWithChapterListDataClass(mangaData, chapterList)
        }

        val source = getCatalogueSourceOrStub(mangaEntry[MangaTable.sourceReference])
        val meta = GetCatalogueSource.getCatalogueSourceMeta(source)
        // Tachiyomi: val networkManga = state.source.getMangaDetails(state.manga.toSManga())
        val sManga = MangaTable.toSManga(mangaEntry)
        val sChapters = dbChapters.map { ChapterTable.toSChapter(it) }

        val update = source.getMangaUpdate(
            sManga, sChapters,
            fetchDetails = needFetchManga,
            fetchChapters = needFetchChapter,
        )
        Profiler.split("after getMangaUpdate")

        val mangaData = Manga.processFetchedManga(mangaId, mangaEntry, source, update.manga, meta)
        val chapterList = if (needFetchChapter) {
            Chapter.processFetchedChapters(mangaId, sManga, source, update.chapters, dbChapters)
        } else {
            Chapter.buildChapterList(mangaId, dbChapters)
        }
        return MangaWithChapterListDataClass(mangaData, chapterList)
    }
}
