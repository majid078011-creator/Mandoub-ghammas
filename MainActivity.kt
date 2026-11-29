package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.data.notifications.OrderNotificationHelper
import com.example.di.AppContainer
import com.example.ui.navigation.AppNavHost
import com.example.ui.theme.MandoobGhammasTheme
import com.example.ui.theme.ObsidianBlack

class MainActivity : ComponentActivity() {
    private var pendingNotificationOrderId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingNotificationOrderId = intent?.getStringExtra(OrderNotificationHelper.EXTRA_ORDER_ID)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val container = AppContainer.getInstance(applicationContext)

        setContent {
            MandoobGhammasTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = ObsidianBlack
                ) {
                    AppNavHost(
                        container = container,
                        pendingNotificationOrderId = pendingNotificationOrderId,
                        onNotificationOrderConsumed = { pendingNotificationOrderId = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val orderId = intent.getStringExtra(OrderNotificationHelper.EXTRA_ORDER_ID)
        if (!orderId.isNullOrBlank()) {
            pendingNotificationOrderId = orderId
        }
    }
}
