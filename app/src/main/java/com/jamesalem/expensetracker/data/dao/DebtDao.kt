package com.jamesalem.expensetracker.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.jamesalem.expensetracker.data.model.Debt
import kotlinx.coroutines.flow.Flow

@Dao
interface DebtDao {

    @Query("SELECT * FROM debts WHERE isSettled = 0 ORDER BY dueDateString IS NULL, dueDateString ASC")
    fun observeOutstanding(): Flow<List<Debt>>

    @Query("SELECT * FROM debts ORDER BY createdDateString DESC")
    fun observeAll(): Flow<List<Debt>>

    @Query("SELECT * FROM debts ORDER BY createdDateString DESC")
    suspend fun getAllOnce(): List<Debt>

    @Query("SELECT * FROM debts WHERE id = :id")
    suspend fun getById(id: Long): Debt?

    /**
     * Outstanding balance per direction. Summed in SQL rather than in Kotlin because the
     * dashboard reads it on every recomposition of the ledger.
     */
    @Query("SELECT SUM(principal - settledAmount) FROM debts WHERE isSettled = 0 AND direction = :direction")
    fun observeOutstandingFor(direction: String): Flow<Double?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(debt: Debt): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(debts: List<Debt>)

    @Update
    suspend fun update(debt: Debt)

    @Query("DELETE FROM debts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM debts")
    suspend fun deleteAll()
}
