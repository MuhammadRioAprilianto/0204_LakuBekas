package com.lakubekas.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.lakubekas.app.ui.address.AddressFormScreen
import com.lakubekas.app.ui.address.AddressesScreen
import com.lakubekas.app.ui.admin.AdminCategoriesScreen
import com.lakubekas.app.ui.admin.AdminDashboardScreen
import com.lakubekas.app.ui.admin.AdminReportsScreen
import com.lakubekas.app.ui.admin.AdminUsersScreen
import com.lakubekas.app.ui.admin.CategoryFormScreen
import com.lakubekas.app.ui.admin.ReportDetailScreen
import com.lakubekas.app.ui.admin.UserDetailScreen
import com.lakubekas.app.ui.auth.login.LoginScreen
import com.lakubekas.app.ui.auth.register.RegisterScreen
import com.lakubekas.app.ui.common.AccessDeniedScreen
import com.lakubekas.app.ui.common.LoginRequiredScreen
import com.lakubekas.app.ui.components.LoadingView
import com.lakubekas.app.ui.document.DocumentsScreen
import com.lakubekas.app.ui.document.PdfViewerScreen
import com.lakubekas.app.ui.favorite.FavoritesScreen
import com.lakubekas.app.ui.home.HomeScreen
import com.lakubekas.app.ui.notification.NotificationsScreen
import com.lakubekas.app.ui.offer.detail.OfferDetailScreen
import com.lakubekas.app.ui.offer.list.OffersScreen
import com.lakubekas.app.ui.onboarding.OnboardingScreen
import com.lakubekas.app.ui.product.detail.ProductDetailScreen
import com.lakubekas.app.ui.product.form.ProductFormScreen
import com.lakubekas.app.ui.product.mine.MyProductsScreen
import com.lakubekas.app.ui.profile.EditProfileScreen
import com.lakubekas.app.ui.profile.ProfileMenu
import com.lakubekas.app.ui.profile.ProfileScreen
import com.lakubekas.app.ui.profile.SafetyTipsScreen
import com.lakubekas.app.ui.report.MyReportsScreen
import com.lakubekas.app.ui.review.MyReviewsScreen
import com.lakubekas.app.ui.review.ReviewFormScreen
import com.lakubekas.app.ui.search.SearchScreen
import com.lakubekas.app.ui.seller.SellerProfileScreen
import com.lakubekas.app.ui.splash.SplashDestination
import com.lakubekas.app.ui.splash.SplashScreen
import com.lakubekas.app.ui.transaction.checkout.CheckoutScreen
import com.lakubekas.app.ui.transaction.detail.TransactionDetailScreen
import com.lakubekas.app.ui.transaction.list.TransactionsScreen

/** Hak akses rute (REQ-ROLE-03). */
private enum class Access { Member, LoggedIn, Admin }

/**
 * Seluruh layar aplikasi didaftarkan di satu NavHost (pedoman D.3: hanya Navigation Compose).
 * Rute Member tidak dapat dibuka Guest, dan rute Admin tidak dapat dibuka Member (REQ-ROLE-03).
 *
 * @param mode peran aktif; null = sesi belum selesai dibaca dari DataStore
 */
@Composable
fun LakuBekasNavHost(
    navController: NavHostController,
    mode: AppMode?,
    modifier: Modifier = Modifier,
    onShowMessage: (String) -> Unit,
    onRequireLogin: () -> Unit,
) {
    val back: () -> Unit = { navController.popBackStack() }
    val rootTab: Any = if (mode == AppMode.Admin) AdminDashboardRoute else HomeRoute

    /** Membungkus layar dengan pemeriksaan peran. */
    @Composable
    fun Guard(access: Access, showBack: Boolean = true, content: @Composable () -> Unit) {
        val onBack = if (showBack) back else null
        when {
            mode == null -> LoadingView()
            access == Access.Admin && mode != AppMode.Admin -> AccessDeniedScreen(onBack)
            mode == AppMode.Guest -> LoginRequiredScreen(onLogin = { navController.navigate(LoginRoute()) }, onBack = onBack)
            access == Access.Member && mode == AppMode.Admin -> AccessDeniedScreen(onBack)
            else -> content()
        }
    }

    val openProduct: (Int) -> Unit = { navController.navigate(ProductDetailRoute(it)) }
    val openOffer: (Int) -> Unit = { navController.navigate(OfferDetailRoute(it)) }
    val openTransaction: (Int) -> Unit = { navController.navigate(TransactionDetailRoute(it)) }
    val openSearch: (Int) -> Unit = { categoryId ->
        navController.navigate(SearchRoute(categoryId = categoryId, focus = categoryId == 0)) {
            popUpTo(HomeRoute)
            launchSingleTop = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = SplashRoute,
        modifier = modifier,
    ) {
        // =========================== auth_graph ===========================
        composable<SplashRoute> {
            SplashScreen(
                onNavigate = { destination ->
                    val target: Any = when (destination) {
                        SplashDestination.Onboarding -> OnboardingRoute
                        SplashDestination.Login -> LoginRoute()
                        SplashDestination.MemberHome -> HomeRoute
                        SplashDestination.AdminHome -> AdminDashboardRoute
                    }
                    navController.navigate(target) { popUpTo<SplashRoute> { inclusive = true } }
                },
            )
        }
        composable<OnboardingRoute> {
            OnboardingScreen(
                onFinished = {
                    navController.navigate(LoginRoute()) { popUpTo<OnboardingRoute> { inclusive = true } }
                },
            )
        }
        composable<LoginRoute> {
            LoginScreen(
                onLoggedIn = { isAdmin -> navController.clearAndNavigate(if (isAdmin) AdminDashboardRoute else HomeRoute) },
                onContinueAsGuest = { navController.clearAndNavigate(HomeRoute) },
                onRegister = { navController.navigate(RegisterRoute) },
            )
        }
        composable<RegisterRoute> {
            RegisterScreen(
                onBack = back,
                onRegistered = { email -> navController.clearAndNavigate(LoginRoute(registeredEmail = email)) },
            )
        }

        // =========================== member_graph: tab ===========================
        composable<HomeRoute> {
            HomeScreen(
                onOpenSearch = openSearch,
                onOpenProduct = openProduct,
                onOpenNotifications = { navController.navigate(NotificationsRoute) },
                onOpenFavorites = { navController.navigate(FavoritesRoute) },
                onOpenLogin = { navController.navigate(LoginRoute()) },
                onRequireLogin = onRequireLogin,
                onShowMessage = onShowMessage,
            )
        }
        composable<SearchRoute> { entry ->
            SearchScreen(
                autoFocus = entry.toRoute<SearchRoute>().focus,
                onOpenProduct = openProduct,
                onRequireLogin = onRequireLogin,
                onShowMessage = onShowMessage,
            )
        }
        composable<SellRoute> {
            Guard(Access.Member, showBack = false) {
                ProductFormScreen(onBack = null, onPosted = openProduct, onShowMessage = onShowMessage)
            }
        }
        composable<OffersRoute> {
            Guard(Access.Member, showBack = false) {
                OffersScreen(onOpenOffer = openOffer, onShowMessage = onShowMessage)
            }
        }
        composable<ProfileRoute> {
            Guard(Access.LoggedIn, showBack = false) {
                ProfileScreen(
                    onNavigate = { menu ->
                        val target: Any = when (menu) {
                            ProfileMenu.EditProfile -> EditProfileRoute
                            ProfileMenu.MyProducts -> MyProductsRoute
                            ProfileMenu.Transactions -> TransactionsRoute()
                            ProfileMenu.Favorites -> FavoritesRoute
                            ProfileMenu.Addresses -> AddressesRoute
                            ProfileMenu.MyReviews -> MyReviewsRoute
                            ProfileMenu.MyReports -> MyReportsRoute
                            ProfileMenu.Documents -> DocumentsRoute()
                            ProfileMenu.Notifications -> NotificationsRoute
                            ProfileMenu.SafetyTips -> SafetyTipsRoute
                        }
                        navController.navigate(target)
                    },
                    onLoggedOut = { navController.clearAndNavigate(LoginRoute()) },
                    onShowMessage = onShowMessage,
                )
            }
        }

        // =========================== member_graph: turunan ===========================
        composable<ProductDetailRoute> {
            ProductDetailScreen(
                onBack = back,
                onOpenSeller = { navController.navigate(SellerProfileRoute(it)) },
                onOpenOffer = openOffer,
                onOpenTransaction = openTransaction,
                onBuy = { navController.navigate(CheckoutRoute(productId = it)) },
                onEdit = { navController.navigate(ProductFormRoute(productId = it)) },
                onRequireLogin = onRequireLogin,
                onShowMessage = onShowMessage,
            )
        }
        composable<SellerProfileRoute> {
            SellerProfileScreen(onBack = back, onOpenProduct = openProduct, onShowMessage = onShowMessage)
        }
        composable<FavoritesRoute> {
            Guard(Access.Member) { FavoritesScreen(onBack = back, onOpenProduct = openProduct, onShowMessage = onShowMessage) }
        }
        composable<MyProductsRoute> {
            Guard(Access.Member) {
                MyProductsScreen(
                    onBack = back,
                    onOpenProduct = openProduct,
                    onSell = { navController.navigateToTab(SellRoute, HomeRoute) },
                    onShowMessage = onShowMessage,
                )
            }
        }
        composable<ProductFormRoute> {
            Guard(Access.Member) {
                ProductFormScreen(
                    onBack = back,
                    onPosted = { id ->
                        navController.navigate(ProductDetailRoute(id)) { popUpTo<ProductFormRoute> { inclusive = true } }
                    },
                    onShowMessage = onShowMessage,
                )
            }
        }
        composable<OfferDetailRoute> {
            Guard(Access.Member) {
                OfferDetailScreen(
                    onBack = back,
                    onOpenProduct = openProduct,
                    onCheckout = { navController.navigate(CheckoutRoute(offerId = it)) },
                    onOpenTransaction = openTransaction,
                    onShowMessage = onShowMessage,
                )
            }
        }
        composable<CheckoutRoute> {
            Guard(Access.Member) {
                CheckoutScreen(
                    onBack = back,
                    onCreated = { id ->
                        navController.navigate(TransactionDetailRoute(id)) { popUpTo<CheckoutRoute> { inclusive = true } }
                    },
                    onAddAddress = { navController.navigate(AddressFormRoute()) },
                    onShowMessage = onShowMessage,
                )
            }
        }
        composable<TransactionsRoute> {
            Guard(Access.Member) { TransactionsScreen(onBack = back, onOpenTransaction = openTransaction, onShowMessage = onShowMessage) }
        }
        composable<TransactionDetailRoute> {
            Guard(Access.Member) {
                TransactionDetailScreen(
                    onBack = back,
                    onOpenProduct = openProduct,
                    onReview = { navController.navigate(ReviewFormRoute(it)) },
                    onOpenReceipt = { navController.navigate(PdfViewerRoute(it)) },
                    onShowMessage = onShowMessage,
                )
            }
        }
        composable<ReviewFormRoute> {
            Guard(Access.Member) { ReviewFormScreen(onBack = back, onShowMessage = onShowMessage) }
        }
        composable<AddressesRoute> {
            Guard(Access.Member) {
                AddressesScreen(
                    onBack = back,
                    onAdd = { navController.navigate(AddressFormRoute()) },
                    onEdit = { navController.navigate(AddressFormRoute(it)) },
                    onShowMessage = onShowMessage,
                )
            }
        }
        composable<AddressFormRoute> {
            Guard(Access.Member) { AddressFormScreen(onBack = back, onShowMessage = onShowMessage) }
        }
        composable<MyReviewsRoute> {
            Guard(Access.Member) {
                MyReviewsScreen(onBack = back, onEdit = { navController.navigate(ReviewFormRoute(it)) }, onShowMessage = onShowMessage)
            }
        }
        composable<MyReportsRoute> {
            Guard(Access.Member) { MyReportsScreen(onBack = back, onOpenProduct = openProduct, onShowMessage = onShowMessage) }
        }
        composable<DocumentsRoute> {
            Guard(Access.Member) {
                DocumentsScreen(
                    onBack = back,
                    onOpenDraft = { navController.navigate(ProductFormRoute(draftId = it)) },
                    onOpenReceipt = { navController.navigate(PdfViewerRoute(it)) },
                    onShowMessage = onShowMessage,
                )
            }
        }
        composable<PdfViewerRoute> {
            Guard(Access.Member) { PdfViewerScreen(onBack = back, onShowMessage = onShowMessage) }
        }
        composable<NotificationsRoute> {
            Guard(Access.LoggedIn) {
                NotificationsScreen(
                    onBack = back,
                    onOpen = { refType, refId ->
                        val target: Any? = when (refType) {
                            "offer" -> OfferDetailRoute(refId)
                            "transaction" -> TransactionDetailRoute(refId)
                            "product" -> ProductDetailRoute(refId)
                            "report" -> if (mode == AppMode.Admin) ReportDetailRoute(refId) else MyReportsRoute
                            else -> null
                        }
                        target?.let { navController.navigate(it) }
                    },
                    onShowMessage = onShowMessage,
                )
            }
        }
        composable<EditProfileRoute> {
            Guard(Access.LoggedIn) { EditProfileScreen(onBack = back, onShowMessage = onShowMessage) }
        }
        composable<SafetyTipsRoute> {
            SafetyTipsScreen(onBack = back)
        }

        // =========================== admin_graph ===========================
        composable<AdminDashboardRoute> {
            Guard(Access.Admin, showBack = false) {
                AdminDashboardScreen(
                    onOpenReport = { navController.navigate(ReportDetailRoute(it)) },
                    onOpenNotifications = { navController.navigate(NotificationsRoute) },
                    onSeeReports = { navController.navigateToTab(AdminReportsRoute, rootTab) },
                )
            }
        }
        composable<AdminCategoriesRoute> {
            Guard(Access.Admin, showBack = false) {
                AdminCategoriesScreen(
                    onAdd = { navController.navigate(CategoryFormRoute()) },
                    onEdit = { navController.navigate(CategoryFormRoute(it)) },
                    onShowMessage = onShowMessage,
                )
            }
        }
        composable<AdminReportsRoute> {
            Guard(Access.Admin, showBack = false) {
                AdminReportsScreen(onOpenReport = { navController.navigate(ReportDetailRoute(it)) }, onShowMessage = onShowMessage)
            }
        }
        composable<AdminUsersRoute> {
            Guard(Access.Admin, showBack = false) {
                AdminUsersScreen(onOpenUser = { navController.navigate(UserDetailRoute(it)) }, onShowMessage = onShowMessage)
            }
        }
        composable<CategoryFormRoute> {
            Guard(Access.Admin) { CategoryFormScreen(onBack = back, onShowMessage = onShowMessage) }
        }
        composable<ReportDetailRoute> {
            Guard(Access.Admin) {
                ReportDetailScreen(
                    onBack = back,
                    onOpenProduct = openProduct,
                    onOpenUser = { navController.navigate(UserDetailRoute(it)) },
                    onShowMessage = onShowMessage,
                )
            }
        }
        composable<UserDetailRoute> {
            Guard(Access.Admin) {
                UserDetailScreen(
                    onBack = back,
                    onOpenSellerProfile = { navController.navigate(SellerProfileRoute(it)) },
                    onShowMessage = onShowMessage,
                )
            }
        }
    }
}

/** Pindah ke [route] dan mengosongkan back stack (setelah login, logout, atau registrasi). */
fun NavHostController.clearAndNavigate(route: Any) {
    navigate(route) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}

/**
 * Pindah antar-tab tanpa menumpuk back stack. [rootTab] adalah tab pertama peran aktif
 * (Beranda untuk Member/Guest, Dashboard untuk Admin) yang selalu berada di dasar back stack.
 */
fun NavHostController.navigateToTab(route: Any, rootTab: Any) {
    navigate(route) {
        popUpTo(rootTab) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
