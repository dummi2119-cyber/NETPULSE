package com.example.data.scanner

import com.example.data.model.PortDefinition
import com.example.data.model.PortScanResult
import com.example.data.model.RiskLevel

object PortKnowledgeBase {

    private val definitions: Map<Int, PortDefinition> = listOf(
        PortDefinition(20, "ftp-data", "FTP Data Transfer", RiskLevel.HIGH, "Use SFTP or FTPS instead of cleartext FTP."),
        PortDefinition(21, "ftp", "File Transfer Protocol", RiskLevel.HIGH, "Credentials travel in plaintext. Disable or switch to SFTP (port 22)."),
        PortDefinition(22, "ssh", "Secure Shell", RiskLevel.LOW, "Ensure key-based authentication and disable root password login."),
        PortDefinition(23, "telnet", "Telnet Remote Console", RiskLevel.CRITICAL, "Unencrypted remote shell. Disable immediately and replace with SSH."),
        PortDefinition(25, "smtp", "Simple Mail Transfer", RiskLevel.MEDIUM, "Verify TLS (STARTTLS) is enforced and open relay is disabled."),
        PortDefinition(53, "domain", "DNS Server", RiskLevel.MEDIUM, "Restrict recursion to trusted subnets to prevent amplification abuse."),
        PortDefinition(67, "dhcps", "DHCP Server", RiskLevel.LOW, "Verify only authorized routers serve DHCP on this LAN."),
        PortDefinition(69, "tftp", "Trivial FTP", RiskLevel.HIGH, "No authentication or encryption. Restrict strictly to isolated segments."),
        PortDefinition(80, "http", "HTTP Web Server", RiskLevel.MEDIUM, "Unencrypted web traffic. Redirect visitors to HTTPS (443) with HSTS."),
        PortDefinition(81, "http-alt", "Alternate HTTP Admin", RiskLevel.MEDIUM, "Verify no default credentials or public admin panels are exposed."),
        PortDefinition(110, "pop3", "POP3 Mail", RiskLevel.HIGH, "Unencrypted email retrieval. Switch to POP3S (port 995)."),
        PortDefinition(111, "rpcbind", "ONC RPC Portmapper", RiskLevel.HIGH, "Exposes internal RPC services. Block from untrusted networks."),
        PortDefinition(119, "nntp", "Network News", RiskLevel.LOW, "Ensure TLS and authentication if active."),
        PortDefinition(123, "ntp", "Network Time Protocol", RiskLevel.LOW, "Disable monlist commands to avoid amplification attacks."),
        PortDefinition(135, "msrpc", "Windows RPC Endpoint", RiskLevel.HIGH, "Keep firewalled from public or untrusted networks."),
        PortDefinition(137, "netbios-ns", "NetBIOS Name Service", RiskLevel.HIGH, "Leaks hostnames on LAN. Disable if legacy sharing is unused."),
        PortDefinition(139, "netbios-ssn", "NetBIOS Session", RiskLevel.HIGH, "Legacy SMB transport. Restrict access to trusted hosts."),
        PortDefinition(143, "imap", "IMAP Mail", RiskLevel.HIGH, "Cleartext mail login. Upgrade to IMAPS (port 993)."),
        PortDefinition(161, "snmp", "SNMP Agent", RiskLevel.HIGH, "Switch from SNMPv1/v2c to SNMPv3 with strong authentication."),
        PortDefinition(179, "bgp", "Border Gateway Protocol", RiskLevel.MEDIUM, "Restrict peers and enable TCP-MD5/AO authentication."),
        PortDefinition(389, "ldap", "LDAP Directory", RiskLevel.HIGH, "Plaintext directory queries. Migrate to LDAPS (port 636)."),
        PortDefinition(443, "https", "HTTPS / TLS Web", RiskLevel.LOW, "Check TLS version, certificate expiry, and security headers."),
        PortDefinition(445, "microsoft-ds", "SMB File Sharing", RiskLevel.CRITICAL, "High-value lateral movement target. Never expose publicly; keep patched."),
        PortDefinition(465, "smtps", "SMTP over TLS", RiskLevel.LOW, "Verify valid TLS certificate and strong cipher suites."),
        PortDefinition(514, "syslog", "Syslog", RiskLevel.MEDIUM, "Unencrypted log transport. Prefer TLS syslog (6514)."),
        PortDefinition(548, "afp", "Apple Filing Protocol", RiskLevel.MEDIUM, "Legacy macOS sharing. Prefer patched SMBv3."),
        PortDefinition(554, "rtsp", "RTSP Media Stream", RiskLevel.HIGH, "Common on IP cameras. Require strong credentials and VLAN isolation."),
        PortDefinition(587, "submission", "SMTP Submission", RiskLevel.LOW, "Ensure STARTTLS is mandatory."),
        PortDefinition(591, "http-alt", "FileMaker HTTP", RiskLevel.MEDIUM, "Confirm HTTPS proxy wraps this service."),
        PortDefinition(631, "ipp", "Internet Printing", RiskLevel.MEDIUM, "Disable external access to printer admin interfaces."),
        PortDefinition(636, "ldaps", "LDAP over TLS", RiskLevel.LOW, "Validate certificate chain and bind permissions."),
        PortDefinition(873, "rsync", "Rsync File Sync", RiskLevel.HIGH, "Restrict IP access or tunnel rsync over SSH."),
        PortDefinition(993, "imaps", "IMAP over TLS", RiskLevel.LOW, "Keep mail server TLS configuration updated."),
        PortDefinition(995, "pop3s", "POP3 over TLS", RiskLevel.LOW, "Keep TLS ciphers modern."),
        PortDefinition(1433, "ms-sql-s", "Microsoft SQL Server", RiskLevel.CRITICAL, "Databases should not be exposed directly. Use private VLAN/VPN."),
        PortDefinition(1521, "oracle", "Oracle Database", RiskLevel.CRITICAL, "Isolate database listeners behind firewall rules."),
        PortDefinition(1883, "mqtt", "MQTT IoT Broker", RiskLevel.HIGH, "Unencrypted IoT messaging. Enable TLS (8883) and auth."),
        PortDefinition(2049, "nfs", "Network File System", RiskLevel.HIGH, "Audit export ACLs to avoid anonymous mounts."),
        PortDefinition(2082, "cpanel", "cPanel HTTP", RiskLevel.HIGH, "Admin portal over plaintext. Use port 2083 (HTTPS)."),
        PortDefinition(2083, "cpanel-ssl", "cPanel HTTPS", RiskLevel.MEDIUM, "Enable MFA and IP allowlisting for hosting consoles."),
        PortDefinition(2375, "docker", "Docker API (Plain)", RiskLevel.CRITICAL, "Unauthenticated Docker socket allows full host takeover. Disable immediately."),
        PortDefinition(2376, "docker-tls", "Docker API (TLS)", RiskLevel.MEDIUM, "Require mutual TLS client certificates."),
        PortDefinition(3000, "http-dev", "Node/Web App Server", RiskLevel.MEDIUM, "Verify dev server or Grafana/app instance requires auth."),
        PortDefinition(3001, "http-dev", "Alt Web Dev Server", RiskLevel.MEDIUM, "Confirm this service is intentionally reachable."),
        PortDefinition(3306, "mysql", "MySQL / MariaDB", RiskLevel.CRITICAL, "Bind database to localhost or private subnet only."),
        PortDefinition(3389, "ms-wbt-server", "Remote Desktop (RDP)", RiskLevel.CRITICAL, "Frequent brute-force target. Place behind VPN and enforce NLA + MFA."),
        PortDefinition(3690, "svn", "Subversion", RiskLevel.MEDIUM, "Use SSH/HTTPS transport rather than svn://."),
        PortDefinition(4000, "http-dev", "App/API Server", RiskLevel.MEDIUM, "Ensure authentication and TLS termination are in place."),
        PortDefinition(4369, "epmd", "Erlang Port Mapper", RiskLevel.HIGH, "Internal cluster helper for RabbitMQ/CouchDB. Firewall externally."),
        PortDefinition(5000, "http-alt", "Flask/Registry/UPnP", RiskLevel.MEDIUM, "Check if UPnP or debug web console is exposed."),
        PortDefinition(5173, "vite-dev", "Vite Dev Server", RiskLevel.MEDIUM, "Development server should not run on production networks."),
        PortDefinition(5353, "mdns", "Multicast DNS", RiskLevel.LOW, "Standard LAN device discovery protocol."),
        PortDefinition(5432, "postgresql", "PostgreSQL Database", RiskLevel.CRITICAL, "Restrict pg_hba.conf and keep port private."),
        PortDefinition(5672, "amqp", "RabbitMQ / AMQP", RiskLevel.HIGH, "Enable TLS (5671) and remove guest credentials."),
        PortDefinition(5900, "vnc", "VNC Remote Desktop", RiskLevel.CRITICAL, "Weak default auth. Tunnel VNC inside SSH or VPN."),
        PortDefinition(5985, "winrm", "Windows Remote Mgmt", RiskLevel.HIGH, "Prefer WinRM over HTTPS (5986) and restrict admins."),
        PortDefinition(6379, "redis", "Redis Key-Value Store", RiskLevel.CRITICAL, "Often runs without auth. Bind to loopback and require ACL/TLS."),
        PortDefinition(6443, "k8s-api", "Kubernetes API Server", RiskLevel.HIGH, "Ensure RBAC, audit logging, and strict network allowlist."),
        PortDefinition(8000, "http-alt", "HTTP App Server", RiskLevel.MEDIUM, "Confirm auth and HTTPS reverse proxy are enabled."),
        PortDefinition(8008, "http-cast", "Cast / Alt HTTP", RiskLevel.LOW, "Common on smart TVs and local proxy appliances."),
        PortDefinition(8080, "http-proxy", "HTTP Proxy / Alt Web", RiskLevel.MEDIUM, "Check for exposed dashboards, Tomcat, or open proxy."),
        PortDefinition(8081, "http-alt", "Alt HTTP Admin", RiskLevel.MEDIUM, "Ensure authentication and TLS are enforced."),
        PortDefinition(8443, "https-alt", "HTTPS Alternate", RiskLevel.LOW, "Inspect certificate validity and admin portal access."),
        PortDefinition(8883, "mqtts", "MQTT over TLS", RiskLevel.LOW, "Ensure client credentials/certs are enforced."),
        PortDefinition(8888, "http-alt", "Jupyter / Alt Web", RiskLevel.HIGH, "Ensure token/password protection on notebook or admin apps."),
        PortDefinition(9000, "http-alt", "PHP-FPM / Portainer / MinIO", RiskLevel.HIGH, "Confirm management service is authenticated and firewalled."),
        PortDefinition(9042, "cassandra", "Apache Cassandra", RiskLevel.CRITICAL, "Keep database cluster ports isolated on private networks."),
        PortDefinition(9090, "prometheus", "Prometheus / Cockpit", RiskLevel.HIGH, "Metrics and admin consoles should not be publicly accessible."),
        PortDefinition(9100, "jetdirect", "Printer Raw / Node Exp.", RiskLevel.MEDIUM, "Restrict access to trusted LAN devices or monitoring servers."),
        PortDefinition(9200, "elasticsearch", "Elasticsearch HTTP", RiskLevel.CRITICAL, "Frequently leaked without auth. Enable security and firewall."),
        PortDefinition(9443, "https-alt", "HTTPS Admin Console", RiskLevel.LOW, "Verify valid certificate and MFA on admin UI."),
        PortDefinition(11211, "memcached", "Memcached", RiskLevel.CRITICAL, "Unauthenticated cache server. Bind strictly to localhost."),
        PortDefinition(27017, "mongodb", "MongoDB Database", RiskLevel.CRITICAL, "Ensure authentication is enabled and port is private.")
    ).associateBy { it.port }

    fun lookup(port: Int): PortDefinition {
        return definitions[port] ?: PortDefinition(
            port = port,
            service = "tcp-$port",
            description = "Custom or unregistered TCP service",
            risk = RiskLevel.LOW,
            recommendation = "Verify this listening port is expected and protected by authentication."
        )
    }

    /**
     * Parses a user-supplied port spec like "22, 80, 443, 8000-8010" safely.
     * Caps total ports at [maxPorts] to prevent resource exhaustion on mobile devices.
     */
    fun parsePortSpec(spec: String, maxPorts: Int = 2048): Result<List<Int>> {
        val cleaned = spec.trim()
        if (cleaned.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter at least one port or range (e.g. 22,80,443)."))
        }

        val ports = linkedSetOf<Int>()
        val tokens = cleaned.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (tokens.isEmpty()) {
            return Result.failure(IllegalArgumentException("Invalid port format."))
        }

        for (token in tokens) {
            if (token.contains("-")) {
                val parts = token.split("-")
                if (parts.size != 2) {
                    return Result.failure(IllegalArgumentException("Invalid range '$token'. Use start-end (e.g. 80-100)."))
                }
                val start = parts[0].trim().toIntOrNull()
                val end = parts[1].trim().toIntOrNull()
                if (start == null || end == null || start < 1 || end > 65535 || start > end) {
                    return Result.failure(IllegalArgumentException("Range '$token' must be between 1 and 65535."))
                }
                if (ports.size + (end - start + 1) > maxPorts) {
                    return Result.failure(IllegalArgumentException("Port list exceeds $maxPorts ports max for mobile scanning."))
                }
                for (p in start..end) ports.add(p)
            } else {
                val port = token.toIntOrNull()
                    ?: return Result.failure(IllegalArgumentException("Invalid port '$token'."))
                if (port !in 1..65535) {
                    return Result.failure(IllegalArgumentException("Port $port must be between 1 and 65535."))
                }
                if (ports.size + 1 > maxPorts) {
                    return Result.failure(IllegalArgumentException("Port list exceeds $maxPorts ports max."))
                }
                ports.add(port)
            }
        }
        return Result.success(ports.toList().sorted())
    }

    fun calculateSecurityScore(openResults: List<PortScanResult>): Int {
        var score = 100
        openResults.forEach { result ->
            score -= result.risk.penalty
            result.tlsInfo?.let { tls ->
                if (tls.isExpired) score -= 12
                else if (tls.daysRemaining in 0..14) score -= 5
                if (tls.isSelfSigned) score -= 6
            }
        }
        return score.coerceIn(0, 100)
    }

    fun isTlsPort(port: Int): Boolean = port in setOf(443, 465, 636, 993, 995, 2083, 2376, 6443, 8443, 8883, 9443)

    fun isHttpLikePort(port: Int): Boolean = port in setOf(80, 81, 591, 3000, 3001, 4000, 5000, 5173, 8000, 8008, 8080, 8081, 8888, 9000, 9090)

    fun plainSummary(port: Int): String = when (port) {
        23 -> "Older unencrypted remote login—anyone on the network can read passwords."
        21 -> "Plaintext file sharing—login details are sent without encryption."
        445, 139 -> "Windows/NAS file sharing is reachable on this network."
        3389 -> "Remote Desktop is open—a common target for password guessing."
        5900 -> "VNC screen-sharing is exposed and may have weak protection."
        3306, 5432, 1433, 1521, 27017, 6379, 9200, 11211 -> "A database or cache service is directly reachable over the network."
        2375 -> "Unencrypted Docker admin API—allows full control over the server."
        22 -> "Encrypted remote login (SSH). Normal on Linux/servers when key-locked."
        80 -> "Standard unencrypted website port. Best if redirected to HTTPS."
        443 -> "Encrypted HTTPS website port. Check certificate expiry below."
        53 -> "DNS name lookup service (normal on Wi-Fi routers)."
        else -> lookup(port).description
    }

    fun remediationSteps(port: Int): List<String> = when (port) {
        23 -> listOf(
            "Disable Telnet in your router, switch, or OS service settings immediately.",
            "Enable SSH (port 22) with strong passwords or SSH keys instead.",
            "Re-run a Quick Scan to verify port 23 shows Closed or Filtered."
        )
        21 -> listOf(
            "Turn off the FTP daemon on the host if file transfer isn't required.",
            "Switch to SFTP (over SSH port 22) or FTPS for encrypted transfers.",
            "Restrict access to trusted LAN IP addresses only."
        )
        445, 139 -> listOf(
            "Never forward port 445/139 on your router to the public internet.",
            "Disable SMBv1 and apply the latest OS / NAS firmware updates.",
            "Require user authentication instead of guest/anonymous shares."
        )
        3389 -> listOf(
            "Put Remote Desktop behind a private VPN instead of exposing it directly.",
            "Enable Network Level Authentication (NLA) and strong passwords/MFA.",
            "Block port 3389 on external firewall rules and re-verify."
        )
        5900 -> listOf(
            "Avoid exposing VNC directly; tunnel it over SSH or a VPN.",
            "Set a strong unique VNC password and restrict listening to localhost.",
            "Update the VNC server software to the latest patched version."
        )
        3306, 5432, 1433, 1521, 27017, 6379, 9200, 11211 -> listOf(
            "Bind the database/cache config to 127.0.0.1 or a private internal subnet.",
            "Enable authentication/ACLs and TLS encryption before re-exposing.",
            "Block this port at the host firewall for untrusted networks."
        )
        2375 -> listOf(
            "Immediately stop exposing the unencrypted Docker TCP socket on port 2375.",
            "Switch to the Unix socket or TLS-authenticated port 2376 with client certs.",
            "Audit running containers for any unauthorized images or tasks."
        )
        80 -> listOf(
            "Configure the web server to automatically redirect HTTP to HTTPS (443).",
            "Add the Strict-Transport-Security (HSTS) response header.",
            "Confirm no admin panels are reachable without authentication."
        )
        22 -> listOf(
            "Disable root password login (PermitRootLogin no) in sshd_config.",
            "Prefer SSH key-based authentication and turn off password logins if possible.",
            "Keep OpenSSH updated and consider fail2ban or firewall allowlisting."
        )
        else -> listOf(
            "Verify whether this service needs to be reachable from this network.",
            "Restrict access using your router or host firewall to trusted IPs only.",
            "Enable encryption (TLS) and strong authentication if the service stays active."
        )
    }
}
