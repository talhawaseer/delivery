package com.example.homedelivery.features.about

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun AboutScreen(onBack: () -> Unit) {
    Column(Modifier.padding(24.dp)) {
        Text("About Home Delivery")
        Text("Customer features will be added in later Android tasks.", modifier = Modifier.padding(vertical = 16.dp))
        Button(onClick = onBack) { Text("Back") }
    }
}
