package com.example.householdstock.ui.stock

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.householdstock.data.model.Product
import com.example.householdstock.data.remote.FirestoreRepository
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.launch

class ProductsViewModel(private val repo: FirestoreRepository) : ViewModel() {

    var products by mutableStateOf<List<Product>>(emptyList())
        private set

    private var reg: ListenerRegistration? = null

    init {
        // Suponiendo que streamProducts devuelve ListenerRegistration
        // y emite List<Product> en la lambda.
        reg = repo.streamProducts { list ->
            products = list
        }
    }

    suspend fun handleBarcode(code: String): Pair<String, Boolean> =
        repo.handleScan(code)

    suspend fun updateName(productId: String, newName: String) {
        val p = products.firstOrNull { it.id == productId } ?: return
        // 'copy' está disponible porque Product es 'data class'
        repo.upsert(p.copy(name = newName))
    }

    fun delete(id: String) = viewModelScope.launch {
        repo.delete(id)
    }

    override fun onCleared() {
        reg?.remove()
        super.onCleared()
    }
}
