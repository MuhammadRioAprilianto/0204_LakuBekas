package com.lakubekas.app.data.local

import android.content.Context
import com.lakubekas.app.R
import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.core.util.Formatters
import com.lakubekas.app.core.util.UiText
import com.lakubekas.app.data.model.Region
import com.lakubekas.app.data.remote.WilayahApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Data provinsi dan kabupaten/kota dari Public API Wilayah Indonesia.
 * REQ-FILE-07: respons disimpan sebagai file JSON di filesDir/cache/ dan dibaca
 * sebagai cadangan bila API tidak dapat diakses. Operasi file di Dispatchers.IO (REQ-FILE-08).
 */
class WilayahRepository(
    private val api: WilayahApi,
    context: Context,
    private val json: Json,
) {
    private val cacheDir = File(context.filesDir, "cache")
    private val serializer = ListSerializer(Region.serializer())

    suspend fun provinces(): ApiResult<List<Region>> = load("provinces.json") { api.provinces() }

    suspend fun regencies(provinceId: String): ApiResult<List<Region>> =
        load("regencies_$provinceId.json") { api.regencies(provinceId) }

    private suspend fun load(fileName: String, fetch: suspend () -> List<Region>): ApiResult<List<Region>> {
        val file = File(cacheDir, fileName)
        val fresh = try {
            fetch()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null // API tidak dapat diakses: pakai cache
        }

        if (!fresh.isNullOrEmpty()) {
            val formatted = fresh.map { Region(it.id, Formatters.regionName(it.name)) }
            withContext(Dispatchers.IO) {
                runCatching {
                    cacheDir.mkdirs()
                    file.writeText(json.encodeToString(serializer, formatted))
                }
            }
            return ApiResult.Success(formatted)
        }

        val cached = withContext(Dispatchers.IO) {
            runCatching { json.decodeFromString(serializer, file.readText()) }.getOrNull()
        }
        return if (!cached.isNullOrEmpty()) {
            ApiResult.Success(cached, MESSAGE_FROM_CACHE)
        } else {
            ApiResult.Error(UiText.Res(R.string.error_region_unavailable))
        }
    }

    companion object {
        /** Penanda bahwa data berasal dari cache lokal (ditampilkan sebagai info di formulir). */
        const val MESSAGE_FROM_CACHE = "cache"
    }
}
