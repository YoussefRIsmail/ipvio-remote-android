package com.ipvio.remote.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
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
import javax.net.SocketFactory

object IpvioScanner {
    val PORTS = (8765..8775).toList()

    data class ParsedLink(val host: String, val port: Int, val code: String)

    data class ScanStatus(
        val progress: Float = 0f,
        val subnets: List<String> = emptyList(),
        val checkedHosts: Int = 0,
        val totalHosts: Int = 0,
        val openPortsFound: Int = 0,
        val wifiBound: Boolean = false,
        val lastDiag: String = ""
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

    /** Finds the active Wi-Fi Network on dual-SIM phones so LAN traffic never routes over mobile data. */
    fun findWifiNetwork(context: Context?): Network? {
        if (context == null) return null
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return null
            @Suppress("DEPRECATION")
            cm.allNetworks.firstOrNull { net ->
                val caps = cm.getNetworkCapabilities(net)
                caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            } ?: cm.activeNetwork
        }.getOrNull()
    }

    private fun buildProbeClient(socketFactory: SocketFactory?): OkHttpClient {
        val b = OkHttpClient.Builder()
            .connectTimeout(1500, TimeUnit.MILLISECONDS)
            .readTimeout(2500, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(false)
        if (socketFactory != null) b.socketFactory(socketFactory)
        return b.build()
    }

    fun localSubnets(context: Context? = null): List<String> {
        val result = LinkedHashSet<String>()

        fun addIp(ip: String?) {
            if (ip.isNullOrBlank() || ip == "0.0.0.0" || ip.startsWith("127.")) return
            val parts = ip.split('.')
            if (parts.size == 4 && parts.all { it.toIntOrNull() in 0..255 }) {
                result.add("${parts[0]}.${parts[1]}.${parts[2]}")
            }
        }

        if (context != null) {
            runCatching {
                val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                val net = findWifiNetwork(context)
                val props = net?.let { cm?.getLinkProperties(it) }
                props?.linkAddresses?.forEach { la ->
                    val addr = la.address
                    if (addr is Inet4Address && !addr.isLoopbackAddress) addIp(addr.hostAddress)
                }
            }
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

        runCatching {
            val ifaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching
            for (iface in ifaces) {
                if (!iface.isUp || iface.isLoopback) continue
                for (addr in iface.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) addIp(addr.hostAddress)
                }
            }
        }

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

    /** Connects over the explicit Wi-Fi socketFactory when available. Returns null if open, or error reason. */
    private fun checkPort(host: String, port: Int, timeoutMs: Int, sf: SocketFactory?): String? {
        return try {
            val sock = sf?.createSocket() ?: Socket()
            sock.use { s ->
                s.connect(InetSocketAddress(host, port), timeoutMs)
                null
            }
        } catch (e: Exception) {
            e.message?.take(48) ?: e.javaClass.simpleName
        }
    }

    suspend fun probeHostPort(host: String, port: Int, client: OkHttpClient, sf: SocketFactory?): DiscoveredTv? =
        withContext(Dispatchers.IO) {
            val start = System.currentTimeMillis()
            if (checkPort(host, port, 1200, sf) != null) return@withContext null

            val verified = runCatching {
                val req = Request.Builder().url("http://$host:$port/r").header("Accept", "text/html").build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val body = resp.body?.string().orEmpty()
                        body.contains("IPVIO", ignoreCase = true) ||
                            body.contains("/api/", ignoreCase = true) ||
                            body.contains("code", ignoreCase = true) ||
                            port in PORTS
                    } else false
                }
            }.getOrDefault(false)

            if (verified) return@withContext DiscoveredTv(host, port, (System.currentTimeMillis() - start).coerceAtLeast(1))

            val rootOk = runCatching {
                val req = Request.Builder().url("http://$host:$port/").header("Accept", "text/html").build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val body = resp.body?.string().orEmpty()
                        body.contains("IPVIO", ignoreCase = true) || body.contains("M3U", ignoreCase = true)
                    } else false
                }
            }.getOrDefault(false)

            if (rootOk) DiscoveredTv(host, port, (System.currentTimeMillis() - start).coerceAtLeast(1)) else null
        }

    suspend fun scanLan(
        context: Context? = null,
        priorityHosts: List<String> = emptyList(),
        onStatus: (ScanStatus) -> Unit = {},
        onFound: (DiscoveredTv) -> Unit = {}
    ): List<DiscoveredTv> = coroutineScope {
        val wifiNet = findWifiNetwork(context)
        val sf = wifiNet?.socketFactory
        val client = buildProbeClient(sf)
        val subnets = localSubnets(context)
        val wifiBound = wifiNet != null

        val found = ArrayList<DiscoveredTv>()
        var openCount = 0
        var lastDiag = ""

        // Step 1: Test priority hosts ALONE first (no SYN flood!) with generous 1400ms timeout
        val prio = priorityHosts.filter { it.isNotBlank() }.distinct()
        for (h in prio) {
            val err = withContext(Dispatchers.IO) { checkPort(h, 8765, 1400, sf) }
            if (err == null) {
                openCount++
                val tv = probeHostPort(h, 8765, client, sf)
                if (tv != null) {
                    found.add(tv)
                    onFound(tv)
                }
            } else {
                lastDiag = "$h:8765 ($err)"
            }
        }

        // Build full subnet targets excluding already checked priority hosts
        val targets = LinkedHashSet<String>().apply {
            subnets.forEach { sub -> for (i in 1..254) add("$sub.$i") }
        }.filterNot { it in prio }

        val total = targets.size + prio.size
        var checked = prio.size
        onStatus(ScanStatus(checked.toFloat() / total.coerceAtLeast(1), subnets, checked, total, openCount, wifiBound, lastDiag))

        // Gentle concurrency (16) so ISP/home routers NEVER drop SYN packets!
        val semaphore = Semaphore(16)

        if (found.isEmpty()) {
            targets.map { host ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        val open = checkPort(host, 8765, 700, sf) == null
                        val tv = if (open) {
                            synchronized(found) { openCount++ }
                            probeHostPort(host, 8765, client, sf)
                        } else null
                        synchronized(found) {
                            checked++
                            if (tv != null && found.none { it.id == tv.id }) {
                                found.add(tv)
                                onFound(tv)
                            }
                            onStatus(
                                ScanStatus(
                                    progress = (checked.toFloat() / total.coerceAtLeast(1)) * 0.85f,
                                    subnets = subnets,
                                    checkedHosts = checked,
                                    totalHosts = total,
                                    openPortsFound = openCount,
                                    wifiBound = wifiBound,
                                    lastDiag = lastDiag
                                )
                            )
                        }
                    }
                }
            }.awaitAll()
        }

        // Pass 2: sweep ports 8766..8775 if still nothing found on 8765
        if (found.isEmpty()) {
            val extraPorts = PORTS.drop(1)
            val sweepHosts = prio + targets
            val totalExtra = sweepHosts.size * extraPorts.size
            var doneExtra = 0
            sweepHosts.flatMap { host ->
                extraPorts.map { port ->
                    async(Dispatchers.IO) {
                        semaphore.withPermit {
                            val open = checkPort(host, port, 500, sf) == null
                            val tv = if (open) {
                                synchronized(found) { openCount++ }
                                probeHostPort(host, port, client, sf)
                            } else null
                            synchronized(found) {
                                doneExtra++
                                if (tv != null && found.none { it.id == tv.id }) {
                                    found.add(tv)
                                    onFound(tv)
                                }
                                onStatus(
                                    ScanStatus(
                                        progress = 0.85f + (doneExtra.toFloat() / totalExtra.coerceAtLeast(1)) * 0.15f,
                                        subnets = subnets,
                                        checkedHosts = total,
                                        totalHosts = total,
                                        openPortsFound = openCount,
                                        wifiBound = wifiBound,
                                        lastDiag = lastDiag
                                    )
                                )
                            }
                        }
                    }
                }
            }.awaitAll()
        }

        onStatus(ScanStatus(1f, subnets, total, total, openCount, wifiBound, lastDiag))
        found.sortedBy { it.latencyMs }
    }
}
