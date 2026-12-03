package com.example.homedelivery.features.catalogue

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.homedelivery.features.catalogue.data.ProductDto

@Composable
fun ProductImage(product: ProductDto, modifier: Modifier = Modifier.size(88.dp)) {
    var imageFailed by remember(product.imageUrl) { mutableStateOf(false) }
    if (product.imageUrl.isBlank() || imageFailed) {
        Box(modifier, contentAlignment = Alignment.Center) { Text("No image") }
    } else {
        AsyncImage(
            model = product.imageUrl,
            contentDescription = product.name,
            contentScale = ContentScale.Crop,
            modifier = modifier,
            onError = { imageFailed = true },
        )
    }
}
