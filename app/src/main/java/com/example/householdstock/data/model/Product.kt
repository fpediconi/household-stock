package com.example.householdstock.data.model

data class Product(
    val id: String = "",
    val name: String = "",
    val quantity: Double = 0.0,
    val minQuantity: Double = 1.0,
    val unit: String = "u",
    val location: String = "",
    val tags: List<String> = emptyList(),
    val barcode: String? = null,
    val updatedAt: com.google.firebase.Timestamp? = null,
    val updatedBy: String? = null
) {
    val isNeeded get() = quantity <= minQuantity
}
