package com.example.homedelivery.features.catalogue

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun ProductDetailsScreen(
    viewModel: ProductDetailsViewModel,
    onBack: () -> Unit,
    onAddToCart: (com.example.homedelivery.features.catalogue.data.ProductDto) -> Unit = {},
    cartItemCount: Int = 0,
    onCartClick: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ProductDetailsContent(state, onBack, viewModel::load, onAddToCart, cartItemCount, onCartClick)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailsContent(
    state: ProductDetailsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onAddToCart: (com.example.homedelivery.features.catalogue.data.ProductDto) -> Unit = {},
    cartItemCount: Int = 0,
    onCartClick: () -> Unit = {},
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Product details") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
                actions = { TextButton(onClick = onCartClick) { Text("Cart ($cartItemCount)") } },
            )
        },
    ) { padding ->
        when {
            state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state.error != null -> ProductDetailsError(state.error.productDetailsMessage(), onRetry, Modifier.padding(padding))
            state.product != null -> ProductDetailsBody(state.product, Modifier.padding(padding), onAddToCart)
        }
    }
}

@Composable
private fun ProductDetailsBody(
    product: com.example.homedelivery.features.catalogue.data.ProductDto,
    modifier: Modifier,
    onAddToCart: (com.example.homedelivery.features.catalogue.data.ProductDto) -> Unit,
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ProductImage(product, Modifier.fillMaxWidth().height(240.dp))
        Text(product.name, style = MaterialTheme.typography.headlineSmall)
        Text("PKR ${product.price}", style = MaterialTheme.typography.titleLarge)
        Text(product.categoryName, style = MaterialTheme.typography.labelLarge)
        if (product.description.isNotBlank()) Text(product.description, style = MaterialTheme.typography.bodyLarge)
        Button(onClick = { onAddToCart(product) }, modifier = Modifier.fillMaxWidth()) { Text("Add to cart") }
    }
}

@Composable
private fun ProductDetailsError(message: String, onRetry: () -> Unit, modifier: Modifier) {
    Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(message, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(12.dp))
        Button(onClick = onRetry) { Text("Retry") }
    }
}

