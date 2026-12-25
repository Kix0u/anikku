/*
 * Copyright (C) 2026 Tachimanga
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

package okhttp3.zstd

import com.squareup.zstd.okio.zstdDecompress
import okhttp3.CompressionInterceptor
import okio.BufferedSource
import okio.Source

/**
 * Zstandard decompression stub for OkHttp API compatibility.
 *
 * On iOS, the native networking stack (URLSession) transparently handles
 * zstd decompression. This implementation is retained solely to satisfy
 * [CompressionInterceptor.DecompressionAlgorithm] and is not invoked at runtime.
 */
object Zstd : CompressionInterceptor.DecompressionAlgorithm {
    override val encoding: String get() = "zstd"

    override fun decompress(compressedSource: BufferedSource): Source = compressedSource.zstdDecompress()
}
