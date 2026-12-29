package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchlistDao {

    @Query("SELECT * FROM watchlist_hosts ORDER BY addedAtMs DESC")
    fun observeWatchlist(): Flow<List<WatchlistHostEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHost(host: WatchlistHostEntity): Long

    @Update
    suspend fun updateHost(host: WatchlistHostEntity)

    @Query("DELETE FROM watchlist_hosts WHERE id = :id")
    suspend fun deleteHost(id: Long)

    @Query("SELECT * FROM custom_profiles ORDER BY createdAtMs DESC")
    fun observeProfiles(): Flow<List<CustomProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: CustomProfileEntity): Long

    @Query("DELETE FROM custom_profiles WHERE id = :id")
    suspend fun deleteProfile(id: Long)
}
