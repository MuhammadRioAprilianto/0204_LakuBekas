package com.lakubekas.app.data.remote

import com.lakubekas.app.core.network.ApiEnvelope
import com.lakubekas.app.data.model.AdminStats
import com.lakubekas.app.data.model.AdminUser
import com.lakubekas.app.data.model.BlockRequest
import com.lakubekas.app.data.model.BlockResult
import com.lakubekas.app.data.model.MessageRequest
import com.lakubekas.app.data.model.NotificationPayload
import com.lakubekas.app.data.model.Offer
import com.lakubekas.app.data.model.OfferMessage
import com.lakubekas.app.data.model.OfferRequest
import com.lakubekas.app.data.model.OfferUpdateRequest
import com.lakubekas.app.data.model.ReasonRequest
import com.lakubekas.app.data.model.Report
import com.lakubekas.app.data.model.ReportRequest
import com.lakubekas.app.data.model.ReportUpdateRequest
import com.lakubekas.app.data.model.RespondRequest
import com.lakubekas.app.data.model.Review
import com.lakubekas.app.data.model.ReviewRequest
import com.lakubekas.app.data.model.StatusActionRequest
import com.lakubekas.app.data.model.Transaction
import com.lakubekas.app.data.model.TransactionRequest
import com.lakubekas.app.data.model.TransactionUpdateRequest
import com.lakubekas.app.data.model.UserStatusRequest
import kotlinx.serialization.json.JsonElement
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.QueryMap

/** Penawaran & negosiasi (REQ-OFR-01..10). */
interface OfferApi {
    @GET("offers")
    suspend fun list(@QueryMap query: Map<String, String>): Response<ApiEnvelope<List<Offer>>>

    @GET("offers/{id}")
    suspend fun detail(@Path("id") id: Int): Response<ApiEnvelope<Offer>>

    @POST("offers")
    suspend fun create(@Body body: OfferRequest): Response<ApiEnvelope<Offer>>

    @PUT("offers/{id}")
    suspend fun update(@Path("id") id: Int, @Body body: OfferUpdateRequest): Response<ApiEnvelope<Offer>>

    @DELETE("offers/{id}")
    suspend fun cancel(@Path("id") id: Int): Response<ApiEnvelope<Offer>>

    @PATCH("offers/{id}/respond")
    suspend fun respond(@Path("id") id: Int, @Body body: RespondRequest): Response<ApiEnvelope<Offer>>

    @GET("offers/{id}/messages")
    suspend fun messages(@Path("id") id: Int): Response<ApiEnvelope<List<OfferMessage>>>

    @POST("offers/{id}/messages")
    suspend fun sendMessage(@Path("id") id: Int, @Body body: MessageRequest): Response<ApiEnvelope<OfferMessage>>
}

/** Transaksi (REQ-TRX-01..09). */
interface TransactionApi {
    @GET("transactions")
    suspend fun list(@QueryMap query: Map<String, String>): Response<ApiEnvelope<List<Transaction>>>

    @GET("transactions/{id}")
    suspend fun detail(@Path("id") id: Int): Response<ApiEnvelope<Transaction>>

    @POST("transactions")
    suspend fun create(@Body body: TransactionRequest): Response<ApiEnvelope<Transaction>>

    @PUT("transactions/{id}")
    suspend fun update(@Path("id") id: Int, @Body body: TransactionUpdateRequest): Response<ApiEnvelope<Transaction>>

    @PATCH("transactions/{id}/status")
    suspend fun changeStatus(@Path("id") id: Int, @Body body: StatusActionRequest): Response<ApiEnvelope<Transaction>>

    @Multipart
    @POST("transactions/{id}/payment-proof")
    suspend fun uploadPaymentProof(@Path("id") id: Int, @Part proof: MultipartBody.Part): Response<ApiEnvelope<Transaction>>

    /** DELETE dengan body berisi alasan pembatalan. */
    @HTTP(method = "DELETE", path = "transactions/{id}", hasBody = true)
    suspend fun cancel(@Path("id") id: Int, @Body body: ReasonRequest): Response<ApiEnvelope<Transaction>>
}

/** Ulasan (REQ-REV-01..05). */
interface ReviewApi {
    @GET("reviews")
    suspend fun list(@QueryMap query: Map<String, String>): Response<ApiEnvelope<List<Review>>>

    @POST("reviews")
    suspend fun create(@Body body: ReviewRequest): Response<ApiEnvelope<Review>>

    @PUT("reviews/{id}")
    suspend fun update(@Path("id") id: Int, @Body body: ReviewRequest): Response<ApiEnvelope<Review>>

    @DELETE("reviews/{id}")
    suspend fun delete(@Path("id") id: Int): Response<ApiEnvelope<JsonElement>>
}

/** Laporan & moderasi (REQ-RPT-01..05). */
interface ReportApi {
    @GET("reports")
    suspend fun list(@QueryMap query: Map<String, String>): Response<ApiEnvelope<List<Report>>>

    @GET("reports/{id}")
    suspend fun detail(@Path("id") id: Int): Response<ApiEnvelope<Report>>

    @POST("reports")
    suspend fun create(@Body body: ReportRequest): Response<ApiEnvelope<Report>>

    @PUT("reports/{id}")
    suspend fun update(@Path("id") id: Int, @Body body: ReportUpdateRequest): Response<ApiEnvelope<Report>>

    @DELETE("reports/{id}")
    suspend fun delete(@Path("id") id: Int): Response<ApiEnvelope<JsonElement>>
}

/** Notifikasi in-app (REQ-NTF-01..04). */
interface NotificationApi {
    @GET("notifications")
    suspend fun list(@QueryMap query: Map<String, String>): Response<ApiEnvelope<NotificationPayload>>

    @PATCH("notifications/{id}/read")
    suspend fun markRead(@Path("id") id: Int): Response<ApiEnvelope<JsonElement>>

    @PATCH("notifications/read-all")
    suspend fun markAllRead(): Response<ApiEnvelope<JsonElement>>
}

/** Endpoint khusus Admin (REQ-ADM, REQ-RPT-06). */
interface AdminApi {
    @GET("admin/stats")
    suspend fun stats(): Response<ApiEnvelope<AdminStats>>

    @GET("admin/users")
    suspend fun users(@QueryMap query: Map<String, String>): Response<ApiEnvelope<List<AdminUser>>>

    @PATCH("admin/users/{id}/status")
    suspend fun setUserStatus(@Path("id") id: Int, @Body body: UserStatusRequest): Response<ApiEnvelope<AdminUser>>

    @PATCH("admin/products/{id}/block")
    suspend fun blockProduct(@Path("id") id: Int, @Body body: BlockRequest): Response<ApiEnvelope<BlockResult>>
}
