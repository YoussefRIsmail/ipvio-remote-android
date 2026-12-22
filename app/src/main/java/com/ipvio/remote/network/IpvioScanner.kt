package com.ipvio.remote.network

import android.net.Uri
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
import java.net.NetworkInterface
import java.util.concurrent.TimeUnit

object IpvioScanner {
    val PORTS = (8765..8775).toList()

    private val probeClient = OkHttpClient.Builder()
        .connectTimeout(420, TimeUnit.MILLISECONDS)
        .readTimeout(600, TimeUnit.MILLISECONDS)
        .retryOnConnectionFailure(false)
        .build()

    data class ParsedLink(val host: String, val port: Int, val code: String)

    /** Parses a pasted URL like http://192.168.1.5:8765/r?code=7992 */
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

    /** Finds local IPv4 subnets like "192.168.1" from active Wi-Fi/LAN interfaces. */
    fun localSubnets(): List<String> {
        val result = LinkedHashSet<String>()
        runCatching {
            val ifaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching
            for (iface in ifaces) {
                if (!iface.isUp || iface.isLoopback) continue
                for (addr in iface.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        val ip = addr.hostAddress ?: continue
                        val prefix = ip.substringBeforeLast('.', "")
                        if (prefix.count { it == '.' } == 2) {
                            result.add(prefix)
                        }
                    }
                }
            }
        }
        return result.toList()
    }

    suspend fun probeHostPort(host: String, port: Int): DiscoveredTv? = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        runCatching {
            val req = Request.Builder()
                .url("http://$host:$port/r")
                .header("Accept", "text/html")
                .build()
            probeClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val body = resp.body?.string().orEmpty()
                if (body.contains("IPVIO", ignoreCase = true) || body.contains("/api/", ignoreCase = true)) {
                    DiscoveredTv(host, port, (System.currentTimeMillis() - start).coerceAtLeast(1))
                } else null
            }
        }.getOrNull()
    }

    /**
     * Scans the local /24 subnet(s) in parallel (primarily port 8765, then fallback ports 8766..8775 if needed)
     * and reports progress from 0f..1f.
     */
    suspend fun scanLan(
        onProgress: (Float) -> Unit = {},
        onFound: (DiscoveredTv) -> Unit = {}
    ): List<DiscoveredTv> = coroutineScope {
        val subnets = localSubnets()
        if (subnets.isEmpty()) {
            onProgress(1f)
            return@coroutineScope emptyList()
        }
        val targets = subnets.flatMap { sub -> (1..254).map { i -> "$sub.$i" } }
        val semaphore = Semaphore(48)
        var done = 0
        val total = targets.size
        val found = ArrayList<DiscoveredTv>()

        // Fast pass on primary port 8765
        val jobs = targets.map { host ->
            async(Dispatchers.IO) {
                semaphore.withPermit {
                    val tv = probeHostPort(host, 8765)
                    synchronized(found) {
                        done++
                        onProgress(done.toFloat() / total * 0.85f)
                        if (tv != null) {
                            found.add(tv)
                            onFound(tv)
                        }
                    }
                    tv
                }
            }
        }
        jobs.awaitAll()

        // Secondary pass if nothing was found on 8765 (check 8766..8775)
        if (found.isEmpty()) {
            val extraPorts = PORTS.drop(1)
            val totalExtra = targets.size * extraPorts.size
            var doneExtra = 0
            val extraJobs = targets.flatMap { host ->
                extraPorts.map { port ->
                    async(Dispatchers.IO) {
                        semaphore.withPermit {
                            val tv = probeHostPort(host, port)
                            synchronized(found) {
                                doneExtra++
                                onProgress(0.85f + (doneExtra.toFloat() / totalExtra) * 0.15f)
                                if (tv != null && found.none { it.id == tv.id }) {
                                    found.add(tv)
                                    onFound(tv)
                                }
                            }
                            tv
                        }
                    }
                }
            }
            extraJobs.awaitAll()
        }

        onProgress(1f)
        found.sortedBy { it.latencyMs }
    }
}
