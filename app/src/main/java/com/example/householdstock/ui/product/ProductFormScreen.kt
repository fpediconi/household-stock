package com.example.householdstock.ui.product

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.householdstock.data.model.Product
import com.example.householdstock.data.remote.FirestoreRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductFormScreen(
    productId: String,
    repo: FirestoreRepository,
    onSaved: () -> Unit,
    onCancel: () -> Unit
) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var loading by remember { mutableStateOf(true) }
    var current by remember { mutableStateOf<Product?>(null) }

    // Campos
    var name by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("1.0") }
    var minQty by remember { mutableStateOf("1.0") }
    var unit by remember { mutableStateOf("u") }
    var location by remember { mutableStateOf("") }
    var tagsText by remember { mutableStateOf("") }
    var barcode by remember { mutableStateOf<String?>(null) }

    // Validación simple
    val isNameError = remember(name) { name.isBlank() }

    LaunchedEffect(productId) {
        try {
            val p = repo.getById(productId)
            current = p
            name = p?.name ?: ""
            qty = (p?.quantity ?: 1.0).toString()
            minQty = (p?.minQuantity ?: 1.0).toString()
            unit = p?.unit ?: "u"
            location = p?.location ?: ""
            tagsText = p?.tags?.joinToString(", ") ?: ""
            barcode = p?.barcode
        } catch (e: Exception) {
            scope.launch { snackbar.showSnackbar("Error cargando producto: ${e.message}") }
        } finally {
            loading = false
        }
    }

    fun save() = scope.launch {
        try {
            if (isNameError) {
                snackbar.showSnackbar("El nombre es obligatorio")
                return@launch
            }
            val p = Product(
                id = current?.id.orEmpty(),
                name = name.trim(),
                quantity = qty.toDoubleOrNull() ?: (current?.quantity ?: 1.0),
                minQuantity = minQty.toDoubleOrNull() ?: 1.0,
                unit = unit.trim().ifBlank { "u" },
                location = location.trim(),
                tags = tagsText.split(",").map { it.trim() }.filter { it.isNotBlank() },
                barcode = barcode
            )
            repo.upsert(p)
            onSaved()
        } catch (e: Exception) {
            snackbar.showSnackbar("Error al guardar: ${e.message}")
        }
    }

    fun cancelAndDelete() = scope.launch {
        try {
            val idToDelete = current?.id?.takeIf { it.isNotBlank() } ?: productId
            if (idToDelete.isNotBlank()) {
                repo.delete(idToDelete)
            }
            onCancel()
        } catch (e: Exception) {
            snackbar.showSnackbar("No se pudo cancelar y eliminar: ${e.message}")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Editar producto", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = barcode?.let { "EAN: $it" }.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbar) }
    ) { innerPadding ->
        if (loading) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Datos del producto",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )

                        // Código de barras (solo lectura)
                        OutlinedTextField(
                            value = barcode.orEmpty(),
                            onValueChange = {},
                            label = { Text("Código de barras") },
                            enabled = false,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Nombre (obligatorio)
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Nombre *") },
                            isError = isNameError,
                            supportingText = {
                                if (isNameError) Text("Ingresá un nombre válido")
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Cantidades y unidad en una fila
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = qty,
                                onValueChange = { qty = it },
                                label = { Text("Cantidad") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = minQty,
                                onValueChange = { minQty = it },
                                label = { Text("Mínimo") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = unit,
                                onValueChange = { unit = it },
                                label = { Text("Unidad") },
                                supportingText = { Text("u / kg / lt…") },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = location,
                            onValueChange = { location = it },
                            label = { Text("Ubicación") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = tagsText,
                            onValueChange = { tagsText = it },
                            label = { Text("Tags") },
                            supportingText = { Text("Separalos con coma: lácteos, desayuno…") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Acciones (botones grandes)
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = { save() },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isNameError
                    ) {
                        Text("Guardar")
                    }
                    OutlinedButton(
                        onClick = { cancelAndDelete() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cancelar")
                    }
                }
            }
        }
    }
}
