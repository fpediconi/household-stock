// ScannerScreen.kt
package com.example.householdstock.ui.scanner

import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageProxy
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.householdstock.R
import com.example.householdstock.util.BeepManager
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.launch

@ExperimentalGetImage
@Composable
fun ScannerScreen(
    vm: ScannerViewModel,
    mode: ScanMode,
    onNavigateEdit: (String) -> Unit,
    onClose: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Beeper: fuerzo USAGE_MEDIA para aislar problema de volumen/DND.
    val beeper = remember {
        BeepManager(
            context = context,
            soundResId = R.raw.beep,
            minIntervalMs = 350,
            usageForcesMedia = true
        )
    }
    DisposableEffect(Unit) { onDispose { beeper.release() } }

    // Mensajería VM
    LaunchedEffect(Unit) {
        vm.nav.collect { ev ->
            when (ev) {
                is NavEvent.ToEdit -> onNavigateEdit(ev.productId)
                NavEvent.CloseScanner -> onClose()
            }
        }
    }
    LaunchedEffect(Unit) {
        vm.ui.collect { ev ->
            when (ev) {
                is UiEvent.Message -> scope.launch { snackbar.showSnackbar(ev.text) }
            }
        }
    }

    var locked by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(12.dp)
        )

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }

                val controller = LifecycleCameraController(ctx).apply {
                    cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                    val scanner = BarcodeScanning.getClient(
                        BarcodeScannerOptions.Builder()
                            .setBarcodeFormats(
                                Barcode.FORMAT_EAN_13,
                                Barcode.FORMAT_EAN_8,
                                Barcode.FORMAT_UPC_A,
                                Barcode.FORMAT_UPC_E,
                                Barcode.FORMAT_CODE_128,
                                Barcode.FORMAT_QR_CODE
                            ).build()
                    )

                    setImageAnalysisAnalyzer(
                        ContextCompat.getMainExecutor(ctx)
                    ) { imageProxy: ImageProxy ->
                        val mediaImage = imageProxy.image
                        if (mediaImage != null && !locked) {
                            val img = InputImage.fromMediaImage(
                                mediaImage,
                                imageProxy.imageInfo.rotationDegrees
                            )
                            scanner.process(img)
                                .addOnSuccessListener { codes ->
                                    val value = codes.firstOrNull()?.rawValue
                                    if (!value.isNullOrBlank() && !locked) {
                                        locked = true
                                        beeper.beep(1.0f)
                                        // *** pasa el modo al VM ***
                                        vm.onBarcode(value, mode)
                                    }
                                }
                                .addOnFailureListener { e -> Log.e("Scanner", "Fallo MLKit", e) }
                                .addOnCompleteListener { imageProxy.close() }
                        } else imageProxy.close()
                    }

                    bindToLifecycle(lifecycleOwner)
                }

                previewView.controller = controller
                previewView
            }
        )


        IconButton(
            onClick = onClose,
            modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
        ) {
            Icon(Icons.Filled.Close, contentDescription = "Cerrar")
        }
    }
}
