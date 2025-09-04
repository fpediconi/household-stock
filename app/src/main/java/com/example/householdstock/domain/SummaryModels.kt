// domain/SummaryModels.kt
package com.example.householdstock.domain

data class SummaryItem(
    val id: String,
    val name: String,
    val unit: String,
    val quantity: Double,
    val minQuantity: Double,
    val state: StockState,
    val buyQty: Double,
    val location: String,
    val tags: List<String>
)

data class SummaryAggregates(
    val countAgotados: Int,
    val countPorAgotarse: Int,
    val countOk: Int,
    val totalsToBuyByUnit: Map<String, Double>,
    val byLocation: Map<String, List<SummaryItem>>,
    val unnamedProducts: List<SummaryItem>
)

data class SummaryReport(
    val items: List<SummaryItem>,     // ya ordenados por urgencia
    val aggregates: SummaryAggregates,
    val generatedAtMillis: Long
)
