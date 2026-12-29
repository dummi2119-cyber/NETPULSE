package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "watchlist_hosts")
data class WatchlistHostEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val target: String,
    val macAddress: String = "",
    val baselinePortsCsv: String = "",
    val lastOpenPortsCsv: String = "",
    val lastStatus: String = "UNKNOWN", // UP, DOWN, UNKNOWN
    val lastLatencyMs: Long = 0L,
    val lastCheckedMs: Long = 0L,
    val newPortsAlertCsv: String = "",
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_profiles")
data class CustomProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val portsSpec: String,
    val createdAtMs: Long = System.currentTimeMillis()
)
