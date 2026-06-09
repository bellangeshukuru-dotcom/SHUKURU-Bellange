package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ShoppingGoalDao {
    @Query("SELECT * FROM shopping_goals ORDER BY timestamp DESC")
    fun getAllGoals(): Flow<List<ShoppingGoal>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: ShoppingGoal)

    @Update
    suspend fun updateGoal(goal: ShoppingGoal)

    @Delete
    suspend fun deleteGoal(goal: ShoppingGoal)

    @Query("DELETE FROM shopping_goals WHERE id = :id")
    suspend fun deleteGoalById(id: Int)

    @Query("DELETE FROM shopping_goals")
    suspend fun clearAllGoals()
}
