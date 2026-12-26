package com.lakubekas.app.ui.navigation

import kotlinx.serialization.Serializable

/*
 * Route type-safe untuk Navigation Compose 2.8 (pedoman D.3).
 * Setiap layar memiliki satu route; argumen dikirim sebagai properti data class.
 * Struktur lengkap ada di SRS Appendix B (Struktur navigasi).
 * Argumen id opsional memakai 0 sebagai "tidak ada" (misalnya 0 = tambah baru).
 */

// ---- auth_graph ----
@Serializable data object SplashRoute
@Serializable data object OnboardingRoute
@Serializable data class LoginRoute(val registeredEmail: String? = null)
@Serializable data object RegisterRoute

// ---- member_graph: bottom navigation ----
@Serializable data object HomeRoute
@Serializable data class SearchRoute(val categoryId: Int = 0, val focus: Boolean = false)
@Serializable data object SellRoute
@Serializable data object OffersRoute
@Serializable data object ProfileRoute

// ---- member_graph: halaman turunan ----
@Serializable data class ProductDetailRoute(val id: Int)
@Serializable data class SellerProfileRoute(val id: Int)
@Serializable data object FavoritesRoute
@Serializable data object MyProductsRoute

/** Form iklan untuk mengubah iklan (productId) atau melanjutkan draf (draftId). */
@Serializable data class ProductFormRoute(val productId: Int = 0, val draftId: String? = null)
@Serializable data class OfferDetailRoute(val id: Int)

/** Checkout dari penawaran Diterima (offerId) atau langsung "Beli" (productId). */
@Serializable data class CheckoutRoute(val offerId: Int = 0, val productId: Int = 0)
@Serializable data class TransactionsRoute(val asSeller: Boolean = false)
@Serializable data class TransactionDetailRoute(val id: Int)
@Serializable data class ReviewFormRoute(val transactionId: Int)
@Serializable data object AddressesRoute
@Serializable data class AddressFormRoute(val id: Int = 0)
@Serializable data object MyReviewsRoute
@Serializable data object MyReportsRoute
@Serializable data class DocumentsRoute(val tab: Int = 0)
@Serializable data class PdfViewerRoute(val fileName: String)
@Serializable data object NotificationsRoute
@Serializable data object EditProfileRoute
@Serializable data object SafetyTipsRoute

// ---- admin_graph: bottom navigation ----
@Serializable data object AdminDashboardRoute
@Serializable data object AdminCategoriesRoute
@Serializable data object AdminReportsRoute
@Serializable data object AdminUsersRoute

// ---- admin_graph: halaman turunan ----
@Serializable data class CategoryFormRoute(val id: Int = 0)
@Serializable data class ReportDetailRoute(val id: Int)
@Serializable data class UserDetailRoute(val id: Int)
