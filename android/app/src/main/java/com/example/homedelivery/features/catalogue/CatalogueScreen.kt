package com.example.homedelivery.features.catalogue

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import com.example.homedelivery.core.network.customerMessage
import com.example.homedelivery.features.catalogue.data.ProductDto

@Composable
fun CatalogueScreen(
    viewModel: CatalogueViewModel,
    onOpenAbout: () -> Unit,
    onProductSelected: (Int) -> Unit = {},
    cartItemCount: Int = 0,
    onCartClick: () -> Unit = {},
    onAddToCart: (ProductDto) -> Unit = {},
    onLookupOrder: () -> Unit = {},
    onOpenAccount: () -> Unit = {},
    isCustomerSignedIn: Boolean = false,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CatalogueContent(
        state = state,
        onRetry = viewModel::refresh,
        onCategorySelected = viewModel::selectCategory,
        onLoadMore = viewModel::loadNextProducts,
        onOpenAbout = onOpenAbout,
        onProductSelected = onProductSelected,
        cartItemCount = cartItemCount,
        onCartClick = onCartClick,
        onAddToCart = onAddToCart,
        onLookupOrder = onLookupOrder,
        onOpenAccount = onOpenAccount,
        isCustomerSignedIn = isCustomerSignedIn,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogueContent(
    state: CatalogueUiState,
    onRetry: () -> Unit,
    onCategorySelected: (String?) -> Unit,
    onLoadMore: () -> Unit,
    onOpenAbout: () -> Unit = {},
    onProductSelected: (Int) -> Unit = {},
    cartItemCount: Int = 0,
    onCartClick: () -> Unit = {},
    onAddToCart: (ProductDto) -> Unit = {},
    onLookupOrder: () -> Unit = {},
    onOpenAccount: () -> Unit = {},
    isCustomerSignedIn: Boolean = false,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Catalogue") },
                actions = {
                    TextButton(onClick = onCartClick) { Text("Cart ($cartItemCount)") }
                    TextButton(onClick = onLookupOrder) { Text("Find order") }
                    TextButton(onClick = onOpenAccount) { Text(if (isCustomerSignedIn) "Account" else "Sign in") }
                    TextButton(onClick = onOpenAbout) { Text("About") }
                },
            )
        },
    ) { padding ->
        when {
            state.isLoading && state.products.isEmpty() && state.categories.isEmpty() -> LoadingState(Modifier.padding(padding))
            state.error != null && state.products.isEmpty() && state.categories.isEmpty() -> ErrorState(state.error.customerMessage(), onRetry, Modifier.padding(padding))
            else -> CatalogueBody(state, padding, onRetry, onCategorySelected, onLoadMore, onProductSelected, onAddToCart)
        }
    }
}

@Composable
private fun CatalogueBody(
    state: CatalogueUiState,
    padding: PaddingValues,
    onRetry: () -> Unit,
    onCategorySelected: (String?) -> Unit,
    onLoadMore: () -> Unit,
    onProductSelected: (Int) -> Unit,
    onAddToCart: (ProductDto) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.paginationError != null) {
            item { ErrorBanner(state.paginationError.customerMessage(), onLoadMore) }
        } else if (state.error != null) {
            item { ErrorBanner(state.error.customerMessage(), onRetry) }
        }
        item {
            CategorySelector(
                categories = state.categories,
                selectedCategorySlug = state.selectedCategorySlug,
                onCategorySelected = onCategorySelected,
            )
        }
        if (state.categories.isEmpty() && state.categoryError == null) {
            item { EmptyState("No categories are available right now.") }
        }
        if (state.visibleProducts.isEmpty() && state.productsError == null) {
            item { EmptyState("No products are available in this category.") }
        } else {
            items(state.visibleProducts, key = { it.id }) { product ->
                ProductCard(product, onClick = { onProductSelected(product.id) }, onAddToCart = { onAddToCart(product) })
            }
        }
        if (state.nextProductPage != null && state.selectedCategorySlug == null) {
            item {
                Button(
                    onClick = onLoadMore,
                    enabled = !state.isLoadingMore,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (state.isLoadingMore) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text("Load more products")
                }
            }
        }
    }
}

@Composable
private fun CategorySelector(
    categories: List<com.example.homedelivery.features.catalogue.data.CategoryDto>,
    selectedCategorySlug: String?,
    onCategorySelected: (String?) -> Unit,
) {
    Column {
        Text("Browse categories", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = selectedCategorySlug == null,
                    onClick = { onCategorySelected(null) },
                    label = { Text("All") },
                )
            }
            items(categories, key = { it.id }) { category ->
                FilterChip(
                    selected = selectedCategorySlug == category.slug,
                    onClick = { onCategorySelected(category.slug) },
                    label = { Text(category.name) },
                )
            }
        }
    }
}

@Composable
private fun ProductCard(product: ProductDto, onClick: () -> Unit, onAddToCart: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Product ${product.name}" },
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            ProductImage(product)
            Column(Modifier.padding(start = 12.dp)) {
                Text(product.name, style = MaterialTheme.typography.titleMedium)
                Text("PKR ${product.price}", style = MaterialTheme.typography.bodyLarge)
                if (product.description.isNotBlank()) {
                    Text(product.description, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                }
                TextButton(onClick = onAddToCart) { Text("Add to cart") }
            }
        }
    }
}

@Composable
private fun LoadingState(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun ErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(message, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(12.dp))
        Button(onClick = onRetry) { Text("Retry") }
    }
}

@Composable
private fun ErrorBanner(message: String, onRetry: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(message, Modifier.weight(1f))
            TextButton(onClick = onRetry) { Text("Retry") }
        }
    }
}

@Composable
private fun EmptyState(message: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
        Text(message, style = MaterialTheme.typography.bodyLarge)
    }
}
