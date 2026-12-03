package com.example.homedelivery.features.order

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun GuestOrderLookupScreen(viewModel: GuestOrderLookupViewModel, onBack: () -> Unit) {
    val form by viewModel.form.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val repository = remember { viewModel }
    val receiptViewModel: ReceiptUploadViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
        factory = ReceiptUploadViewModel.factory((viewModel as? GuestOrderLookupViewModel)?.let { it.receiptRepository() } ?: error("Receipt repository unavailable")),
    )
    val uploadState by receiptViewModel.state.collectAsStateWithLifecycle()
    var selectedFile by remember { mutableStateOf<ReceiptFileInfo?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val cursor = context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME, android.provider.OpenableColumns.SIZE), null, null, null)
                val (name, size) = cursor?.use { c -> if (c.moveToFirst()) c.getString(0) to (if (c.isNull(1)) -1L else c.getLong(1)) else null to -1L } ?: (null to -1L)
                val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
                if (name != null && size >= 0) selectedFile = ReceiptFileInfo(name, mime, size) { context.contentResolver.openInputStream(uri) }
            }
        }
    }
    LaunchedEffect(state) {
        val currentState = state
        val order = when (currentState) {
            is GuestOrderLookupState.Success -> currentState.order
            is GuestOrderLookupState.RefreshFailure -> currentState.order
            else -> null
        }
        if (order != null) receiptViewModel.updatePaymentState(order.paymentState)
    }
    GuestOrderLookupContent(
        form, state, onBack, viewModel::updateReference, viewModel::updatePhone, viewModel::lookup,
        viewModel::reset, viewModel::refresh,
        onSelectReceipt = { picker.launch(arrayOf("image/jpeg", "image/png", "application/pdf")) },
        selectedFile = selectedFile,
        onClearReceipt = { selectedFile = null },
        uploadState = uploadState,
        onUploadReceipt = { file -> viewModel.uploadReceipt(file, receiptViewModel) },
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun GuestOrderLookupContent(
    form: GuestOrderLookupForm,
    state: GuestOrderLookupState,
    onBack: () -> Unit,
    onReferenceChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onLookup: () -> Unit,
    onReset: () -> Unit,
    onRefresh: () -> Unit = {},
    selectedFile: ReceiptFileInfo? = null,
    onSelectReceipt: () -> Unit = {},
    onClearReceipt: () -> Unit = {},
    uploadState: ReceiptUploadState = ReceiptUploadState.Ready,
    onUploadReceipt: (ReceiptFileInfo) -> Unit = {},
) {
    Scaffold(topBar = {
        TopAppBar(title = { Text("Find an order") }, navigationIcon = { TextButton(onClick = onBack) { Text("Back") } })
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("guest_lookup_content"), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Text("Guest order lookup", style = MaterialTheme.typography.headlineSmall) }
            item { Text("Enter the order reference and the phone number used at checkout. These are sent only to the backend for verification.", style = MaterialTheme.typography.bodyMedium) }
            item {
                OutlinedTextField(form.publicReference, onReferenceChange, label = { Text("Order reference") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            item {
                OutlinedTextField(form.phone, onPhoneChange, label = { Text("Phone number") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            if (form.error != null) item { Text(form.error, color = MaterialTheme.colorScheme.error) }
            item {
                when (state) {
                    GuestOrderLookupState.Loading -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { CircularProgressIndicator() }
                    is GuestOrderLookupState.Failure -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(state.message, color = MaterialTheme.colorScheme.error)
                        Button(onClick = onLookup, Modifier.fillMaxWidth()) { Text("Try again") }
                    }
                    is GuestOrderLookupState.Success -> OrderLookupResult(state.order, onReset, onRefresh, selectedFile, onSelectReceipt, onClearReceipt, uploadState, onUploadReceipt)
                    is GuestOrderLookupState.RefreshFailure -> OrderLookupResult(state.order, onReset, onRefresh, selectedFile, onSelectReceipt, onClearReceipt, uploadState, onUploadReceipt, refreshError = state.message)
                    else -> Button(onClick = onLookup, Modifier.fillMaxWidth()) { Text("Look up order") }
                }
            }
        }
    }
}

@Composable
private fun OrderLookupResult(order: OrderResponseDto, onReset: () -> Unit, onRefresh: () -> Unit, selectedFile: ReceiptFileInfo?, onSelectReceipt: () -> Unit, onClearReceipt: () -> Unit, uploadState: ReceiptUploadState, onUploadReceipt: (ReceiptFileInfo) -> Unit, refreshError: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (refreshError != null) Text("Refresh failed: $refreshError The information below is your last successful result.", color = MaterialTheme.colorScheme.error)
        Text("Order ${order.publicReference}", style = MaterialTheme.typography.titleLarge)
        Text("Status: ${order.status.statusLabel()}")
        if (order.createdAt.isNotBlank()) Text("Date: ${order.createdAt}")
        OrderProgress(order.status)
        Text("Payment: ${order.paymentMethod} (${order.paymentState})")
        order.items.forEach { item ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("${item.productName} × ${item.quantity}")
                    Text("${order.currency} ${item.lineTotal}")
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("Server totals", style = MaterialTheme.typography.titleMedium)
                Text("Subtotal: ${order.currency} ${order.subtotal}")
                Text("Delivery fee: ${order.currency} ${order.deliveryFee}")
                Text("Tax: ${order.currency} ${order.taxAmount}")
                Text("Total: ${order.currency} ${order.grandTotal}")
            }
        }
        Text("Payment is not necessarily completed; payment state is ${order.paymentState}.", style = MaterialTheme.typography.bodySmall)
        if (order.paymentMethod == "bank_transfer" && order.paymentState !in setOf("verified", "collected")) {
            ReceiptUploadControls(selectedFile, onSelectReceipt, onClearReceipt, uploadState, onUploadReceipt)
        }
        Text("Delivery zone, slot and status history are not included in the guest lookup response.", style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = onRefresh) { Text("Refresh status") }
        TextButton(onClick = onReset) { Text("Look up another order") }
    }
}

@Composable
private fun ReceiptUploadControls(file: ReceiptFileInfo?, onPick: () -> Unit, onClear: () -> Unit, state: ReceiptUploadState, onUpload: (ReceiptFileInfo) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Bank transfer receipt", style = MaterialTheme.typography.titleMedium)
        Text("Upload a JPG, JPEG, PNG or PDF up to 5 MB. Staff must verify the receipt before payment is marked verified.")
        Button(onClick = onPick, enabled = state !is ReceiptUploadState.Uploading) { Text(if (file == null) "Choose receipt" else "Replace receipt") }
        if (file != null) {
            Text("${file.displayName} · ${file.mimeType} · ${file.sizeBytes / 1024} KB")
            TextButton(onClick = onClear, enabled = state !is ReceiptUploadState.Uploading) { Text("Remove file") }
        }
        when (state) {
            ReceiptUploadState.Uploading -> CircularProgressIndicator()
            is ReceiptUploadState.Failure -> Text(state.message, color = MaterialTheme.colorScheme.error)
            is ReceiptUploadState.Success -> {
                Text("Receipt upload state: ${state.receiptState}. Payment state: ${state.paymentState ?: "refreshing"}.")
                if (state.receiptState == "pending") Text("Staff verification is still required.")
            }
            ReceiptUploadState.Ready -> Unit
        }
        Button(onClick = { file?.let(onUpload) }, enabled = file != null && state !is ReceiptUploadState.Uploading) { Text("Upload receipt") }
        if (state is ReceiptUploadState.Failure && state.uncertain) TextButton(onClick = onPick) { Text("Choose file again after refreshing status") }
    }
}

@Composable
private fun OrderProgress(status: String) {
    if (status in exceptionOrderStatuses) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("Exception status", style = MaterialTheme.typography.titleMedium)
                Text(status.statusLabel())
            }
        }
        return
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Delivery progress", style = MaterialTheme.typography.titleMedium)
            normalOrderStatuses.forEach { step ->
                val index = normalOrderStatuses.indexOf(step)
                val currentIndex = normalOrderStatuses.indexOf(status)
                val marker = when {
                    index < currentIndex -> "✓"
                    index == currentIndex -> "•"
                    else -> "○"
                }
                Text("$marker ${step.statusLabel()}")
            }
        }
    }
}
