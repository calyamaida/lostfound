package com.example.lostfound

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.lostfound.core.SessionManager
import com.example.lostfound.navigation.Routes
import com.example.lostfound.ui.auth.AuthViewModel
import com.example.lostfound.ui.auth.LoginScreen
import com.example.lostfound.ui.auth.RegisterScreen
import com.example.lostfound.ui.browse.BrowseViewModel
import com.example.lostfound.ui.browse.ClaimFormPlaceholderScreen
import com.example.lostfound.ui.browse.ClaimsPlaceholderScreen
import com.example.lostfound.ui.browse.HomeScreen
import com.example.lostfound.ui.browse.ReportDetailScreen
import com.example.lostfound.ui.report.MyReportsScreen
import com.example.lostfound.ui.report.ReportFormScreen
import com.example.lostfound.ui.report.ReportFormViewModel
import com.example.lostfound.ui.theme.LostfoundTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            LostfoundTheme {
                val navController = rememberNavController()
                val authViewModel: AuthViewModel = viewModel()
                val reportViewModel: ReportFormViewModel = viewModel()
                val browseViewModel: BrowseViewModel = viewModel()

                var startDestination by remember { mutableStateOf<String?>(null) }

                LaunchedEffect(Unit) {
                    val session = SessionManager(applicationContext).getSession()
                    startDestination = if (session == null) Routes.LOGIN else Routes.HOME
                }

                if (startDestination == null) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                } else {
                    fun navigateTopLevel(route: String) {
                        navController.navigate(route) {
                            popUpTo(Routes.HOME) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = startDestination!!
                    ) {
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

                        // UC2: Beranda, pencarian, filter, dan daftar report.
                        composable(Routes.HOME) {
                            HomeScreen(
                                viewModel = browseViewModel,
                                onOpenDetail = { reportId ->
                                    navController.navigate(Routes.detail(reportId))
                                },
                                onMyReportsClick = { navigateTopLevel(Routes.MY_REPORTS) },
                                onClaimsClick = { navigateTopLevel(Routes.CLAIMS) }
                            )
                        }

                        // UC2: detail report. Tombol klaim diteruskan ke route UC3.
                        composable(
                            route = Routes.DETAIL,
                            arguments = listOf(navArgument("reportId") { type = NavType.StringType })
                        ) { entry ->
                            val reportId = entry.arguments?.getString("reportId").orEmpty()
                            ReportDetailScreen(
                                reportId = reportId,
                                onBack = { navController.popBackStack() },
                                onClaim = { navController.navigate(Routes.claimForm(reportId)) }
                            )
                        }

                        composable(Routes.MY_REPORTS) {
                            MyReportsScreen(
                                viewModel = reportViewModel,
                                onAddClick = { navController.navigate(Routes.REPORT_FORM) },
                                onHomeClick = { navigateTopLevel(Routes.HOME) },
                                onClaimsClick = { navigateTopLevel(Routes.CLAIMS) }
                            )
                        }

                        composable(Routes.REPORT_FORM) {
                            ReportFormScreen(
                                viewModel = reportViewModel,
                                onBack = { navController.popBackStack() },
                                onReportCreated = {
                                    navController.popBackStack()
                                    reportViewModel.loadMyReports()
                                    browseViewModel.refresh()
                                }
                            )
                        }

                        // Placeholder sementara; diganti layar UC3 saat branch UC3 digabung.
                        composable(Routes.CLAIMS) {
                            ClaimsPlaceholderScreen(
                                onHomeClick = { navigateTopLevel(Routes.HOME) },
                                onMyReportsClick = { navigateTopLevel(Routes.MY_REPORTS) }
                            )
                        }

                        composable(
                            route = Routes.CLAIM_FORM,
                            arguments = listOf(navArgument("reportId") { type = NavType.StringType })
                        ) { entry ->
                            ClaimFormPlaceholderScreen(
                                reportId = entry.arguments?.getString("reportId").orEmpty(),
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
