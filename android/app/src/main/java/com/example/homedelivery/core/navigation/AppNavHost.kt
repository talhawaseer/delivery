package com.example.homedelivery.core.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.homedelivery.features.about.AboutScreen
import com.example.homedelivery.features.home.HomeScreen

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = AppDestination.Home.route) {
        composable(AppDestination.Home.route) { HomeScreen(onOpenAbout = { navController.navigate(AppDestination.About.route) }) }
        composable(AppDestination.About.route) { AboutScreen(onBack = { navController.popBackStack() }) }
    }
}
