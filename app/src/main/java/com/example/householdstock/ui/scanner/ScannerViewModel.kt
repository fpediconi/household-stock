package com.example.householdstock.ui.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.householdstock.data.remote.FirestoreRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

sealed class NavEvent {
    data class ToEdit(val productId: String) : NavEvent()
    data object CloseScanner : NavEvent()
}

sealed class UiEvent {
    data class Message(val text: String) : UiEvent()
}

class ScannerViewModel(
    private val repo: FirestoreRepository
) : ViewModel() {

    private val _nav = MutableSharedFlow<NavEvent>()
    val nav = _nav.asSharedFlow()

    private val _ui = MutableSharedFlow<UiEvent>()
    val ui = _ui.asSharedFlow()

    private val MSG_INC = "Cantidad incrementada (+1)."
    private val MSG_DEC_OK = "Se descontó 1 unidad."
    private val MSG_DEC_ZERO = "No hay stock para restar (sigue en 0)."
    private val MSG_NOT_FOUND = "Producto inexistente (no se descuenta)."

    /** Compatibilidad hacia atrás: comportamiento actual = ADD */
    fun onBarcode(barcode: String) = onBarcode(barcode, ScanMode.ADD)

    /** Nuevo: decide según modo */
    fun onBarcode(barcode: String, mode: ScanMode) {
        viewModelScope.launch {
            try {
                when (mode) {
                    ScanMode.ADD -> {
                        val (id, created) = repo.handleScanAdd(barcode)
                        if (created) {
                            _nav.emit(NavEvent.ToEdit(id))         // abrir form
                        } else {
                            _ui.emit(UiEvent.Message(MSG_INC))     // sumó +1
                            _nav.emit(NavEvent.CloseScanner)
                        }
                    }
                    ScanMode.REMOVE -> {
                        val (id, newQty) = repo.handleScanRemove(barcode)
                        when {
                            id == null -> _ui.emit(UiEvent.Message(MSG_NOT_FOUND))
                            newQty == null -> _ui.emit(UiEvent.Message(MSG_NOT_FOUND))
                            newQty <= 0.0 -> _ui.emit(UiEvent.Message(MSG_DEC_ZERO))
                            else -> _ui.emit(UiEvent.Message("$MSG_DEC_OK (queda ${newQty.toInt()})"))
                        }
                        _nav.emit(NavEvent.CloseScanner)
                    }
                }
            } catch (e: Exception) {
                _ui.emit(UiEvent.Message("Error al procesar: ${e.message}"))
            }
        }
    }
}
