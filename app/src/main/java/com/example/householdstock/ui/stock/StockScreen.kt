package com.example.householdstock.ui.stock

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.householdstock.ui.scanner.ScanMode
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.rotate
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.LargeFloatingActionButton


@Composable
fun StockScreen(
    vm: ProductsViewModel,
    onScan: (ScanMode) -> Unit,
    onOpenProductEdit: (String) -> Unit,
    onOpenSummary: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current

    // --- Permiso de cámara (igual que antes) ---
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onScan(ScanMode.ADD)
        else Toast.makeText(context, "Se necesita permiso de cámara", Toast.LENGTH_SHORT).show()
    }

    fun requestOrNavigateToScan(mode: ScanMode) {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) onScan(mode) else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    // --- Estado del buscador ---
    var query by rememberSaveable { mutableStateOf("") }

    // Filtrado: por ahora nombre (y unit como apoyo).
    // Si luego tu modelo tiene "keywords"/"tags", solo agregá más condiciones al OR.
    val filtered = remember(query, vm.products) {
        val q = query.trim()
        if (q.isBlank()) vm.products
        else vm.products.filter { p ->
            val name = p.name.orEmpty()
            val unit = p.unit.orEmpty()
            name.contains(q, ignoreCase = true) ||
                    unit.contains(q, ignoreCase = true)
        }
    }

    var fabExpanded by rememberSaveable { mutableStateOf(false) }
    val rotation by animateFloatAsState(if (fabExpanded) 45f else 0f, label = "fab-rotate")

    Scaffold(
        topBar = {
            Column(modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)) {

                Text(
                    text = "Stock",
                    style = MaterialTheme.typography.headlineSmall
                )

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Buscar por nombre o palabra clave…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
                )
            }
        },
        floatingActionButton = {
            // Speed-dial: columna alineada a la derecha
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.padding(end = 4.dp, bottom = 4.dp)
            ) {
                // Acciones desplegables
                AnimatedVisibility(
                    visible = fabExpanded,
                    enter = fadeIn() + expandIn(),
                    exit = fadeOut() + shrinkOut()
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        // Agregar (Scan +)
                        ExtendedFloatingActionButton(
                            onClick = {
                                fabExpanded = false
                                requestOrNavigateToScan(ScanMode.ADD)
                            },
                            icon = { Icon(Icons.Filled.Add, contentDescription = "Agregar") },
                            text = { Text("Escanear producto") },
                            expanded = true,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        // Vacíos (Scan -)
                        ExtendedFloatingActionButton(
                            onClick = {
                                fabExpanded = false
                                requestOrNavigateToScan(ScanMode.REMOVE)
                            },
                            icon = { Icon(Icons.Filled.Remove, contentDescription = "Restar") },
                            text = { Text("Escanear vacíos") },
                            expanded = true,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                }

                // FAB principal (toggle)
                LargeFloatingActionButton(
                    onClick = { fabExpanded = !fabExpanded },
                    modifier = Modifier
                        .padding(8.dp)
                        .rotate(0f), // por si querés sumar más efectos
                ) {
                    // Ícono gira al expandir
                    Icon(
                        imageVector = Icons.Filled.CameraAlt,
                        contentDescription = "Escanear",
                        modifier = Modifier.rotate(rotation)
                    )
                }
            }
        },
        floatingActionButtonPosition = FabPosition.End
    ) { pad ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
        ) {
            // --- Estado vacío global (sin productos en VM) ---
            if (vm.products.isEmpty()) {
                EmptyState(
                    onScanAdd = { requestOrNavigateToScan(ScanMode.ADD) },
                    onSignOut = onSignOut
                )
            } else {
                // --- Lista (filtrada) con cards estéticas ---
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (filtered.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors()
                            ) {
                                Column(
                                    Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("Sin resultados",
                                        style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        "No encontramos productos para “$query”. Probá con otro término."
                                    )
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { p ->
                            ProductCard(
                                name = if (p.name.isBlank()) "(Sin nombre)" else p.name,
                                quantity = p.quantity,
                                unit = p.unit,
                                minQuantity = p.minQuantity,
                                isNeeded = p.isNeeded,
                                onEdit = { onOpenProductEdit(p.id) },
                                onDelete = { vm.delete(p.id) }
                            )
                        }
                    }

                    // Pie: Cerrar sesión
                    item {
                        Spacer(Modifier.height(12.dp))
                        TextButton(
                            onClick = onSignOut,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Cerrar sesión") }
                    }
                }
            }

            // --- FAB izquierdo: Resumen ---
            ExtendedFloatingActionButton(
                onClick = { onOpenSummary() },
                icon = { Icon(Icons.Filled.Assessment, contentDescription = "Resumen") },
                text = { Text("Resumen") },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            )
        }
    }
}

@Composable
private fun ProductCard(
    name: String,
    quantity: Double,
    unit: String,
    minQuantity: Double,
    isNeeded: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )

                if (isNeeded) {
                    AssistChip(
                        onClick = { /* noop */ },
                        label = { Text("FALTA") }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Línea de detalles
            Text(
                text = "Cantidad: $quantity $unit • Mínimo: $minQuantity",
                style = MaterialTheme.typography.bodyMedium
            )

            // Indicador visual respecto al mínimo (si hay mínimo > 0)
            if (minQuantity > 0) {
                Spacer(Modifier.height(10.dp))
                val ratio = (quantity / minQuantity).coerceAtMost(1.0)
                LinearProgressIndicator(
                    progress = { ratio.toFloat() },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(12.dp))

            // Acciones
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Editar")
                }
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Eliminar")
                }
            }
        }
    }
}

@Composable
private fun EmptyState(
    onScanAdd: () -> Unit,
    onSignOut: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        Text(
            "No hay productos para mostrar",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.height(8.dp))
        Text("Podés escanear un código para agregar el primero.")
        Spacer(Modifier.height(16.dp))
        Button(onClick = onScanAdd) { Text("Escanear un producto") }
        Spacer(modifier = Modifier.weight(1f))
        TextButton(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Cerrar sesión") }
    }
}
