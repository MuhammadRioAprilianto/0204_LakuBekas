package com.lakubekas.app.ui.navigation

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.lakubekas.app.R
import com.lakubekas.app.ui.components.GuestGateSheet
import kotlinx.coroutines.launch

/**
 * Kerangka utama aplikasi: Scaffold + navigasi bawah sesuai peran + NavHost.
 * - Peran (Guest/Member/Admin) diamati dari [AppViewModel] (REQ-ROLE-02).
 * - Saat refresh token ditolak server, pengguna diarahkan ke Login (REQ-AUTH-08).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LakuBekasAppRoot(
    appViewModel: AppViewModel = viewModel(factory = AppViewModel.Factory),
) {
    val navController = rememberNavController()
    val loadedMode by appViewModel.mode.collectAsStateWithLifecycle()
    val mode = loadedMode ?: AppMode.Guest
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showGuestGate by rememberSaveable { mutableStateOf(false) }
    val sessionExpiredMessage = stringResource(R.string.session_expired)

    val showMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(Unit) {
        appViewModel.sessionExpired.collect {
            navController.clearAndNavigate(LoginRoute())
            showMessage(sessionExpiredMessage)
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val tabs = remember(mode) { bottomTabsFor(mode) }
    val rootTab: Any = if (mode == AppMode.Admin) AdminDashboardRoute else HomeRoute
    val showBottomBar = tabs
        .filter { it.routeClass != LoginRoute::class }
        .any { currentDestination.isOn(it.routeClass) }

    Scaffold(
        containerColor = Color.White,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                LbBottomBar(
                    tabs = tabs,
                    currentDestination = currentDestination,
                    onTabClick = { tab ->
                        when {
                            tab.requiresLogin && mode == AppMode.Guest -> showGuestGate = true
                            tab.routeClass == LoginRoute::class -> navController.navigate(LoginRoute())
                            else -> navController.navigateToTab(tab.route, rootTab)
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        LakuBekasNavHost(
            navController = navController,
            mode = loadedMode,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            onShowMessage = showMessage,
            onRequireLogin = { showGuestGate = true },
        )
    }

    if (showGuestGate) {
        GuestGateSheet(
            onDismiss = { showGuestGate = false },
            onLogin = {
                showGuestGate = false
                navController.navigate(LoginRoute())
            },
            onRegister = {
                showGuestGate = false
                navController.navigate(RegisterRoute)
            },
        )
    }
}
