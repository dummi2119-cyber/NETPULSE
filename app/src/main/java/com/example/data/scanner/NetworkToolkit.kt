package com.example.data.scanner

import com.example.data.model.DnsRecordItem
import com.example.data.model.DnsRecordType
import com.example.data.model.HeaderCheckItem
import com.example.data.model.HttpAuditResult
import com.example.data.model.IpIntelResult
import com.example.data.model.PingSample
import com.example.data.model.PingSummary
import com.example.data.model.RdapDomainResult
import com.example.data.model.RdapEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.abs

object NetworkToolkit {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(7, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    suspend fun lookupDns(rawQuery: String, recordType: DnsRecordType): Result<List<DnsRecordItem>> =
        withContext(Dispatchers.IO) {
            val host = TcpPortScanner.sanitizeTargetInput(rawQuery)
            if (host.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Enter a domain name or IP address."))
            }

            // PTR reverse lookup via InetAddress
            if (recordType == DnsRecordType.PTR) {
                return@withContext try {
                    val addr = InetAddress.getByName(host)
                    val ptr = addr.canonicalHostName
                    Result.success(
                        listOf(
                            DnsRecordItem(
                                name = addr.hostAddress ?: host,
                                type = "PTR",
                                value = if (ptr == addr.hostAddress) "No reverse PTR record found" else ptr
                            )
                        )
                    )
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }

            // Primary: Cloudflare DNS-over-HTTPS JSON endpoint for rich records (A/AAAA/MX/TXT/NS/CNAME)
            val dohRecords = try {
                val encoded = URLEncoder.encode(host, "UTF-8")
                val url = "https://cloudflare-dns.com/dns-query?name=$encoded&type=${recordType.label}"
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/dns-json")
                    .build()
                httpClient.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) emptyList()
                    else {
                        val body = resp.body?.string().orEmpty()
                        val json = JSONObject(body)
                        val answers = json.optJSONArray("Answer")
                        val list = mutableListOf<DnsRecordItem>()
                        if (answers != null) {
                            for (i in 0 until answers.length()) {
                                val obj = answers.getJSONObject(i)
                                list.add(
                                    DnsRecordItem(
                                        name = obj.optString("name", host).trimEnd('.'),
                                        type = typeCodeToName(obj.optInt("type", recordType.code)),
                                        value = obj.optString("data", "").trimEnd('.'),
                                        ttl = if (obj.has("TTL")) obj.optInt("TTL") else null
                                    )
                                )
                            }
                        }
                        list
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }

            if (dohRecords.isNotEmpty()) {
                return@withContext Result.success(dohRecords)
            }

            // Fallback: system resolver for A / AAAA
            if (recordType == DnsRecordType.A || recordType == DnsRecordType.AAAA) {
                return@withContext try {
                    val addresses = InetAddress.getAllByName(host)
                        .filter { addr ->
                            val ip = addr.hostAddress.orEmpty()
                            if (recordType == DnsRecordType.A) ip.contains(".") else ip.contains(":")
                        }
                    if (addresses.isEmpty()) {
                        Result.success(emptyList())
                    } else {
                        Result.success(
                            addresses.map { addr ->
                                DnsRecordItem(
                                    name = host,
                                    type = recordType.label,
                                    value = addr.hostAddress ?: "—"
                                )
                            }
                        )
                    }
                } catch (e: Exception) {
                    Result.failure(IllegalArgumentException("DNS resolution failed: ${e.localizedMessage}"))
                }
            }

            Result.success(emptyList())
        }

    suspend fun auditHttpHeaders(rawUrl: String): Result<HttpAuditResult> = withContext(Dispatchers.IO) {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Enter a URL or domain (e.g. example.com)."))
        }
        val normalizedUrl = when {
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            else -> "https://$trimmed"
        }

        val t0 = System.nanoTime()
        try {
            val request = Request.Builder()
                .url(normalizedUrl)
                .header("User-Agent", "NetPulse-SecurityAudit/1.0")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                val elapsedMs = ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)
                val headers = response.headers
                val rawPairs = (0 until headers.size).map { i -> headers.name(i) to headers.value(i) }

                val hsts = headers["Strict-Transport-Security"].orEmpty()
                val csp = headers["Content-Security-Policy"].orEmpty()
                val xfo = headers["X-Frame-Options"].orEmpty()
                val xcto = headers["X-Content-Type-Options"].orEmpty()
                val refPolicy = headers["Referrer-Policy"].orEmpty()
                val permPolicy = headers["Permissions-Policy"].orEmpty()
                val server = headers["Server"].orEmpty()
                val poweredBy = headers["X-Powered-By"].orEmpty()
                val isHttps = response.request.url.isHttps

                val checks = listOf(
                    HeaderCheckItem(
                        headerName = "Strict-Transport-Security",
                        statusLabel = if (hsts.isNotBlank()) "Present" else if (!isHttps) "HTTP Only" else "Missing",
                        present = hsts.isNotBlank(),
                        value = hsts.ifBlank { "Not configured" },
                        guidance = "Enforces HTTPS and protects against downgrade attacks."
                    ),
                    HeaderCheckItem(
                        headerName = "Content-Security-Policy",
                        statusLabel = if (csp.isNotBlank()) "Present" else "Missing",
                        present = csp.isNotBlank(),
                        value = csp.ifBlank { "Not configured" }.take(120),
                        guidance = "Mitigates XSS and unauthorized script injection."
                    ),
                    HeaderCheckItem(
                        headerName = "X-Frame-Options",
                        statusLabel = if (xfo.isNotBlank()) "Present" else "Missing",
                        present = xfo.isNotBlank(),
                        value = xfo.ifBlank { "Not configured" },
                        guidance = "Prevents clickjacking via unauthorized iframes."
                    ),
                    HeaderCheckItem(
                        headerName = "X-Content-Type-Options",
                        statusLabel = if (xcto.equals("nosniff", ignoreCase = true)) "nosniff" else "Missing",
                        present = xcto.equals("nosniff", ignoreCase = true),
                        value = xcto.ifBlank { "Not configured" },
                        guidance = "Blocks MIME-type sniffing attacks."
                    ),
                    HeaderCheckItem(
                        headerName = "Referrer-Policy",
                        statusLabel = if (refPolicy.isNotBlank()) "Present" else "Missing",
                        present = refPolicy.isNotBlank(),
                        value = refPolicy.ifBlank { "Not configured" },
                        guidance = "Controls sensitive URL data leaked in Referer headers."
                    ),
                    HeaderCheckItem(
                        headerName = "Permissions-Policy",
                        statusLabel = if (permPolicy.isNotBlank()) "Present" else "Missing",
                        present = permPolicy.isNotBlank(),
                        value = permPolicy.ifBlank { "Not configured" }.take(120),
                        guidance = "Restricts browser APIs like camera, mic, and geolocation."
                    )
                )

                var score = 0
                if (isHttps) score += 15
                if (hsts.isNotBlank()) score += 20
                if (csp.isNotBlank()) score += 20
                if (xfo.isNotBlank()) score += 15
                if (xcto.equals("nosniff", ignoreCase = true)) score += 10
                if (refPolicy.isNotBlank()) score += 10
                if (permPolicy.isNotBlank()) score += 10
                if (poweredBy.isNotBlank()) score = (score - 5).coerceAtLeast(0)

                val grade = when {
                    score >= 90 -> "A+"
                    score >= 80 -> "A"
                    score >= 65 -> "B"
                    score >= 50 -> "C"
                    score >= 35 -> "D"
                    else -> "F"
                }

                Result.success(
                    HttpAuditResult(
                        requestedUrl = normalizedUrl,
                        finalUrl = response.request.url.toString(),
                        statusCode = response.code,
                        statusMessage = response.message.ifBlank { "OK" },
                        responseTimeMs = elapsedMs,
                        serverBanner = server.ifBlank { "Hidden / Not disclosed" },
                        tlsProtocol = response.handshake?.tlsVersion?.javaName ?: if (isHttps) "TLS" else "Plain HTTP",
                        grade = grade,
                        score = score,
                        checks = checks,
                        rawHeaders = rawPairs.take(30)
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Audit failed: ${e.localizedMessage ?: "Connection error"}"))
        }
    }

    suspend fun runTcpPing(
        rawTarget: String,
        port: Int,
        count: Int = 8,
        onSample: (PingSummary) -> Unit
    ): Result<PingSummary> = withContext(Dispatchers.IO) {
        val target = TcpPortScanner.sanitizeTargetInput(rawTarget)
        if (target.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Enter a valid hostname or IP."))
        }
        val validPort = port.coerceIn(1, 65535)
        val resolvedIp = try {
            InetAddress.getByName(target).hostAddress ?: target
        } catch (e: Exception) {
            return@withContext Result.failure(IllegalArgumentException("Cannot resolve '$target'."))
        }

        val samples = mutableListOf<PingSample>()
        for (seq in 1..count) {
            val t0 = System.nanoTime()
            val sample = try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(resolvedIp, validPort), 1500)
                }
                val rtt = ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)
                PingSample(sequence = seq, success = true, latencyMs = rtt)
            } catch (e: Exception) {
                PingSample(sequence = seq, success = false, latencyMs = 0L, error = e.javaClass.simpleName)
            }
            samples.add(sample)
            val summary = buildPingSummary(target, resolvedIp, validPort, samples.toList())
            onSample(summary)
            if (seq < count) delay(280L)
        }
        Result.success(buildPingSummary(target, resolvedIp, validPort, samples))
    }

    private fun buildPingSummary(
        target: String,
        resolvedIp: String,
        port: Int,
        samples: List<PingSample>
    ): PingSummary {
        val sent = samples.size
        val ok = samples.filter { it.success }.map { it.latencyMs }
        val received = ok.size
        val loss = if (sent > 0) (((sent - received) * 100f) / sent).toInt() else 0
        val minMs = ok.minOrNull() ?: 0L
        val maxMs = ok.maxOrNull() ?: 0L
        val avgMs = if (ok.isNotEmpty()) ok.average().toLong() else 0L
        val jitterMs = if (ok.size > 1) {
            ok.zipWithNext { a, b -> abs(a - b) }.average().toLong()
        } else 0L

        return PingSummary(
            target = target,
            resolvedIp = resolvedIp,
            port = port,
            samples = samples,
            sent = sent,
            received = received,
            lossPercent = loss,
            minMs = minMs,
            avgMs = avgMs,
            maxMs = maxMs,
            jitterMs = jitterMs
        )
    }

    private fun typeCodeToName(code: Int): String = when (code) {
        1 -> "A"
        2 -> "NS"
        5 -> "CNAME"
        6 -> "SOA"
        12 -> "PTR"
        15 -> "MX"
        16 -> "TXT"
        28 -> "AAAA"
        else -> "TYPE$code"
    }

    suspend fun fetchPublicIp(): String? = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("https://api.ipify.org?format=json")
                .header("User-Agent", "NetPulse/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null
                else JSONObject(resp.body?.string().orEmpty()).optString("ip").takeIf { it.isNotBlank() }
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun lookupIpIntel(rawQuery: String): Result<IpIntelResult> = withContext(Dispatchers.IO) {
        val cleaned = TcpPortScanner.sanitizeTargetInput(rawQuery)
        if (cleaned.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Enter a public IP or domain name."))
        }
        try {
            val resolvedIp = InetAddress.getByName(cleaned).hostAddress ?: cleaned
            val req = Request.Builder()
                .url("https://ipwho.is/${URLEncoder.encode(resolvedIp, "UTF-8")}")
                .header("User-Agent", "NetPulse/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalArgumentException("Lookup service returned HTTP ${resp.code}"))
                }
                val json = JSONObject(resp.body?.string().orEmpty())
                if (!json.optBoolean("success", true)) {
                    val msg = json.optString("message", "Unable to inspect this IP (private or reserved range).")
                    return@withContext Result.failure(IllegalArgumentException(msg))
                }
                val conn = json.optJSONObject("connection")
                val tz = json.optJSONObject("timezone")
                Result.success(
                    IpIntelResult(
                        query = cleaned,
                        ip = json.optString("ip", resolvedIp),
                        type = json.optString("type", "IPv4"),
                        country = json.optString("country", "—"),
                        region = json.optString("region", "—"),
                        city = json.optString("city", "—"),
                        isp = conn?.optString("isp")?.ifBlank { "—" } ?: "—",
                        org = conn?.optString("org")?.ifBlank { "—" } ?: "—",
                        asn = conn?.optInt("asn", 0)?.let { if (it > 0) "AS$it" else "—" } ?: "—",
                        timezone = tz?.optString("id")?.ifBlank { "—" } ?: "—",
                        source = "ipwho.is"
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("IP lookup failed: ${e.localizedMessage ?: "Network error"}"))
        }
    }

    suspend fun lookupDomainRdap(rawDomain: String): Result<RdapDomainResult> = withContext(Dispatchers.IO) {
        val domain = TcpPortScanner.sanitizeTargetInput(rawDomain).lowercase()
        if (domain.isBlank() || !domain.contains(".")) {
            return@withContext Result.failure(IllegalArgumentException("Enter a valid domain (e.g. example.com)."))
        }
        try {
            val req = Request.Builder()
                .url("https://rdap.org/domain/${URLEncoder.encode(domain, "UTF-8")}")
                .header("Accept", "application/rdap+json, application/json")
                .header("User-Agent", "NetPulse/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalArgumentException("RDAP registry returned HTTP ${resp.code} for '$domain'."))
                }
                val json = JSONObject(resp.body?.string().orEmpty())
                val statuses = mutableListOf<String>()
                json.optJSONArray("status")?.let { arr ->
                    for (i in 0 until arr.length().coerceAtMost(6)) {
                        statuses.add(arr.optString(i))
                    }
                }
                val events = mutableListOf<RdapEvent>()
                json.optJSONArray("events")?.let { arr ->
                    for (i in 0 until arr.length().coerceAtMost(6)) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val action = obj.optString("eventAction").replaceFirstChar { it.uppercase() }
                        val date = obj.optString("eventDate").take(10)
                        if (action.isNotBlank() && date.isNotBlank()) {
                            events.add(RdapEvent(action, date))
                        }
                    }
                }
                val nsList = mutableListOf<String>()
                json.optJSONArray("nameservers")?.let { arr ->
                    for (i in 0 until arr.length().coerceAtMost(6)) {
                        val name = arr.optJSONObject(i)?.optString("ldhName").orEmpty().lowercase()
                        if (name.isNotBlank()) nsList.add(name)
                    }
                }
                var registrar = "—"
                json.optJSONArray("entities")?.let { entities ->
                    for (i in 0 until entities.length()) {
                        val entity = entities.optJSONObject(i) ?: continue
                        val roles = entity.optJSONArray("roles") ?: continue
                        var isRegistrar = false
                        for (r in 0 until roles.length()) {
                            if (roles.optString(r).equals("registrar", ignoreCase = true)) {
                                isRegistrar = true
                                break
                            }
                        }
                        if (isRegistrar) {
                            val vcard = entity.optJSONArray("vcardArray")
                            val props = vcard?.optJSONArray(1)
                            if (props != null) {
                                for (p in 0 until props.length()) {
                                    val prop = props.optJSONArray(p) ?: continue
                                    if (prop.optString(0).equals("fn", ignoreCase = true)) {
                                        registrar = prop.optString(3).ifBlank { "—" }
                                        break
                                    }
                                }
                            }
                            break
                        }
                    }
                }
                Result.success(
                    RdapDomainResult(
                        domain = json.optString("ldhName", domain).lowercase(),
                        handle = json.optString("handle", "—"),
                        registrar = registrar,
                        statuses = statuses,
                        events = events,
                        nameservers = nsList
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("RDAP lookup failed: ${e.localizedMessage ?: "Network error"}"))
        }
    }
}
