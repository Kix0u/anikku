/*
 * Copyright (C) 2026 Tachimanga
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

package okhttp3.brotli

import okhttp3.CompressionInterceptor
import okhttp3.Gzip

/**
 * **iOS note:** On iOS, URLSession natively handles both brotli and gzip decompression.
 * This interceptor is a no-op stub kept only for OkHttp API compatibility and is never
 * registered in the interceptor chain at runtime.
 */
object BrotliInterceptor : CompressionInterceptor(Brotli, Gzip)
