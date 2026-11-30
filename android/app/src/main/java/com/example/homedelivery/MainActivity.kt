package com.example.homedelivery

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.homedelivery.core.navigation.AppNavHost
import com.example.homedelivery.core.ui.HomeDeliveryTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            HomeDeliveryTheme { AppNavHost() }
        }
    }
}
