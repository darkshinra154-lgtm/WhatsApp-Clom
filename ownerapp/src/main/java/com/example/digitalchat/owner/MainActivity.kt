package com.example.digitalchat.owner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.digitalchat.owner.data.OwnerSession
import com.example.digitalchat.owner.ui.OwnerDashboardApp
import com.example.digitalchat.owner.ui.OwnerLoginScreen
import com.example.digitalchat.owner.ui.OwnerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            OwnerTheme {
                var session by remember { mutableStateOf<OwnerSession?>(null) }
                if (session == null) {
                    OwnerLoginScreen(onAuthenticated = { session = it })
                } else {
                    OwnerDashboardApp(
                        session = session!!,
                        onSignOut = { session = null }
                    )
                }
            }
        }
    }
}
