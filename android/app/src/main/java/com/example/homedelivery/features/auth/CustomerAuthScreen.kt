package com.example.homedelivery.features.auth

import android.util.Patterns
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private enum class AuthFormMode { Login, Register }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerAuthScreen(viewModel: CustomerAuthViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var mode by remember { mutableStateOf(AuthFormMode.Login) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }

    Scaffold(topBar = { TopAppBar(title = { Text("Customer account") }, navigationIcon = { TextButton(onClick = onBack) { Text("Back") } }) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (val session = state.session) {
                is CustomerSessionState.SignedIn -> {
                    Text("Signed in", style = MaterialTheme.typography.headlineSmall)
                    Text(session.customer.email, style = MaterialTheme.typography.bodyLarge)
                    Button(onClick = viewModel::refreshSession, enabled = !state.isWorking, modifier = Modifier.fillMaxWidth()) {
                        Text("Refresh session")
                    }
                    Button(onClick = viewModel::logout, enabled = !state.isWorking, modifier = Modifier.fillMaxWidth()) {
                        if (state.isWorking) CircularProgressIndicator()
                        else Text("Sign out")
                    }
                }
                else -> {
                    Text(if (mode == AuthFormMode.Login) "Sign in" else "Create account", style = MaterialTheme.typography.headlineSmall)
                    if (session is CustomerSessionState.Checking) CircularProgressIndicator()
                    if (session is CustomerSessionState.SessionExpired) {
                        Text("Your session expired. Sign in again.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (session is CustomerSessionState.Unavailable) {
                        Text("We could not check your session. You can retry or continue as a guest.")
                        TextButton(onClick = viewModel::refreshSession, enabled = !state.isWorking) { Text("Retry session check") }
                    }
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; inputError = null },
                        label = { Text("Email") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        enabled = !state.isWorking,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; inputError = null },
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        enabled = !state.isWorking,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    inputError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Button(
                        onClick = {
                            if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() || password.isEmpty()) {
                                inputError = "Enter a valid email and password."
                            } else {
                                inputError = null
                                if (mode == AuthFormMode.Login) viewModel.login(email, password)
                                else viewModel.register(email, password)
                                password = ""
                            }
                        },
                        enabled = !state.isWorking,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (state.isWorking) CircularProgressIndicator()
                        else Text(if (mode == AuthFormMode.Login) "Sign in" else "Create account")
                    }
                    Row {
                        Text(if (mode == AuthFormMode.Login) "Need an account?" else "Already registered?")
                        TextButton(onClick = {
                            mode = if (mode == AuthFormMode.Login) AuthFormMode.Register else AuthFormMode.Login
                            inputError = null
                            password = ""
                        }, enabled = !state.isWorking) {
                            Text(if (mode == AuthFormMode.Login) "Register" else "Sign in")
                        }
                    }
                    Text("You can browse and place a guest order without signing in.", style = MaterialTheme.typography.bodySmall)
                }
            }
            state.message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
}
