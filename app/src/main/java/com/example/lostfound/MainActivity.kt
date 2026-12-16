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
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.lostfound.core.SessionManager
import com.example.lostfound.navigation.Routes
import com.example.lostfound.ui.auth.AuthViewModel
import com.example.lostfound.ui.auth.LoginScreen
import com.example.lostfound.ui.auth.RegisterScreen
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

                var startDestination by remember { mutableStateOf<String?>(null) }

                // Periksa sesi yang tersimpan. Jika belum ada, arahkan ke Login.
                LaunchedEffect(Unit) {
                    val session = SessionManager(applicationContext).getSession()
                    startDestination = if (session == null) {
                        Routes.LOGIN
                    } else {
                        Routes.MY_REPORTS
                    }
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
                    NavHost(
                        navController = navController,
                        startDestination = startDestination!!
                    ) {
                        composable(Routes.LOGIN) {
                            LoginScreen(
                                viewModel = authViewModel,
                                onRegisterClick = {
                                    navController.navigate(Routes.REGISTER)
                                },
                                onLoginSuccess = {
                                    navController.navigate(Routes.MY_REPORTS) {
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
                                    navController.navigate(Routes.MY_REPORTS) {
                                        popUpTo(Routes.LOGIN) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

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
                    }
                }
            }
        }
    }
}