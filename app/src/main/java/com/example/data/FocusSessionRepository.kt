package com.example.data

import kotlinx.coroutines.flow.Flow

class FocusSessionRepository(
    private val focusSessionDao: FocusSessionDao,
    private val payoutTransactionDao: PayoutTransactionDao,
    private val shoppingGoalDao: ShoppingGoalDao
) {
    val allSessions: Flow<List<FocusSession>> = focusSessionDao.getAllSessions()
    val allTransactions: Flow<List<PayoutTransaction>> = payoutTransactionDao.getAllTransactions()
    val allGoals: Flow<List<ShoppingGoal>> = shoppingGoalDao.getAllGoals()

    suspend fun insert(session: FocusSession) {
        focusSessionDao.insertSession(session)
    }

    suspend fun deleteById(id: Int) {
        focusSessionDao.deleteSessionById(id)
    }

    suspend fun clearAll() {
        focusSessionDao.clearAll()
    }

    suspend fun insertTransaction(transaction: PayoutTransaction) {
        payoutTransactionDao.insert(transaction)
    }

    suspend fun clearAllTransactions() {
        payoutTransactionDao.clearAll()
    }

    suspend fun insertGoal(goal: ShoppingGoal) {
        shoppingGoalDao.insertGoal(goal)
    }

    suspend fun updateGoal(goal: ShoppingGoal) {
        shoppingGoalDao.updateGoal(goal)
    }

    suspend fun deleteGoalById(id: Int) {
        shoppingGoalDao.deleteGoalById(id)
    }

    suspend fun clearAllGoals() {
        shoppingGoalDao.clearAllGoals()
    }
}
