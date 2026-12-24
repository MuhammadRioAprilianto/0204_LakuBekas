package com.lakubekas.app.core.network

import kotlinx.serialization.Serializable

/**
 * Format respons seragam dari backend (SRS 4.4):
 * `{ "success": true, "message": "...", "data": {...}, "meta": {...}, "errors": {...} }`
 */
@Serializable
data class ApiEnvelope<T>(
    val success: Boolean = false,
    val message: String = "",
    val data: T? = null,
    val meta: PageMeta? = null,
    val errors: Map<String, String>? = null,
)

@Serializable
data class PageMeta(
    val page: Int = 1,
    val limit: Int = 20,
    val total: Int = 0,
)

/** Isi body ketika server mengembalikan status error (4xx/5xx). */
@Serializable
data class ApiErrorBody(
    val success: Boolean = false,
    val message: String = "",
    val errors: Map<String, String>? = null,
)
