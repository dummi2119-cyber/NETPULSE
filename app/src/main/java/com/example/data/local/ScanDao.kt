package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ScanDao {

    @Transaction
    @Query("SELECT * FROM scan_sessions ORDER BY timestampMs DESC")
    fun observeAllSessionsWithResults(): Flow<List<ScanSessionWithResults>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ScanSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResults(results: List<ScanPortResultEntity>)

    @Transaction
    suspend fun saveCompleteScan(
        session: ScanSessionEntity,
        results: List<ScanPortResultEntity>
    ): Long {
        val sessionId = insertSession(session)
        if (results.isNotEmpty()) {
            insertResults(results.map { it.copy(sessionId = sessionId) })
        }
        return sessionId
    }

    @Query("DELETE FROM scan_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: Long)

    @Query("DELETE FROM scan_sessions")
    suspend fun clearAll()
}
