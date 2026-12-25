package com.lakubekas.app.di

import android.content.Context
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.lakubekas.app.BuildConfig
import com.lakubekas.app.core.network.AuthInterceptor
import com.lakubekas.app.core.network.TokenAuthenticator
import com.lakubekas.app.core.session.SessionManager
import com.lakubekas.app.data.local.DraftRepository
import com.lakubekas.app.data.local.ReceiptRepository
import com.lakubekas.app.data.local.WilayahRepository
import com.lakubekas.app.data.remote.AddressApi
import com.lakubekas.app.data.remote.AdminApi
import com.lakubekas.app.data.remote.AuthApi
import com.lakubekas.app.data.remote.CategoryApi
import com.lakubekas.app.data.remote.FavoriteApi
import com.lakubekas.app.data.remote.NotificationApi
import com.lakubekas.app.data.remote.OfferApi
import com.lakubekas.app.data.remote.ProductApi
import com.lakubekas.app.data.remote.ReportApi
import com.lakubekas.app.data.remote.ReviewApi
import com.lakubekas.app.data.remote.TransactionApi
import com.lakubekas.app.data.remote.UserApi
import com.lakubekas.app.data.remote.WilayahApi
import com.lakubekas.app.data.repository.AddressRepository
import com.lakubekas.app.data.repository.AdminRepository
import com.lakubekas.app.data.repository.AuthRepository
import com.lakubekas.app.data.repository.CategoryRepository
import com.lakubekas.app.data.repository.FavoriteRepository
import com.lakubekas.app.data.repository.NotificationRepository
import com.lakubekas.app.data.repository.OfferRepository
import com.lakubekas.app.data.repository.ProductRepository
import com.lakubekas.app.data.repository.ReportRepository
import com.lakubekas.app.data.repository.ReviewRepository
import com.lakubekas.app.data.repository.TransactionRepository
import com.lakubekas.app.data.repository.UserRepository
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

/**
 * Dependency injection manual (SRS 4.3).
 * Semua objek yang dipakai bersama dibuat di sini satu kali, lalu diambil oleh
 * ViewModel melalui Factory masing-masing.
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val json: Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false   // properti null tidak dikirim
        encodeDefaults = true   // nilai default (misalnya isActive = true) tetap dikirim
        coerceInputValues = true
        isLenient = true
    }

    val sessionManager = SessionManager(appContext, json)

    // NFR-SEC-04: hanya mencatat method, URL, dan status — token tidak ikut tertulis di log
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
    }

    private val converterFactory = json.asConverterFactory("application/json".toMediaType())

    /** Client tanpa authenticator, khusus untuk memanggil /auth/refresh agar tidak berulang. */
    private val plainClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(loggingInterceptor)
        .build()

    private val refreshApi: AuthApi = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(plainClient)
        .addConverterFactory(converterFactory)
        .build()
        .create(AuthApi::class.java)

    /** Client utama: menyisipkan access token dan memperbarui token otomatis saat 401. */
    private val authedClient: OkHttpClient = plainClient.newBuilder()
        .addInterceptor(AuthInterceptor(sessionManager))
        .authenticator(TokenAuthenticator(sessionManager, refreshApi))
        .build()

    val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(authedClient)
        .addConverterFactory(converterFactory)
        .build()

    /** Public API Wilayah Indonesia (tanpa token, timeout lebih pendek karena ada cache lokal). */
    private val wilayahApi: WilayahApi = Retrofit.Builder()
        .baseUrl(WILAYAH_BASE_URL)
        .client(
            plainClient.newBuilder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .build()
        )
        .addConverterFactory(converterFactory)
        .build()
        .create(WilayahApi::class.java)

    // ---- Repository (sumber data untuk ViewModel) ----
    val authRepository = AuthRepository(retrofit.create(AuthApi::class.java), sessionManager, json)
    val userRepository = UserRepository(retrofit.create(UserApi::class.java), sessionManager, appContext, json)
    val addressRepository = AddressRepository(retrofit.create(AddressApi::class.java), json)
    val categoryRepository = CategoryRepository(retrofit.create(CategoryApi::class.java), json)
    val productRepository = ProductRepository(retrofit.create(ProductApi::class.java), appContext, json)
    val favoriteRepository = FavoriteRepository(retrofit.create(FavoriteApi::class.java), json)
    val offerRepository = OfferRepository(retrofit.create(OfferApi::class.java), json)
    val transactionRepository = TransactionRepository(retrofit.create(TransactionApi::class.java), appContext, json)
    val reviewRepository = ReviewRepository(retrofit.create(ReviewApi::class.java), json)
    val reportRepository = ReportRepository(retrofit.create(ReportApi::class.java), json)
    val notificationRepository = NotificationRepository(retrofit.create(NotificationApi::class.java), json)
    val adminRepository = AdminRepository(retrofit.create(AdminApi::class.java), json)

    // ---- Penyimpanan file lokal (SRS 3.13) ----
    val wilayahRepository = WilayahRepository(wilayahApi, appContext, json)
    val draftRepository = DraftRepository(appContext, json)
    val receiptRepository = ReceiptRepository(appContext)

    private companion object {
        const val WILAYAH_BASE_URL = "https://www.emsifa.com/api-wilayah-indonesia/api/"
    }
}
