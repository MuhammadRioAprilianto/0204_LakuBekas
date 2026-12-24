package com.lakubekas.app.core.util

import com.lakubekas.app.BuildConfig

/**
 * Server menyimpan path gambar relatif (misalnya /uploads/products/abc.jpg).
 * Path tersebut digabung dengan alamat server dari BuildConfig agar sama di emulator maupun HP fisik.
 */
object ImageUrl {

    /** "http://10.0.2.2:3000/api/v1/" -> "http://10.0.2.2:3000" */
    private val origin: String = BuildConfig.API_BASE_URL
        .substringBefore("/api/")
        .trimEnd('/')

    fun resolve(path: String?): String? = when {
        path.isNullOrBlank() -> null
        path.startsWith("http://") || path.startsWith("https://") -> path
        else -> origin + (if (path.startsWith("/")) path else "/$path")
    }
}
