package com.jamesalem.expensetracker.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.jamesalem.expensetracker.data.model.SavingsGoal
import kotlinx.coroutines.flow.Flow

@Dao
interface SavingsGoalDao {

    @Query("SELECT * FROM savings_goals WHERE isArchived = 0 ORDER BY targetDateString IS NULL, targetDateString ASC")
    fun observeActive(): Flow<List<SavingsGoal>>

    @Query("SELECT * FROM savings_goals ORDER BY createdDateString DESC")
    fun observeAll(): Flow<List<SavingsGoal>>

    @Query("SELECT * FROM savings_goals ORDER BY createdDateString DESC")
    suspend fun getAllOnce(): List<SavingsGoal>

    @Query("SELECT * FROM savings_goals WHERE id = :id")
    suspend fun getById(id: Long): SavingsGoal?

    /** Total put aside across live goals, which the health score counts as buffer. */
    @Query("SELECT SUM(savedAmount) FROM savings_goals WHERE isArchived = 0")
    fun observeTotalSaved(): Flow<Double?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(goal: SavingsGoal): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(goals: List<SavingsGoal>)

    @Update
    suspend fun update(goal: SavingsGoal)

    @Query("DELETE FROM savings_goals WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM savings_goals")
    suspend fun deleteAll()
}
