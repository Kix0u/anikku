/*
 * Copyright (C) 2026 Tachimanga
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

package okhttp3.brotli

import okhttp3.CompressionInterceptor
import okio.BufferedSource
import okio.Source

/**
 * Brotli decompression stub for OkHttp API compatibility.
 *
 * On iOS, the native networking stack (URLSession) transparently handles
 * brotli decompression. This implementation is retained solely to satisfy
 * [CompressionInterceptor.DecompressionAlgorithm] and is not invoked at runtime.
 */
object Brotli : CompressionInterceptor.DecompressionAlgorithm {
    override val encoding: String get() = "br"

    override fun decompress(compressedSource: BufferedSource): Source = compressedSource
}
