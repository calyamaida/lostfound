package com.example.lostfound.navigation

import android.app.Activity
import android.content.Intent
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.lostfound.core.SessionManager
import com.example.lostfound.ui.auth.AuthViewModel
import com.example.lostfound.ui.auth.LoginScreen
import com.example.lostfound.ui.auth.RegisterScreen
import com.example.lostfound.ui.browse.HomeScreen
import com.example.lostfound.ui.browse.ReportDetailScreen
import com.example.lostfound.ui.claim.ClaimFormScreen
import com.example.lostfound.ui.claim.ClaimsScreen
import com.example.lostfound.ui.report.MyReportsScreen
import com.example.lostfound.ui.report.ReportFormScreen
import com.example.lostfound.ui.report.ReportFormViewModel
import kotlinx.coroutines.launch

private data class BottomTab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    BottomTab(Routes.HOME, "Beranda", Icons.Outlined.Home),
    BottomTab(Routes.MY_REPORTS, "Lapor", Icons.Outlined.AddCircleOutline),
    BottomTab(Routes.CLAIMS, "Klaim", Icons.Outlined.AssignmentTurnedIn)
)

/**
 * Seluruh navigasi aplikasi. Setiap PIC cukup mengganti isi layarnya sendiri,
 * tanpa mengubah route maupun cara layar dipanggil di sini.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppNavGraph(startDestination: String) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Dibuat di level activity (seperti versi sebelumnya): Login & Register berbagi
    // AuthViewModel, Laporan Saya & Form Report berbagi ReportFormViewModel.
    val authViewModel: AuthViewModel = viewModel()
    val reportViewModel: ReportFormViewModel = viewModel()

    // Logout: hapus sesi lalu buka ulang activity dari awal, sehingga semua
    // ViewModel (termasuk data milik akun sebelumnya) ikut dibuang.
    val onLogout: () -> Unit = {
        scope.launch {
            SessionManager(context).clearSession()
            val activity = context as? Activity ?: return@launch
            activity.startActivity(
                Intent(activity, activity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
            activity.finish()
        }
    }

    Scaffold(
        // Inset sistem ditangani oleh Scaffold milik tiap layar.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (currentRoute in Routes.bottomTabs) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
        ) {
            // ---------- Login (bersama)
            composable(Routes.LOGIN) {
                LoginScreen(
                    viewModel = authViewModel,
                    onRegisterClick = { navController.navigate(Routes.REGISTER) },
                    onLoginSuccess = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.LOGIN) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Routes.REGISTER) {
                RegisterScreen(
                    viewModel = authViewModel,
                    onLoginClick = { navController.popBackStack() },
                    onRegisterSuccess = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.LOGIN) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            // ---------- UC2: Mencari & melihat report (stub, diganti PIC UC2)
            composable(Routes.HOME) {
                HomeScreen(
                    onOpenDetail = { reportId -> navController.navigate(Routes.detail(reportId)) },
                    onLogout = onLogout
                )
            }

            composable(
                route = Routes.DETAIL,
                arguments = listOf(navArgument(Routes.ARG_REPORT_ID) { type = NavType.StringType })
            ) { entry ->
                val reportId = entry.arguments?.getString(Routes.ARG_REPORT_ID).orEmpty()
                val claimSent by entry.savedStateHandle
                    .getStateFlow(Routes.KEY_CLAIM_SENT, false)
                    .collectAsState()

                ReportDetailScreen(
                    reportId = reportId,
                    claimSent = claimSent,
                    onClaimSentShown = { entry.savedStateHandle[Routes.KEY_CLAIM_SENT] = false },
                    onClaim = { navController.navigate(Routes.claimForm(reportId)) },
                    onBack = { navController.popBackStack() }
                )
            }

            // ---------- UC1: Membuat report
            composable(Routes.MY_REPORTS) {
                MyReportsScreen(
                    viewModel = reportViewModel,
                    onAddClick = { navController.navigate(Routes.REPORT_FORM) }
                )
            }

            composable(Routes.REPORT_FORM) {
                ReportFormScreen(
                    viewModel = reportViewModel,
                    onBack = { navController.popBackStack() },
                    onReportCreated = {
                        navController.popBackStack()
                        reportViewModel.loadMyReports()
                    }
                )
            }

            // ---------- UC3: Mengajukan klaim
            composable(
                route = Routes.CLAIM_FORM,
                arguments = listOf(navArgument(Routes.ARG_REPORT_ID) { type = NavType.StringType })
            ) {
                ClaimFormScreen(
                    onSubmitted = {
                        // Kirim hasil ke layar sebelumnya (Detail Report milik UC2).
                        navController.previousBackStackEntry
                            ?.savedStateHandle
                            ?.set(Routes.KEY_CLAIM_SENT, true)
                        navController.popBackStack()
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.CLAIMS) {
                ClaimsScreen(onLogout = onLogout)
            }
        }
    }
}
