package com.lifeos.feature.gastos.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lifeos.core.database.dao.CategoryTotal
import com.lifeos.core.database.entity.ExpenseEntity
import com.lifeos.feature.gastos.data.GastosRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class GastosUiState(
    val expenses: List<ExpenseEntity> = emptyList(),
    val monthlyTotal: Int = 0,
    val monthlyIncome: Int = 0,
    val monthlyExpenses: Int = 0,
    val categoryTotals: List<CategoryTotal> = emptyList(),
    val selectedMonth: YearMonth = YearMonth.now(),
    val showAddDialog: Boolean = false,
    val isAnalyzing: Boolean = false,
    val isListening: Boolean = false,
    val speechText: String = "",
    val prefilledValues: com.lifeos.core.ai.model.ExpenseCategorizationResult? = null,
    val aiError: String? = null
)

@HiltViewModel
class GastosViewModel @Inject constructor(
    private val repository: GastosRepository,
    private val aiService: com.lifeos.core.ai.LifeOSAiAssistant
) : ViewModel() {
    
    companion object {
        private const val TAG = "GastosViewModel"
    }
    
    private val _selectedMonth = MutableStateFlow(YearMonth.now())
    private val _showAddDialog = MutableStateFlow(false)
    private val _isAnalyzing = MutableStateFlow(false)
    private val _isListening = MutableStateFlow(false)
    private val _speechText = MutableStateFlow("")
    private val _prefilledValues = MutableStateFlow<com.lifeos.core.ai.model.ExpenseCategorizationResult?>(null)
    private val _aiError = MutableStateFlow<String?>(null)
    
    val uiState: StateFlow<GastosUiState> = combine(
        _selectedMonth,
        _showAddDialog,
        _isAnalyzing,
        _prefilledValues,
        _aiError
    ) { month, showDialog, analyzing, prefilled, error ->
        GastosUiState(
            selectedMonth = month,
            showAddDialog = showDialog,
            isAnalyzing = analyzing,
            prefilledValues = prefilled,
            aiError = error
        )
    }.combine(_isListening) { state, listening ->
        state.copy(isListening = listening)
    }.combine(_speechText) { state, text ->
        state.copy(speechText = text)
    }.combine(
        repository.getAllExpenses()
    ) { state, expenses ->
        val start = state.selectedMonth.atDay(1)
        val end = state.selectedMonth.atEndOfMonth()
        val filtered = expenses.filter { it.date in start..end }
        
        val income = filtered.filter { it.isIncome }.sumOf { it.amount }
        val expense = filtered.filter { !it.isIncome }.sumOf { it.amount }
        
        state.copy(
            expenses = filtered.sortedByDescending { it.date },
            monthlyTotal = income - expense,
            monthlyIncome = income,
            monthlyExpenses = expense
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GastosUiState()
    )
    
    fun selectMonth(month: YearMonth) {
        _selectedMonth.value = month
    }
    
    fun showAddDialog() {
        _prefilledValues.value = null
        _showAddDialog.value = true
    }
    
    fun hideAddDialog() {
        _showAddDialog.value = false
        _prefilledValues.value = null
    }
    
    fun clearError() {
        _aiError.value = null
    }
    
    // Voice input
    fun setListening(listening: Boolean) {
        _isListening.value = listening
        Log.d(TAG, "🎤 Listening state: $listening")
    }
    
    fun onSpeechResult(text: String) {
        Log.i(TAG, "🎤 Speech result received: \"$text\"")
        _isListening.value = false
        _speechText.value = text
        if (text.isNotBlank()) {
            analyzeExpense(text)
        }
    }
    
    fun onSpeechError(errorMessage: String) {
        Log.e(TAG, "🎤 Speech error: $errorMessage")
        _isListening.value = false
        _aiError.value = "Error de voz: $errorMessage"
    }
    
    fun analyzeExpense(text: String) {
        Log.i(TAG, "💰 Starting expense analysis for: \"$text\"")
        viewModelScope.launch {
            _isAnalyzing.value = true
            _aiError.value = null
            try {
                Log.d(TAG, "💰 Calling AiService.categorizeExpense...")
                val result = aiService.categorizeExpense(text)
                
                if (result != null) {
                    Log.i(TAG, "💰 ✅ AI result: amount=${result.amount}, cat=${result.category}, " +
                        "isIncome=${result.isIncome}, desc=${result.description}, date=${result.date}")
                    _prefilledValues.value = result
                    _showAddDialog.value = true
                } else {
                    Log.w(TAG, "💰 ❌ AI returned null result")
                    _aiError.value = "No se pudo entender. Intenta ser más específico (ej: 'gasté 5000 en almuerzo')"
                }
            } catch (e: Exception) {
                Log.e(TAG, "💰 ❌ Exception during analysis", e)
                _aiError.value = "Error de IA: ${e.message ?: "Error desconocido"}"
            } finally {
                _isAnalyzing.value = false
            }
        }
    }
    
    fun addExpense(
        amount: Int,
        category: String,
        description: String,
        isUberRelated: Boolean = false,
        isIncome: Boolean = false,
        date: LocalDate = LocalDate.now()
    ) {
        Log.i(TAG, "💾 Adding expense: amount=$amount, cat=$category, isIncome=$isIncome, date=$date")
        viewModelScope.launch {
            repository.insert(
                ExpenseEntity(
                    date = date,
                    amount = amount,
                    category = category,
                    description = description,
                    isUberRelated = isUberRelated,
                    isIncome = isIncome
                )
            )
            _showAddDialog.value = false
            _prefilledValues.value = null
        }
    }
    
    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.delete(expense)
        }
    }
}
