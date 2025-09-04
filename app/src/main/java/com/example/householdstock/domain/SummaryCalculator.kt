// domain/SummaryCalculator.kt
package com.example.householdstock.domain

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.round

object SummaryCalculator {

    private fun normalizeMin(min: Double?): Double =
        if (min != null && min > 0.0) min else 1.0

    private fun normalizeUnit(unit: String?): String =
        unit?.takeIf { it.isNotBlank() } ?: "u"

    private fun clampNonNegative(x: Double): Double = if (x < 0) 0.0 else x

    private fun detectIsCountableUnit(u: String): Boolean {
        val x = u.lowercase()
        return x in setOf("u", "unidad", "unid", "uds", "pz", "pieza", "pzas")
    }

    private fun roundBuyQtyForUnit(qty: Double, unit: String): Double {
        return if (detectIsCountableUnit(unit)) {
            ceil(qty) // unidades → entero hacia arriba
        } else {
            // peso/volumen → 1 decimal práctico
            round(qty * 10) / 10.0
        }
    }

    private fun stateFor(quantity: Double, minRaw: Double): StockState {
        val min = normalizeMin(minRaw)
        return when {
            quantity <= 0.0 -> StockState.AGOTADO
            quantity <= min  -> StockState.POR_AGOTARSE
            else             -> StockState.OK
        }
    }

    private fun buyQtyFor(quantity: Double, minRaw: Double, unit: String): Double {
        val min = normalizeMin(minRaw)
        val need = max(0.0, min - quantity)
        return roundBuyQtyForUnit(need, unit)
    }

    fun buildReport(raw: List<com.example.householdstock.data.model.Product>): SummaryReport {
        val items = raw.map { p ->
            val unit = normalizeUnit(p.unit)
            val qty = clampNonNegative(p.quantity ?: 0.0)
            val min = normalizeMin(p.minQuantity ?: 0.0)

            val st = stateFor(qty, min)
            val buy = when (st) {
                StockState.AGOTADO, StockState.POR_AGOTARSE -> buyQtyFor(qty, min, unit)
                StockState.OK -> 0.0
            }

            SummaryItem(
                id = p.id,
                name = p.name.ifBlank { "(Sin nombre)" },
                unit = unit,
                quantity = qty,
                minQuantity = min,
                state = st,
                buyQty = buy,
                location = p.location.orEmpty(),
                tags = p.tags ?: emptyList()
            )
        }

        // Orden por urgencia: AGOTADO, POR_AGOTARSE, OK
        val ordered = items.sortedWith(
            compareBy<SummaryItem> {
                when (it.state) {
                    StockState.AGOTADO -> 0
                    StockState.POR_AGOTARSE -> 1
                    StockState.OK -> 2
                }
            }.thenByDescending { (it.minQuantity - it.quantity) } // quien está más debajo del mínimo primero
                .thenBy { it.name.lowercase() }
        )

        val countAgot = ordered.count { it.state == StockState.AGOTADO }
        val countLow  = ordered.count { it.state == StockState.POR_AGOTARSE }
        val countOk   = ordered.count { it.state == StockState.OK }

        val totalsByUnit = ordered
            .filter { it.buyQty > 0 }
            .groupBy { it.unit }
            .mapValues { (_, list) -> list.sumOf { it.buyQty } }

        val byLocation = ordered.groupBy { it.location.ifBlank { "Sin ubicación" } }

        val unnamed = ordered.filter { it.name == "(Sin nombre)" }

        val agg = SummaryAggregates(
            countAgotados = countAgot,
            countPorAgotarse = countLow,
            countOk = countOk,
            totalsToBuyByUnit = totalsByUnit,
            byLocation = byLocation,
            unnamedProducts = unnamed
        )

        return SummaryReport(
            items = ordered,
            aggregates = agg,
            generatedAtMillis = System.currentTimeMillis()
        )
    }
}
