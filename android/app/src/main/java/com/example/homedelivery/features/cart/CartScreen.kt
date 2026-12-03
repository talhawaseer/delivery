package com.example.homedelivery.features.cart

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.homedelivery.features.catalogue.ProductImage

@Composable
fun CartScreen(viewModel: CartViewModel, onBackToCatalogue: () -> Unit, onCheckout: () -> Unit = {}) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CartContent(
        state = state,
        onBackToCatalogue = onBackToCatalogue,
        onIncrease = viewModel::increase,
        onDecrease = viewModel::decrease,
        onRemove = viewModel::remove,
        onRetryRestore = viewModel::restore,
        onCheckout = onCheckout,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartContent(
    state: CartUiState,
    onBackToCatalogue: () -> Unit,
    onIncrease: (Int) -> Unit,
    onDecrease: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onRetryRestore: () -> Unit = {},
    onCheckout: () -> Unit = {},
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cart (${state.itemCount})") },
                navigationIcon = { TextButton(onClick = onBackToCatalogue) { Text("Catalogue") } },
            )
        },
    ) { padding ->
        when {
            state.isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state.items.isEmpty() && state.storageError != null -> EmptyCartRecovery(state.storageError, onRetryRestore, onBackToCatalogue, Modifier.padding(padding))
            state.items.isEmpty() -> EmptyCart(onBackToCatalogue, Modifier.padding(padding))
            else -> CartBody(state, padding, onIncrease, onDecrease, onRemove, onRetryRestore, onCheckout)
        }
    }
}

@Composable
private fun CartBody(
    state: CartUiState,
    padding: PaddingValues,
    onIncrease: (Int) -> Unit,
    onDecrease: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onRetryRestore: () -> Unit,
    onCheckout: () -> Unit,
) {
    LazyColumn(
        Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.storageError != null) item { StorageError(state.storageError, onRetryRestore) }
        if (state.feedback != null) item { Text(state.feedback, color = MaterialTheme.colorScheme.primary) }
        items(state.items, key = { it.productId }) { item ->
            CartItemRow(item, onIncrease, onDecrease, onRemove)
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Items: ${state.itemCount}")
                    Text("Subtotal", style = MaterialTheme.typography.titleMedium)
                    Text("PKR ${state.subtotal.toCurrencyString()}", style = MaterialTheme.typography.headlineSmall)
                    Text("Local estimate; final pricing is validated by the backend.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Button(onClick = onCheckout, Modifier.fillMaxWidth()) { Text("Continue to checkout") }
        }
    }
}

@Composable
private fun CartItemRow(
    item: CartItem,
    onIncrease: (Int) -> Unit,
    onDecrease: (Int) -> Unit,
    onRemove: (Int) -> Unit,
) {
    Card(Modifier.fillMaxWidth().semantics { contentDescription = "Cart item ${item.name}" }) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            ProductImageSnapshot(item)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium)
                Text("PKR ${item.unitPrice}", style = MaterialTheme.typography.bodyMedium)
                Text("PKR ${item.subtotalDecimal().toCurrencyString()}", style = MaterialTheme.typography.bodyLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onDecrease(item.productId) }, modifier = Modifier.semantics { contentDescription = "Decrease ${item.name}" }) { Text("−") }
                    Text(item.quantity.toString(), modifier = Modifier.semantics { contentDescription = "Quantity ${item.name}" })
                    TextButton(onClick = { onIncrease(item.productId) }, modifier = Modifier.semantics { contentDescription = "Increase ${item.name}" }) { Text("+") }
                    TextButton(onClick = { onRemove(item.productId) }) { Text("Remove") }
                }
            }
        }
    }
}

@Composable
private fun ProductImageSnapshot(item: CartItem) {
    val product = com.example.homedelivery.features.catalogue.data.ProductDto(
        id = item.productId,
        name = item.name,
        price = item.unitPrice,
        imageUrl = item.imageUrl,
        categoryId = 0,
        categoryName = item.categoryName,
        categorySlug = "",
        categoryType = "",
    )
    ProductImage(product)
}

@Composable
private fun EmptyCart(onBackToCatalogue: () -> Unit, modifier: Modifier) {
    Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Your cart is empty", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        Button(onClick = onBackToCatalogue) { Text("Browse catalogue") }
    }
}

@Composable
private fun EmptyCartRecovery(message: String, onRetry: () -> Unit, onBackToCatalogue: () -> Unit, modifier: Modifier) {
    Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Saved cart data could not be restored", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(8.dp))
        Text(message)
        Spacer(Modifier.height(12.dp))
        Button(onClick = onRetry) { Text("Retry") }
        TextButton(onClick = onBackToCatalogue) { Text("Browse catalogue") }
    }
}

@Composable
private fun StorageError(message: String, onRetry: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(message, Modifier.weight(1f))
            TextButton(onClick = onRetry) { Text("Retry") }
        }
    }
}
