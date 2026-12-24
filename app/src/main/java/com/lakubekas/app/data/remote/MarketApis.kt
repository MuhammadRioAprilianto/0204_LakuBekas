package com.lakubekas.app.data.remote

import com.lakubekas.app.core.network.ApiEnvelope
import com.lakubekas.app.data.model.Address
import com.lakubekas.app.data.model.AddressRequest
import com.lakubekas.app.data.model.ArchiveRequest
import com.lakubekas.app.data.model.Category
import com.lakubekas.app.data.model.CategoryRequest
import com.lakubekas.app.data.model.Favorite
import com.lakubekas.app.data.model.FavoriteRequest
import com.lakubekas.app.data.model.NoteRequest
import com.lakubekas.app.data.model.ProductDetail
import com.lakubekas.app.data.model.ProductSummary
import com.lakubekas.app.data.model.ProfileRequest
import com.lakubekas.app.data.model.PublicProfile
import com.lakubekas.app.data.model.Region
import com.lakubekas.app.data.model.UserPayload
import kotlinx.serialization.json.JsonElement
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.PartMap
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.QueryMap

/** Profil pengguna (SRS 4.4: /users). */
interface UserApi {
    @PUT("users/me")
    suspend fun updateMe(@Body body: ProfileRequest): Response<ApiEnvelope<UserPayload>>

    @Multipart
    @POST("users/me/avatar")
    suspend fun uploadAvatar(@Part avatar: MultipartBody.Part): Response<ApiEnvelope<UserPayload>>

    @GET("users/{id}")
    suspend fun publicProfile(@Path("id") id: Int): Response<ApiEnvelope<PublicProfile>>
}

/** CRUDS alamat (REQ-PRF-03..07). */
interface AddressApi {
    @GET("addresses")
    suspend fun list(@Query("q") query: String?): Response<ApiEnvelope<List<Address>>>

    @GET("addresses/{id}")
    suspend fun detail(@Path("id") id: Int): Response<ApiEnvelope<Address>>

    @POST("addresses")
    suspend fun create(@Body body: AddressRequest): Response<ApiEnvelope<Address>>

    @PUT("addresses/{id}")
    suspend fun update(@Path("id") id: Int, @Body body: AddressRequest): Response<ApiEnvelope<Address>>

    @DELETE("addresses/{id}")
    suspend fun delete(@Path("id") id: Int): Response<ApiEnvelope<JsonElement>>
}

/** CRUDS kategori (REQ-CAT-01..05). */
interface CategoryApi {
    @GET("categories")
    suspend fun list(@Query("q") query: String?): Response<ApiEnvelope<List<Category>>>

    @GET("categories/{id}")
    suspend fun detail(@Path("id") id: Int): Response<ApiEnvelope<Category>>

    @POST("categories")
    suspend fun create(@Body body: CategoryRequest): Response<ApiEnvelope<Category>>

    @PUT("categories/{id}")
    suspend fun update(@Path("id") id: Int, @Body body: CategoryRequest): Response<ApiEnvelope<Category>>

    @DELETE("categories/{id}")
    suspend fun delete(@Path("id") id: Int): Response<ApiEnvelope<JsonElement>>
}

/** Barang / iklan dan pencarian (REQ-PRD, REQ-SRC). */
interface ProductApi {
    @GET("products")
    suspend fun search(@QueryMap query: Map<String, String>): Response<ApiEnvelope<List<ProductSummary>>>

    @GET("products/mine")
    suspend fun mine(@QueryMap query: Map<String, String>): Response<ApiEnvelope<List<ProductSummary>>>

    @GET("products/{id}")
    suspend fun detail(@Path("id") id: Int): Response<ApiEnvelope<ProductDetail>>

    @Multipart
    @POST("products")
    suspend fun create(
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part images: List<MultipartBody.Part>,
    ): Response<ApiEnvelope<ProductDetail>>

    @Multipart
    @PUT("products/{id}")
    suspend fun update(
        @Path("id") id: Int,
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part images: List<MultipartBody.Part>,
    ): Response<ApiEnvelope<ProductDetail>>

    @PATCH("products/{id}/archive")
    suspend fun archive(@Path("id") id: Int, @Body body: ArchiveRequest): Response<ApiEnvelope<ProductDetail>>

    @DELETE("products/{id}")
    suspend fun delete(@Path("id") id: Int): Response<ApiEnvelope<JsonElement>>
}

/** CRUDS favorit (REQ-FAV-01..05). */
interface FavoriteApi {
    @GET("favorites")
    suspend fun list(@Query("q") query: String?, @Query("page") page: Int, @Query("limit") limit: Int): Response<ApiEnvelope<List<Favorite>>>

    @POST("favorites")
    suspend fun create(@Body body: FavoriteRequest): Response<ApiEnvelope<Favorite>>

    @PUT("favorites/{id}")
    suspend fun update(@Path("id") id: Int, @Body body: NoteRequest): Response<ApiEnvelope<Favorite>>

    @DELETE("favorites/{id}")
    suspend fun delete(@Path("id") id: Int): Response<ApiEnvelope<JsonElement>>
}

/**
 * Public API Wilayah Indonesia (emsifa) — bukan bagian backend Laku Bekas, sehingga
 * responsnya berupa array JSON biasa tanpa envelope.
 */
interface WilayahApi {
    @GET("provinces.json")
    suspend fun provinces(): List<Region>

    @GET("regencies/{provinceId}.json")
    suspend fun regencies(@Path("provinceId") provinceId: String): List<Region>
}
