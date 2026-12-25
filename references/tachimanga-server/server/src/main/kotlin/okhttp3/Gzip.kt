/*
 * Copyright (C) 2026 Tachimanga
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

package okhttp3

import okhttp3.CompressionInterceptor.DecompressionAlgorithm
import okio.BufferedSource
import okio.GzipSource
import okio.Source

/**
 * Gzip decompression stub for OkHttp API compatibility.
 *
 * On iOS, the native networking stack (URLSession) transparently handles
 * gzip decompression. This implementation is retained solely to satisfy
 * OkHttp's [DecompressionAlgorithm] interface and is not invoked at runtime.
 */
object Gzip : DecompressionAlgorithm {
    override val encoding: String get() = "gzip"

    override fun decompress(compressedSource: BufferedSource): Source = GzipSource(compressedSource)
}
