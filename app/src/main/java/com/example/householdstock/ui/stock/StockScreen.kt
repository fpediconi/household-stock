package com.example.householdstock.ui.stock

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

@Composable
fun StockScreen(
    vm: ProductsViewModel,
    onScan: (com.example.householdstock.ui.scanner.ScanMode) -> Unit,   // <-- cambio
    onOpenProductEdit: (String) -> Unit,
    onOpenSummary: () -> Unit,              // <-- AGREGADO
    onSignOut: () -> Unit
) {
    val context = LocalContext.current

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onScan(com.example.householdstock.ui.scanner.ScanMode.ADD)
        else Toast.makeText(context, "Se necesita permiso de cámara", Toast.LENGTH_SHORT).show()
    }

    fun requestOrNavigateToScan(mode: com.example.householdstock.ui.scanner.ScanMode) {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (granted) onScan(mode) else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    Scaffold(
        floatingActionButton = {
            Column(horizontalAlignment = Alignment.End) {
                FloatingActionButton(
                    onClick = { requestOrNavigateToScan(com.example.householdstock.ui.scanner.ScanMode.ADD) },
                    modifier = Modifier.padding(bottom = 8.dp)
                ) { Text("+") }

                FloatingActionButton(
                    onClick = { requestOrNavigateToScan(com.example.householdstock.ui.scanner.ScanMode.REMOVE) }
                ) { Text("-") }
            }
        },
        floatingActionButtonPosition = FabPosition.End,
    ) { pad ->
        // Usamos un único Box para contenido + FAB izquierdo
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
        ) {
            // --------- CONTENIDO PRINCIPAL ---------
            if (vm.products.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(24.dp))
                    Text("No hay productos para mostrar", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("Podés escanear un código para agregar el primero.")
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { requestOrNavigateToScan(com.example.householdstock.ui.scanner.ScanMode.ADD) }) { Text("Escanear un producto") }
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Cerrar sesión") }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 0.dp, vertical = 0.dp)
                ) {
                    items(vm.products, key = { it.id }) { p ->
                        ListItem(
                            headlineContent = {
                                Text(if (p.name.isBlank()) "(Sin nombre)" else p.name)
                            },
                            supportingContent = {
                                Text("${p.quantity} ${p.unit} • min ${p.minQuantity}")
                            },
                            trailingContent = {
                                Row {
                                    if (p.isNeeded) {
                                        AssistChip(onClick = { /* opcional */ }, label = { Text("FALTA") })
                                    }
                                    IconButton(onClick = { onOpenProductEdit(p.id) }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Editar")
                                    }
                                    IconButton(onClick = { vm.delete(p.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Eliminar")
                                    }
                                }
                            }
                        )
                        HorizontalDivider()
                    }

                    item {
                        Spacer(Modifier.height(24.dp))
                        TextButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) { Text("Cerrar sesión") }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }

            // --------- FAB IZQUIERDO: RESUMEN ---------
            FloatingActionButton(
                onClick = { onOpenSummary() },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            ) {
                Text("Resumen")
                // o Icon(Icons.Outlined.Summarize, contentDescription = "Resumen")
            }
        }
    }
}
