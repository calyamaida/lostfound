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
import com.example.lostfound.core.SessionManager
import com.example.lostfound.navigation.AppNavGraph
import com.example.lostfound.navigation.Routes
import com.example.lostfound.ui.theme.LostfoundTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            LostfoundTheme {
                var startDestination by remember { mutableStateOf<String?>(null) }

                // Periksa sesi yang tersimpan. Jika belum ada, arahkan ke Login.
                LaunchedEffect(Unit) {
                    val session = SessionManager(applicationContext).getSession()
                    startDestination = if (session == null) Routes.LOGIN else Routes.HOME
                }

                val start = startDestination
                if (start == null) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                } else {
                    AppNavGraph(startDestination = start)
                }
            }
        }
    }
}
