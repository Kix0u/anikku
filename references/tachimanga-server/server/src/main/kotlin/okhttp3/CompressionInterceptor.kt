/*
 * Copyright (C) 2026 Tachimanga
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

package okhttp3

import okio.BufferedSource
import okio.Source

/**
 * **iOS note:** On iOS, URLSession natively supports gzip, brotli, and zstd
 * decompression. This interceptor is a no-op stub kept only for OkHttp API
 * compatibility and is never registered in the interceptor chain at runtime.
 */
open class CompressionInterceptor(
    vararg val algorithms: DecompressionAlgorithm,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response =
        chain.proceed(chain.request())

    /**
     * A decompression algorithm such as Gzip. Must provide the Accept-Encoding value and decompress a Source.
     */
    interface DecompressionAlgorithm {
        val encoding: String

        fun decompress(compressedSource: BufferedSource): Source
    }
}
