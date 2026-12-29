package com.example.data.scanner

import com.example.data.model.SubnetInfo
import java.util.Locale

object SubnetCalculator {

    fun calculate(rawCidr: String): Result<SubnetInfo> {
        val cleaned = rawCidr.trim()
        if (cleaned.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter an IPv4 CIDR (e.g. 192.168.1.0/24)."))
        }

        val parts = cleaned.split("/")
        val ipStr = parts[0].trim()
        val prefix = if (parts.size == 2) {
            parts[1].trim().toIntOrNull()
                ?: return Result.failure(IllegalArgumentException("Prefix must be a number from 0 to 32."))
        } else {
            24
        }

        if (parts.size > 2 || prefix !in 0..32) {
            return Result.failure(IllegalArgumentException("CIDR prefix must be between /0 and /32."))
        }

        val ipLong = ipv4ToLong(ipStr)
            ?: return Result.failure(IllegalArgumentException("Invalid IPv4 address '$ipStr'."))

        val maskLong = if (prefix == 0) 0L else (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
        val wildcardLong = maskLong.inv() and 0xFFFFFFFFL
        val networkLong = ipLong and maskLong
        val broadcastLong = networkLong or wildcardLong

        val totalAddresses = if (prefix == 0) 4294967296L else 1L shl (32 - prefix)
        val usableHosts = when {
            prefix == 32 -> 1L
            prefix == 31 -> 2L
            else -> (totalAddresses - 2L).coerceAtLeast(0L)
        }

        val firstUsable = when {
            prefix >= 31 -> networkLong
            else -> networkLong + 1L
        }
        val lastUsable = when {
            prefix >= 31 -> broadcastLong
            else -> broadcastLong - 1L
        }

        val firstOctet = ((ipLong shr 24) and 0xFF).toInt()
        val secondOctet = ((ipLong shr 16) and 0xFF).toInt()

        val ipClass = when (firstOctet) {
            in 1..126 -> "Class A"
            127 -> "Loopback"
            in 128..191 -> "Class B"
            in 192..223 -> "Class C"
            in 224..239 -> "Class D (Multicast)"
            else -> "Class E (Reserved)"
        }

        val scope = when {
            firstOctet == 10 -> "Private (RFC 1918)"
            firstOctet == 172 && secondOctet in 16..31 -> "Private (RFC 1918)"
            firstOctet == 192 && secondOctet == 168 -> "Private (RFC 1918)"
            firstOctet == 127 -> "Loopback"
            firstOctet == 169 && secondOctet == 254 -> "Link-Local (APIPA)"
            firstOctet == 100 && secondOctet in 64..127 -> "CGNAT (RFC 6598)"
            firstOctet >= 224 -> "Multicast / Reserved"
            else -> "Public Internet"
        }

        return Result.success(
            SubnetInfo(
                input = String.format(Locale.US, "%s/%d", ipStr, prefix),
                networkAddress = longToIpv4(networkLong),
                broadcastAddress = longToIpv4(broadcastLong),
                subnetMask = longToIpv4(maskLong),
                wildcardMask = longToIpv4(wildcardLong),
                firstUsable = longToIpv4(firstUsable),
                lastUsable = longToIpv4(lastUsable),
                prefixLength = prefix,
                totalAddresses = totalAddresses,
                usableHosts = usableHosts,
                ipClass = ipClass,
                scope = scope
            )
        )
    }

    private fun ipv4ToLong(ip: String): Long? {
        val octets = ip.split(".")
        if (octets.size != 4) return null
        var result = 0L
        for (o in octets) {
            val n = o.toIntOrNull() ?: return null
            if (n !in 0..255) return null
            result = (result shl 8) or n.toLong()
        }
        return result
    }

    private fun longToIpv4(value: Long): String {
        return "${(value shr 24) and 0xFF}.${(value shr 16) and 0xFF}.${(value shr 8) and 0xFF}.${value and 0xFF}"
    }
}
