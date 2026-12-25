package com.lakubekas.app.data.repository

import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.core.network.Page
import com.lakubekas.app.core.network.apiCall
import com.lakubekas.app.core.network.apiCallNoData
import com.lakubekas.app.core.network.apiCallPaged
import com.lakubekas.app.data.model.Address
import com.lakubekas.app.data.model.AddressRequest
import com.lakubekas.app.data.model.Category
import com.lakubekas.app.data.model.CategoryRequest
import com.lakubekas.app.data.model.Favorite
import com.lakubekas.app.data.model.FavoriteRequest
import com.lakubekas.app.data.model.NoteRequest
import com.lakubekas.app.data.remote.AddressApi
import com.lakubekas.app.data.remote.CategoryApi
import com.lakubekas.app.data.remote.FavoriteApi
import kotlinx.serialization.json.Json

/** CRUDS alamat (REQ-PRF-03..07). */
class AddressRepository(private val api: AddressApi, private val json: Json) {
    suspend fun list(query: String = ""): ApiResult<List<Address>> =
        apiCall(json) { api.list(query.trim().ifEmpty { null }) }

    suspend fun detail(id: Int): ApiResult<Address> = apiCall(json) { api.detail(id) }

    suspend fun save(id: Int?, request: AddressRequest): ApiResult<Address> =
        if (id == null) apiCall(json) { api.create(request) } else apiCall(json) { api.update(id, request) }

    suspend fun delete(id: Int): ApiResult<Unit> = apiCallNoData(json) { api.delete(id) }
}

/** CRUDS kategori (REQ-CAT-01..05). Admin melihat kategori nonaktif juga. */
class CategoryRepository(private val api: CategoryApi, private val json: Json) {
    suspend fun list(query: String = ""): ApiResult<List<Category>> =
        apiCall(json) { api.list(query.trim().ifEmpty { null }) }

    suspend fun detail(id: Int): ApiResult<Category> = apiCall(json) { api.detail(id) }

    suspend fun save(id: Int?, request: CategoryRequest): ApiResult<Category> =
        if (id == null) apiCall(json) { api.create(request) } else apiCall(json) { api.update(id, request) }

    suspend fun delete(id: Int): ApiResult<Unit> = apiCallNoData(json) { api.delete(id) }
}

/** CRUDS favorit (REQ-FAV-01..05). */
class FavoriteRepository(private val api: FavoriteApi, private val json: Json) {
    suspend fun list(query: String, page: Int): ApiResult<Page<Favorite>> =
        apiCallPaged(json) { api.list(query.trim().ifEmpty { null }, page, PAGE_SIZE) }

    suspend fun add(productId: Int, note: String? = null): ApiResult<Favorite> =
        apiCall(json) { api.create(FavoriteRequest(productId, note)) }

    suspend fun updateNote(id: Int, note: String): ApiResult<Favorite> =
        apiCall(json) { api.update(id, NoteRequest(note.trim())) }

    suspend fun remove(id: Int): ApiResult<Unit> = apiCallNoData(json) { api.delete(id) }

    /**
     * Ikon hati pada kartu/detail barang (REQ-FAV-01, REQ-FAV-04).
     * @return id favorit baru, atau null bila barang dihapus dari Favorit
     */
    suspend fun toggle(productId: Int, favoriteId: Int?): ApiResult<Int?> =
        if (favoriteId != null) {
            when (val result = remove(favoriteId)) {
                is ApiResult.Success -> ApiResult.Success(null, result.message)
                is ApiResult.Error -> result
            }
        } else {
            when (val result = add(productId)) {
                is ApiResult.Success -> ApiResult.Success(result.data.id, result.message)
                is ApiResult.Error -> result
            }
        }
}
