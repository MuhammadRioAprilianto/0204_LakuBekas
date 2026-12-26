package com.lakubekas.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import com.lakubekas.app.R
import com.lakubekas.app.ui.theme.Ink
import com.lakubekas.app.ui.theme.InkTertiary
import kotlin.reflect.KClass

/**
 * Item navigasi bawah.
 * @param requiresLogin true = Guest diarahkan ke bottom sheet "Masuk untuk melanjutkan"
 * @param isCenter tombol "Jual" berbentuk lingkaran hitam di tengah
 */
data class BottomTab(
    val route: Any,
    val routeClass: KClass<*>,
    @StringRes val label: Int,
    val icon: ImageVector,
    val isCenter: Boolean = false,
    val requiresLogin: Boolean = false,
)

/** REQ-ROLE-02: menu navigasi bawah berbeda untuk setiap peran. */
fun bottomTabsFor(mode: AppMode): List<BottomTab> = when (mode) {
    AppMode.Admin -> listOf(
        BottomTab(AdminDashboardRoute, AdminDashboardRoute::class, R.string.nav_dashboard, Icons.Outlined.Dashboard),
        BottomTab(AdminCategoriesRoute, AdminCategoriesRoute::class, R.string.nav_categories, Icons.Outlined.Category),
        BottomTab(AdminReportsRoute, AdminReportsRoute::class, R.string.nav_reports, Icons.Outlined.Flag),
        BottomTab(AdminUsersRoute, AdminUsersRoute::class, R.string.nav_users, Icons.Outlined.Group),
        BottomTab(ProfileRoute, ProfileRoute::class, R.string.nav_profile, Icons.Outlined.Person),
    )
    AppMode.Member -> listOf(
        BottomTab(HomeRoute, HomeRoute::class, R.string.nav_home, Icons.Outlined.Home),
        BottomTab(SearchRoute(), SearchRoute::class, R.string.nav_search, Icons.Outlined.Search),
        BottomTab(SellRoute, SellRoute::class, R.string.nav_sell, Icons.Outlined.Add, isCenter = true),
        BottomTab(OffersRoute, OffersRoute::class, R.string.nav_offers, Icons.Outlined.LocalOffer),
        BottomTab(ProfileRoute, ProfileRoute::class, R.string.nav_profile, Icons.Outlined.Person),
    )
    AppMode.Guest -> listOf(
        BottomTab(HomeRoute, HomeRoute::class, R.string.nav_home, Icons.Outlined.Home),
        BottomTab(SearchRoute(), SearchRoute::class, R.string.nav_search, Icons.Outlined.Search),
        BottomTab(SellRoute, SellRoute::class, R.string.nav_sell, Icons.Outlined.Add, isCenter = true, requiresLogin = true),
        BottomTab(OffersRoute, OffersRoute::class, R.string.nav_offers, Icons.Outlined.LocalOffer, requiresLogin = true),
        BottomTab(LoginRoute(), LoginRoute::class, R.string.nav_login, Icons.AutoMirrored.Outlined.Login),
    )
}

fun NavDestination?.isOn(routeClass: KClass<*>): Boolean =
    this?.hierarchy?.any { it.hasRoute(routeClass) } == true

@Composable
fun LbBottomBar(
    tabs: List<BottomTab>,
    currentDestination: NavDestination?,
    onTabClick: (BottomTab) -> Unit,
) {
    NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
        tabs.forEach { tab ->
            val selected = currentDestination.isOn(tab.routeClass)
            NavigationBarItem(
                selected = selected,
                onClick = { onTabClick(tab) },
                icon = {
                    if (tab.isCenter) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(Ink, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(tab.icon, contentDescription = null, tint = Color.White)
                        }
                    } else {
                        Icon(tab.icon, contentDescription = null)
                    }
                },
                label = {
                    Text(
                        text = stringResource(tab.label),
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Ink,
                    selectedTextColor = Ink,
                    unselectedIconColor = InkTertiary,
                    unselectedTextColor = InkTertiary,
                    indicatorColor = Color.Transparent,
                ),
            )
        }
    }
}
