package com.example.homedelivery.features.checkout

enum class PaymentMethod(val wireValue: String, val title: String, val description: String) {
    Cod("cod", "Cash on delivery", "Pay when your order is delivered."),
    BankTransfer("bank_transfer", "Bank transfer", "Transfer payment using the instructions provided by the service. Receipt verification is handled separately.");
}
