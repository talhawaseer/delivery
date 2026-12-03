package com.example.homedelivery.features.order

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun OrderConfirmationScreen(order: OrderResponseDto, onBackToCatalogue: () -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text("Order confirmed") }) }) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Text("Thank you for your order", style = MaterialTheme.typography.headlineSmall) }
            item { Text("Reference: ${order.publicReference}", style = MaterialTheme.typography.titleMedium) }
            item { Text("Status: ${order.status}") }
            item { Text("Payment: ${order.paymentMethod} (${order.paymentState})") }
            items(order.items) { item ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("${item.productName} × ${item.quantity}")
                        Text("${order.currency} ${item.lineTotal}")
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Server totals", style = MaterialTheme.typography.titleMedium)
                        Text("Subtotal: ${order.currency} ${order.subtotal}")
                        Text("Delivery fee: ${order.currency} ${order.deliveryFee}")
                        Text("Tax: ${order.currency} ${order.taxAmount}")
                        Text("Total: ${order.currency} ${order.grandTotal}", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            item { Text("Payment is not necessarily completed; the payment state is ${order.paymentState}.", style = MaterialTheme.typography.bodySmall) }
            item { TextButton(onClick = onBackToCatalogue) { Text("Back to catalogue") } }
        }
    }
}
