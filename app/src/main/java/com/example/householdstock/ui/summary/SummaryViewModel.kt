package com.example.householdstock.ui.summary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.householdstock.data.remote.FirestoreRepository
import com.example.householdstock.domain.SummaryCalculator
import com.example.householdstock.domain.SummaryReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class SummaryViewModel(
    private val repo: FirestoreRepository
) : ViewModel() {

    private val _report = MutableStateFlow<SummaryReport?>(null)
    val report: StateFlow<SummaryReport?> = _report

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    fun refresh() {
        viewModelScope.launch {
            _loading.value = true
            _error.value = null
            try {
                val products = repo.getAll()
                _report.value = SummaryCalculator.buildReport(products)
            } catch (e: Exception) {
                _error.value = e.message ?: "Error al generar el resumen"
            } finally {
                _loading.value = false
            }
        }
    }
}