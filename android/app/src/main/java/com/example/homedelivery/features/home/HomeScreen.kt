package com.example.homedelivery.features.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun HomeScreen(onOpenAbout: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("Home Delivery", style = MaterialTheme.typography.headlineLarge)
        Text("Your local delivery app foundation is ready.", modifier = Modifier.padding(top = 8.dp, bottom = 24.dp))
        Button(onClick = onOpenAbout) { Text("About this app") }
    }
}
