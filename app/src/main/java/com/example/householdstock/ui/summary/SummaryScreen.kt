// ui/summary/SummaryScreen.kt
package com.example.householdstock.ui.summary

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.householdstock.domain.StockState
import com.example.householdstock.domain.SummaryItem
import com.example.householdstock.domain.SummaryReport

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SummaryScreen(
    vm: SummaryViewModel,
    onBack: () -> Unit
) {
    val report by vm.report.collectAsState()
    val loading by vm.loading.collectAsState()
    val error by vm.error.collectAsState()

    LaunchedEffect(Unit) { vm.refresh() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Resumen de compra") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(onClick = { vm.refresh() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar")
                    }
                }
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                loading -> {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                }
                error != null -> {
                    Text(
                        text = error ?: "",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.Center).padding(16.dp)
                    )
                }
                report == null -> {
                    Text("Sin datos para mostrar", Modifier.align(Alignment.Center))
                }
                else -> {
                    SummaryContent(report!!)
                }
            }
        }
    }
}

@Composable
private fun SummaryContent(report: SummaryReport) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        // KPIs
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatChip("Agotados", report.aggregates.countAgotados)
            StatChip("Por agotarse", report.aggregates.countPorAgotarse)
            StatChip("OK", report.aggregates.countOk)
        }

        Spacer(Modifier.height(16.dp))

        // Totales por unidad (para comprar)
        if (report.aggregates.totalsToBuyByUnit.isNotEmpty()) {
            Text("Totales a comprar por unidad", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                report.aggregates.totalsToBuyByUnit.forEach { (unit, total) ->
                    AssistChip(
                        onClick = { },
                        label = { Text("$total $unit") }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        // Lista prioritaria (AGOTADO + POR_AGOTARSE + OK)
        Text("Lista prioritaria", fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(report.items) { item ->
                SummaryRow(item)
            }
        }

        // (Opcional) Secciones por ubicación, pendientes de nombrar, etc.
    }
}

@Composable
private fun StatChip(title: String, value: Int) {
    AssistChip(onClick = {}, label = { Text("$title: $value") })
}

@Composable
private fun SummaryRow(item: SummaryItem) {
    val badgeColor = when (item.state) {
        StockState.AGOTADO -> MaterialTheme.colorScheme.errorContainer
        StockState.POR_AGOTARSE -> MaterialTheme.colorScheme.tertiaryContainer
        StockState.OK -> MaterialTheme.colorScheme.secondaryContainer
    }

    Surface(
        color = badgeColor,
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 1.dp
    ) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(item.name, fontWeight = FontWeight.SemiBold)
                Text("${item.quantity} / mín ${item.minQuantity} ${item.unit}")
                val loc = item.location.ifBlank { "Sin ubicación" }
                Text(loc, style = MaterialTheme.typography.labelSmall)
                if (item.tags.isNotEmpty()) {
                    Text(item.tags.joinToString(" • "), style = MaterialTheme.typography.labelSmall)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    when (item.state) {
                        StockState.AGOTADO -> "AGOTADO"
                        StockState.POR_AGOTARSE -> "Por agotarse"
                        StockState.OK -> "OK"
                    },
                    fontWeight = FontWeight.Bold
                )
                if (item.buyQty > 0) {
                    Text("Comprar: ${item.buyQty} ${item.unit}")
                }
            }
        }
    }
}
