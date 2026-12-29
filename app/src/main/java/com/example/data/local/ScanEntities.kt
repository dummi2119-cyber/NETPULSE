package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "scan_sessions")
data class ScanSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val targetInput: String,
    val resolvedIp: String,
    val hostname: String,
    val profileName: String,
    val totalPorts: Int,
    val openCount: Int,
    val filteredCount: Int,
    val closedCount: Int,
    val durationMs: Long,
    val securityScore: Int,
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "scan_port_results",
    foreignKeys = [
        ForeignKey(
            entity = ScanSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId")]
)
data class ScanPortResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val port: Int,
    val state: String,
    val service: String,
    val latencyMs: Long,
    val banner: String,
    val risk: String,
    val description: String,
    val recommendation: String,
    val tlsSubject: String = "",
    val tlsIssuer: String = "",
    val tlsProtocol: String = "",
    val tlsCipher: String = "",
    val tlsExpiresMs: Long = 0L,
    val tlsDaysRemaining: Long = 0L,
    val tlsExpired: Boolean = false,
    val tlsSelfSigned: Boolean = false
)

data class ScanSessionWithResults(
    @Embedded val session: ScanSessionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "sessionId"
    )
    val results: List<ScanPortResultEntity>
)
