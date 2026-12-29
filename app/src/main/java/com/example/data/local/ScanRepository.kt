package com.example.data.local

import com.example.data.model.PortScanResult
import com.example.data.model.PortState
import com.example.data.model.RiskLevel
import com.example.data.model.TlsCertInfo
import kotlinx.coroutines.flow.Flow

class ScanRepository(private val scanDao: ScanDao) {

    val allScans: Flow<List<ScanSessionWithResults>> = scanDao.observeAllSessionsWithResults()

    suspend fun saveScan(
        targetInput: String,
        resolvedIp: String,
        hostname: String,
        profileName: String,
        totalPorts: Int,
        openResults: List<PortScanResult>,
        filteredResults: List<PortScanResult>,
        closedCount: Int,
        durationMs: Long,
        securityScore: Int
    ): Long {
        val session = ScanSessionEntity(
            targetInput = targetInput,
            resolvedIp = resolvedIp,
            hostname = hostname,
            profileName = profileName,
            totalPorts = totalPorts,
            openCount = openResults.size,
            filteredCount = filteredResults.size,
            closedCount = closedCount,
            durationMs = durationMs,
            securityScore = securityScore,
            timestampMs = System.currentTimeMillis()
        )
        val entities = (openResults + filteredResults).map { it.toEntity(0L) }
        return scanDao.saveCompleteScan(session, entities)
    }

    suspend fun deleteScan(sessionId: Long) = scanDao.deleteSession(sessionId)

    suspend fun clearAll() = scanDao.clearAll()
}

fun PortScanResult.toEntity(sessionId: Long): ScanPortResultEntity = ScanPortResultEntity(
    sessionId = sessionId,
    port = port,
    state = state.name,
    service = service,
    latencyMs = latencyMs,
    banner = banner,
    risk = risk.name,
    description = description,
    recommendation = recommendation,
    tlsSubject = tlsInfo?.subjectCn.orEmpty(),
    tlsIssuer = tlsInfo?.issuerCn.orEmpty(),
    tlsProtocol = tlsInfo?.protocol.orEmpty(),
    tlsCipher = tlsInfo?.cipherSuite.orEmpty(),
    tlsExpiresMs = tlsInfo?.expiresAtEpochMs ?: 0L,
    tlsDaysRemaining = tlsInfo?.daysRemaining ?: 0L,
    tlsExpired = tlsInfo?.isExpired ?: false,
    tlsSelfSigned = tlsInfo?.isSelfSigned ?: false
)

fun ScanPortResultEntity.toDomain(): PortScanResult = PortScanResult(
    port = port,
    state = runCatching { PortState.valueOf(state) }.getOrDefault(PortState.OPEN),
    service = service,
    latencyMs = latencyMs,
    banner = banner,
    risk = runCatching { RiskLevel.valueOf(risk) }.getOrDefault(RiskLevel.LOW),
    description = description,
    recommendation = recommendation,
    tlsInfo = if (tlsProtocol.isNotBlank()) {
        TlsCertInfo(
            subjectCn = tlsSubject,
            issuerCn = tlsIssuer,
            protocol = tlsProtocol,
            cipherSuite = tlsCipher,
            expiresAtEpochMs = tlsExpiresMs,
            daysRemaining = tlsDaysRemaining,
            isExpired = tlsExpired,
            isSelfSigned = tlsSelfSigned
        )
    } else null
)
