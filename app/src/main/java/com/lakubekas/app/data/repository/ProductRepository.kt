package com.lakubekas.app.data.repository

import android.content.Context
import android.net.Uri
import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.core.network.Page
import com.lakubekas.app.core.network.apiCall
import com.lakubekas.app.core.network.apiCallNoData
import com.lakubekas.app.core.network.apiCallPaged
import com.lakubekas.app.data.model.ArchiveRequest
import com.lakubekas.app.data.model.ProductDetail
import com.lakubekas.app.data.model.ProductFilter
import com.lakubekas.app.data.model.ProductSummary
import com.lakubekas.app.data.remote.ProductApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive

/** Data isian formulir iklan (REQ-PRD-01). */
data class ProductInput(
    val title: String,
    val categoryId: Int,
    val condition: String,
    val price: Long,
    val isNegotiable: Boolean,
    val description: String,
    val cityName: String,
)

/** Foto di formulir iklan: foto lama dari server atau foto baru dari galeri/kamera/draf. */
sealed interface FormPhoto {
    data class Remote(val id: Int, val url: String) : FormPhoto
    data class Local(val uri: String) : FormPhoto
}

/** Sumber data barang/iklan (SRS 3.5, 3.6). */
class ProductRepository(
    private val api: ProductApi,
    private val context: Context,
    private val json: Json,
) {
    suspend fun search(
        filter: ProductFilter,
        page: Int,
        sellerId: Int? = null,
        limit: Int = PAGE_SIZE,
    ): ApiResult<Page<ProductSummary>> = apiCallPaged(json) {
        api.search(
            queryOf(
                "q" to filter.query,
                "category_id" to filter.categoryId,
                "condition" to filter.conditions.joinToString(","),
                "negotiable" to if (filter.negotiableOnly) 1 else null,
                "min_price" to filter.minPrice,
                "max_price" to filter.maxPrice,
                "sort" to filter.sort,
                "seller_id" to sellerId,
                "page" to page,
                "limit" to limit,
            )
        )
    }

    /** "Barang Saya" (REQ-PRD-03, REQ-PRD-07). */
    suspend fun mine(status: String?, query: String, page: Int): ApiResult<Page<ProductSummary>> =
        apiCallPaged(json) { api.mine(queryOf("status" to status, "q" to query, "page" to page, "limit" to PAGE_SIZE)) }

    suspend fun detail(id: Int): ApiResult<ProductDetail> = apiCall(json) { api.detail(id) }

    /** Pasang iklan: foto dikompresi lalu dikirim multipart (REQ-PRD-01, REQ-PRD-02). */
    suspend fun create(input: ProductInput, photos: List<FormPhoto>): ApiResult<ProductDetail> {
        val locals = photos.filterIsInstance<FormPhoto.Local>().map { Uri.parse(it.uri) }
        return withCompressedImages(context, locals) { files ->
            apiCall(json) { api.create(fields(input), files.map { it.toImagePart("images") }) }
        }
    }

    /**
     * Ubah iklan termasuk menambah, menghapus, dan mengurutkan foto (REQ-PRD-04).
     * Urutan akhir dikirim sebagai imageOrder: "id:<id foto lama>" atau "new:<indeks file baru>".
     */
    suspend fun update(id: Int, input: ProductInput, photos: List<FormPhoto>): ApiResult<ProductDetail> {
        val locals = photos.filterIsInstance<FormPhoto.Local>()
        var newIndex = 0
        val order = JsonArray(
            photos.map { photo ->
                when (photo) {
                    is FormPhoto.Remote -> JsonPrimitive("id:${photo.id}")
                    is FormPhoto.Local -> JsonPrimitive("new:${newIndex++}")
                }
            }
        )
        return withCompressedImages(context, locals.map { Uri.parse(it.uri) }) { files ->
            val fields = fields(input) + ("imageOrder" to order.toString().toTextBody())
            apiCall(json) { api.update(id, fields, files.map { it.toImagePart("images") }) }
        }
    }

    /** Arsipkan atau aktifkan kembali (REQ-PRD-05). */
    suspend fun setArchived(id: Int, archived: Boolean): ApiResult<ProductDetail> =
        apiCall(json) { api.archive(id, ArchiveRequest(archived)) }

    /** Hapus iklan (soft delete, REQ-PRD-06). */
    suspend fun delete(id: Int): ApiResult<Unit> = apiCallNoData(json) { api.delete(id) }

    private fun fields(input: ProductInput) = mapOf(
        "title" to input.title.trim().toTextBody(),
        "categoryId" to input.categoryId.toString().toTextBody(),
        "condition" to input.condition.toTextBody(),
        "price" to input.price.toString().toTextBody(),
        "isNegotiable" to input.isNegotiable.toString().toTextBody(),
        "description" to input.description.trim().toTextBody(),
        "cityName" to input.cityName.trim().toTextBody(),
    )
}
