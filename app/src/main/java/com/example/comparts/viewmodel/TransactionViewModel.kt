package com.example.comparts.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.comparts.data.model.Transaction
import com.example.comparts.data.repository.TransactionRepository
import com.example.comparts.util.mapThrowableToMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class TransactionViewModel : ViewModel() {

    private val repository = TransactionRepository()

    private val _transactions = MutableStateFlow<List<Transaction>>(emptyList())
    val transactions: StateFlow<List<Transaction>> = _transactions

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading

    init {
        loadTransactions()
    }

    fun loadTransactions() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                _transactions.value = repository.getTransactions().sortedByDescending { it.createdAt }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun addTransaction(transaction: Transaction, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                repository.addTransaction(transaction)
                loadTransactions()
                onResult(true, null)
            } catch (e: Exception) {
                e.printStackTrace()
                onResult(false, mapThrowableToMessage(e))
            }
        }
    }

    fun updateTransaction(transaction: Transaction, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                repository.updateTransaction(transaction)
                loadTransactions()
                onResult(true, null)
            } catch (e: Exception) {
                e.printStackTrace()
                onResult(false, mapThrowableToMessage(e))
            }
        }
    }

    fun deleteTransaction(transactionId: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                repository.deleteTransaction(transactionId)
                loadTransactions()
                onResult(true, null)
            } catch (e: Exception) {
                e.printStackTrace()
                onResult(false, mapThrowableToMessage(e))
            }
        }
    }

    suspend fun getUserNameById(userId: String?): String {
        return repository.getUserNameById(userId)
    }
}