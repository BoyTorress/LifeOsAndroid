package com.lifeos.feature.gastos.data

import com.lifeos.core.database.dao.CategoryTotal
import com.lifeos.core.database.dao.ExpenseDao
import com.lifeos.core.database.entity.ExpenseEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GastosRepository @Inject constructor(
    private val dao: ExpenseDao
) {
    fun getAllExpenses(): Flow<List<ExpenseEntity>> = dao.getAllExpenses()
    
    fun getExpensesBetween(start: LocalDate, end: LocalDate): Flow<List<ExpenseEntity>> =
        dao.getExpensesBetween(start, end)
    
    fun getTotalExpensesBetween(start: LocalDate, end: LocalDate): Flow<Int?> =
        dao.getTotalExpensesBetween(start, end)
    
    fun getExpensesByCategory(start: LocalDate, end: LocalDate): Flow<List<CategoryTotal>> =
        dao.getExpensesByCategory(start, end)
    
    fun getAllCategories(): Flow<List<String>> = dao.getAllCategories()
    
    suspend fun insert(expense: ExpenseEntity): Long = dao.insert(expense)
    
    suspend fun delete(expense: ExpenseEntity) = dao.delete(expense)
}
