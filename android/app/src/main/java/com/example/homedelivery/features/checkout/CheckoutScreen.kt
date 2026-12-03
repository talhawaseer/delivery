package com.example.homedelivery.features.checkout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.homedelivery.features.cart.CartItem
import com.example.homedelivery.features.cart.CartUiState
import com.example.homedelivery.features.cart.subtotalDecimal
import com.example.homedelivery.features.cart.toCurrencyString
import com.example.homedelivery.features.delivery.DeliveryUiState
import com.example.homedelivery.features.delivery.DeliveryViewModel
import com.example.homedelivery.core.network.customerMessage
import com.example.homedelivery.features.delivery.displayLabel
import com.example.homedelivery.features.order.OrderSubmissionState
import com.example.homedelivery.features.order.OrderViewModel
import androidx.compose.runtime.LaunchedEffect

@Composable
fun CheckoutScreen(
    viewModel: CheckoutViewModel,
    cartState: CartUiState,
    deliveryViewModel: DeliveryViewModel,
    orderViewModel: OrderViewModel,
    onBackToCart: () -> Unit,
    onOrderConfirmed: () -> Unit,
    onClearCart: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val deliveryState by deliveryViewModel.uiState.collectAsStateWithLifecycle()
    val orderState by orderViewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(orderState) {
        if (orderState is OrderSubmissionState.Success) onOrderConfirmed()
    }
    CheckoutContent(
        state = state,
        cartState = cartState,
        deliveryState = deliveryState,
        orderState = orderState,
        onBackToCart = onBackToCart,
        onFullNameChange = viewModel::updateFullName,
        onPhoneChange = viewModel::updatePhone,
        onEmailChange = viewModel::updateEmail,
        onAddressChange = viewModel::updateAddress,
        onAreaChange = viewModel::updateArea,
        onPaymentMethodSelected = viewModel::selectPaymentMethod,
        onValidate = viewModel::validate,
        onRetryDelivery = deliveryViewModel::refresh,
        onZoneSelected = deliveryViewModel::selectZone,
        onSlotSelected = deliveryViewModel::selectSlot,
        onSubmit = {
            if (viewModel.validate()) orderViewModel.submit(state, deliveryState, cartState.items, onClearCart)
        },
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun CheckoutContent(
    state: CheckoutFormState,
    cartState: CartUiState,
    deliveryState: DeliveryUiState = DeliveryUiState(),
    onBackToCart: () -> Unit,
    onFullNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onAddressChange: (String) -> Unit,
    onAreaChange: (String) -> Unit,
    onValidate: () -> Boolean,
    orderState: OrderSubmissionState = OrderSubmissionState.Ready,
    onSubmit: () -> Unit = {},
    onPaymentMethodSelected: (PaymentMethod) -> Unit = {},
    onRetryDelivery: () -> Unit = {},
    onZoneSelected: (Int) -> Unit = {},
    onSlotSelected: (Int) -> Unit = {},
) {
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Checkout") },
            navigationIcon = { TextButton(onClick = onBackToCart) { Text("Cart") } },
        )
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).testTag("checkout_content"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Text("Review your cart", style = MaterialTheme.typography.headlineSmall) }
            if (cartState.isLoading) {
                item {
                    androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.padding(end = 12.dp).size(24.dp), strokeWidth = 2.dp)
                        Text("Restoring your cart…")
                    }
                }
            } else if (cartState.items.isEmpty() && cartState.storageError != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Your saved cart could not be restored. Return to the cart screen to retry.", color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = onBackToCart) { Text("Return to cart") }
                    }
                }
            } else if (cartState.items.isEmpty()) {
                item { Text("Your cart is empty. Return to the catalogue to add products.") }
            }
            if (cartState.storageError != null && cartState.items.isNotEmpty()) {
                item { Text("Some cart changes could not be saved locally.", color = MaterialTheme.colorScheme.error) }
            }
            items(cartState.items, key = { it.productId }) { CartSummaryRow(it) }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Local subtotal", style = MaterialTheme.typography.titleMedium)
                        Text("PKR ${cartState.subtotal.toCurrencyString()}", style = MaterialTheme.typography.headlineSmall)
                        Text("Provisional estimate. Final pricing, fees, stock and totals are validated by the backend.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item { Text("Delivery details", style = MaterialTheme.typography.headlineSmall) }
            item {
                DeliverySelection(
                    state = deliveryState,
                    onRetry = onRetryDelivery,
                    onZoneSelected = onZoneSelected,
                    onSlotSelected = onSlotSelected,
                )
            }
            item {
                PaymentMethodSelection(
                    selected = state.paymentMethod,
                    error = state.errors[CheckoutField.PaymentMethod],
                    onSelected = onPaymentMethodSelected,
                )
            }
            item { CheckoutField("Full name", state.fullName, state.errors[CheckoutField.FullName], onFullNameChange) }
            item { CheckoutField("Phone number", state.phone, state.errors[CheckoutField.Phone], onPhoneChange, KeyboardType.Phone) }
            item { CheckoutField("Email (optional)", state.email, state.errors[CheckoutField.Email], onEmailChange, KeyboardType.Email) }
            item { CheckoutField("Delivery address", state.address, state.errors[CheckoutField.Address], onAddressChange, singleLine = false) }
            item { CheckoutField("Delivery area", state.area, state.errors[CheckoutField.Area], onAreaChange) }
            item {
                Button(onClick = { onValidate() }, Modifier.fillMaxWidth()) { Text("Review details") }
            }
            item {
                when (orderState) {
                    OrderSubmissionState.Submitting -> Text("Submitting order…")
                    is OrderSubmissionState.Failure -> SubmissionProblem(orderState.message, onSubmit)
                    is OrderSubmissionState.Uncertain -> SubmissionProblem(orderState.message, onSubmit)
                    else -> Button(
                        onClick = onSubmit,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !cartState.isLoading && cartState.items.isNotEmpty(),
                    ) { Text("Place order") }
                }
            }
            if (state.message != null) item { Text(state.message, color = MaterialTheme.colorScheme.primary) }
            item { Text("The backend validates prices, stock and delivery availability when an order is submitted.", style = MaterialTheme.typography.bodySmall) }
        }
    }
}

@Composable
private fun SubmissionProblem(message: String, onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(message, color = MaterialTheme.colorScheme.error)
        Button(onClick = onRetry, Modifier.fillMaxWidth()) { Text("Retry manually") }
    }
}

@Composable
private fun PaymentMethodSelection(
    selected: PaymentMethod?,
    error: String?,
    onSelected: (PaymentMethod) -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Payment method", style = MaterialTheme.typography.titleMedium)
            PaymentMethod.values().forEach { method ->
                TextButton(onClick = { onSelected(method) }, Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth()) {
                        Text(if (selected == method) "✓ ${method.title}" else method.title)
                        Text(method.description, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
            Text("Payment selection is provisional until the backend validates a future order submission.", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun DeliverySelection(
    state: DeliveryUiState,
    onRetry: () -> Unit,
    onZoneSelected: (Int) -> Unit,
    onSlotSelected: (Int) -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Delivery zone", style = MaterialTheme.typography.titleMedium)
            when {
                state.isLoading -> Text("Loading delivery zones and slots…")
                state.zoneError != null -> {
                    Text(state.zoneError.customerMessage(), color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onRetry) { Text("Retry") }
                }
                state.zones.isEmpty() -> Text("No delivery zones are currently available.")
                else -> state.zones.forEach { zone ->
                    TextButton(onClick = { onZoneSelected(zone.id) }) {
                        Text(if (zone.id == state.selectedZoneId) "✓ ${zone.name}" else zone.name)
                    }
                }
            }
            Text("Delivery slot", style = MaterialTheme.typography.titleMedium)
            when {
                state.isLoading -> Unit
                state.slotError != null -> {
                    Text(state.slotError.customerMessage(), color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onRetry) { Text("Retry") }
                }
                state.slots.isEmpty() -> Text("No delivery slots are currently available.")
                else -> state.slots.forEach { slot ->
                    TextButton(onClick = { onSlotSelected(slot.id) }) {
                        Text(if (slot.id == state.selectedSlotId) "✓ ${slot.displayLabel()}" else slot.displayLabel())
                    }
                }
            }
            Text("Availability and eligibility are validated by the backend during checkout.", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun CheckoutField(
    label: String,
    value: String,
    error: String?,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = singleLine,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun CartSummaryRow(item: CartItem) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text("${item.name} × ${item.quantity}", style = MaterialTheme.typography.titleMedium)
            Text("PKR ${item.subtotalDecimal().toCurrencyString()}")
        }
    }
}
