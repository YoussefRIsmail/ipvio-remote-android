package com.ipvio.remote.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Uri
import android.net.wifi.WifiManager
import com.ipvio.remote.data.DiscoveredTv
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.util.concurrent.TimeUnit

object IpvioScanner {
    val PORTS = (8765..8775).toList()

    private val probeClient = OkHttpClient.Builder()
        .connectTimeout(1500, TimeUnit.MILLISECONDS)
        .readTimeout(2500, TimeUnit.MILLISECONDS)
        .retryOnConnectionFailure(false)
        .build()

    data class ParsedLink(val host: String, val port: Int, val code: String)

    data class ScanStatus(
        val progress: Float = 0f,
        val subnets: List<String> = emptyList(),
        val checkedHosts: Int = 0,
        val totalHosts: Int = 0,
        val openPortsFound: Int = 0
    )

    fun parseUrl(input: String): ParsedLink? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        val normalized = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "http://$trimmed"
        return runCatching {
            val uri = Uri.parse(normalized)
            val host = uri.host ?: return null
            val port = if (uri.port > 0) uri.port else 8765
            val code = uri.getQueryParameter("code").orEmpty().filter { it.isDigit() }.take(4)
            ParsedLink(host, port, code)
        }.getOrNull()
    }

    /**
     * Reliably discovers local IPv4 subnets using ConnectivityManager LinkProperties,
     * WifiManager IPv4 fallback, NetworkInterface enumeration, and common router defaults.
     */
    fun localSubnets(context: Context? = null): List<String> {
        val result = LinkedHashSet<String>()

        fun addIp(ip: String?) {
            if (ip.isNullOrBlank() || ip == "0.0.0.0" || ip.startsWith("127.")) return
            val parts = ip.split('.')
            if (parts.size == 4 && parts.all { it.toIntOrNull() in 0..255 }) {
                result.add("${parts[0]}.${parts[1]}.${parts[2]}")
            }
        }

        // 1. Official Android ConnectivityManager LinkProperties (most reliable on Android 7-15)
        if (context != null) {
            runCatching {
                val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                val active = cm?.activeNetwork
                val props = active?.let { cm.getLinkProperties(it) }
                props?.linkAddresses?.forEach { la ->
                    val addr = la.address
                    if (addr is Inet4Address && !addr.isLoopbackAddress) addIp(addr.hostAddress)
                }
            }
            // 2. WifiManager fallback
            runCatching {
                val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                @Suppress("DEPRECATION")
                val ipInt = wm?.connectionInfo?.ipAddress ?: 0
                if (ipInt != 0) {
                    val ip = "${ipInt and 0xff}.${ipInt shr 8 and 0xff}.${ipInt shr 16 and 0xff}.${ipInt shr 24 and 0xff}"
                    addIp(ip)
                }
            }
        }

        // 3. NetworkInterface scan (catches Wi-Fi, Ethernet, hotspot, Tailscale/VPN LAN bridges)
        runCatching {
            val ifaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching
            for (iface in ifaces) {
                if (!iface.isUp || iface.isLoopback) continue
                for (addr in iface.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        addIp(addr.hostAddress)
                    }
                }
            }
        }

        // 4. Prioritize private LAN subnets (192.168.*, 10.*, 172.16-31.*)
        val sorted = result.sortedBy { sub ->
            when {
                sub.startsWith("192.168.") -> 0
                sub.startsWith("10.") -> 1
                sub.startsWith("172.") -> 2
                else -> 3
            }
        }

        return if (sorted.isNotEmpty()) sorted.take(2) else listOf("192.168.1", "192.168.0")
    }

    /** Fast TCP port check — avoids OkHttp pool overhead and works reliably on busy home Wi-Fi. */
    private fun isPortOpen(host: String, port: Int, timeoutMs: Int = 550): Boolean =
        runCatching {
            Socket().use { s ->
                s.connect(InetSocketAddress(host, port), timeoutMs)
                true
            }
        }.getOrDefault(false)

    /** Verifies via unauthenticated GET /r (safe: never triggers the 5-wrong-code lockout!). */
    suspend fun probeHostPort(host: String, port: Int): DiscoveredTv? = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        if (!isPortOpen(host, port, 700)) return@withContext null

        val verified = runCatching {
            val req = Request.Builder().url("http://$host:$port/r").header("Accept", "text/html").build()
            probeClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    body.contains("IPVIO", ignoreCase = true) ||
                        body.contains("/api/", ignoreCase = true) ||
                        body.contains("code", ignoreCase = true) ||
                        port in PORTS
                } else false
            }
        }.getOrDefault(false)

        if (verified) {
            return@withContext DiscoveredTv(host, port, (System.currentTimeMillis() - start).coerceAtLeast(1))
        }

        // Fallback unauthenticated check on GET /
        val rootOk = runCatching {
            val req = Request.Builder().url("http://$host:$port/").header("Accept", "text/html").build()
            probeClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    body.contains("IPVIO", ignoreCase = true) || body.contains("M3U", ignoreCase = true)
                } else false
            }
        }.getOrDefault(false)

        if (rootOk) DiscoveredTv(host, port, (System.currentTimeMillis() - start).coerceAtLeast(1)) else null
    }

    /**
     * Scans saved/priority hosts first, then performs a fast parallel TCP scan across the local subnet(s)
     * on primary port 8765, followed by secondary ports 8766..8775 for any device not found on 8765.
     */
    suspend fun scanLan(
        context: Context? = null,
        priorityHosts: List<String> = emptyList(),
        onStatus: (ScanStatus) -> Unit = {},
        onFound: (DiscoveredTv) -> Unit = {}
    ): List<DiscoveredTv> = coroutineScope {
        val subnets = localSubnets(context)
        val targets = LinkedHashSet<String>().apply {
            priorityHosts.filter { it.isNotBlank() }.forEach { add(it) }
            subnets.forEach { sub -> for (i in 1..254) add("$sub.$i") }
        }.toList()

        val found = ArrayList<DiscoveredTv>()
        val semaphore = Semaphore(64)
        var checked = 0
        var openCount = 0
        val total = targets.size

        onStatus(ScanStatus(0f, subnets, 0, total, 0))

        // Pass 1: Fast TCP + HTTP verify on primary port 8765
        targets.map { host ->
            async(Dispatchers.IO) {
                semaphore.withPermit {
                    val open = isPortOpen(host, 8765, 650)
                    val tv = if (open) {
                        synchronized(found) { openCount++ }
                        probeHostPort(host, 8765)
                    } else null
                    synchronized(found) {
                        checked++
                        if (tv != null && found.none { it.id == tv.id }) {
                            found.add(tv)
                            onFound(tv)
                        }
                        onStatus(
                            ScanStatus(
                                progress = (checked.toFloat() / total) * 0.85f,
                                subnets = subnets,
                                checkedHosts = checked,
                                totalHosts = total,
                                openPortsFound = openCount
                            )
                        )
                    }
                }
            }
        }.awaitAll()

        // Pass 2: If nothing found on 8765, sweep ports 8766..8775 quickly via TCP connect
        if (found.isEmpty()) {
            val extraPorts = PORTS.drop(1)
            val totalExtra = targets.size * extraPorts.size
            var doneExtra = 0
            targets.flatMap { host ->
                extraPorts.map { port ->
                    async(Dispatchers.IO) {
                        semaphore.withPermit {
                            val open = isPortOpen(host, port, 450)
                            val tv = if (open) {
                                synchronized(found) { openCount++ }
                                probeHostPort(host, port)
                            } else null
                            synchronized(found) {
                                doneExtra++
                                if (tv != null && found.none { it.id == tv.id }) {
                                    found.add(tv)
                                    onFound(tv)
                                }
                                onStatus(
                                    ScanStatus(
                                        progress = 0.85f + (doneExtra.toFloat() / totalExtra) * 0.15f,
                                        subnets = subnets,
                                        checkedHosts = checked,
                                        totalHosts = total,
                                        openPortsFound = openCount
                                    )
                                )
                            }
                        }
                    }
                }
            }.awaitAll()
        }

        onStatus(ScanStatus(1f, subnets, total, total, openCount))
        found.sortedBy { it.latencyMs }
    }
}
