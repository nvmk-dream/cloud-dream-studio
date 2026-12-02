package com.nvmkdream.clouddreamstudio.data

import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.InetAddress
import java.net.UnknownHostException
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object CloudDns : Dns {
    private data class CachedEntry(val ips: List<InetAddress>, val source: String, val expiresAt: Long)

    private val cache = ConcurrentHashMap<String, CachedEntry>()
    private val hostSource = ConcurrentHashMap<String, String>()

    // Direct IP DoH endpoints require zero system DNS (bypasses ISP NXDOMAIN on trycloudflare.com / lhr.life)
    private val dohClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    fun describeHost(host: String): String = hostSource[host.lowercase()] ?: "System DNS"

    override fun lookup(hostname: String): List<InetAddress> {
        val key = hostname.lowercase()
        val now = System.currentTimeMillis()
        cache[key]?.takeIf { it.expiresAt > now && it.ips.isNotEmpty() }?.let {
            hostSource[key] = it.source
            return it.ips
        }

        val systemIps = runCatching { Dns.SYSTEM.lookup(hostname) }.getOrNull()
        if (!systemIps.isNullOrEmpty()) {
            hostSource[key] = "System DNS"
            return systemIps
        }

        val doh1 = queryDoh(
            url = "https://1.1.1.1/dns-query?name=${URLEncoder.encode(hostname, "UTF-8")}&type=A",
            acceptJson = true,
            hostname = hostname
        )
        if (doh1.isNotEmpty()) {
            cache[key] = CachedEntry(doh1, "DoH 1.1.1.1", now + 180_000L)
            hostSource[key] = "DoH 1.1.1.1"
            return doh1
        }

        val doh2 = queryDoh(
            url = "https://8.8.8.8/resolve?name=${URLEncoder.encode(hostname, "UTF-8")}&type=A",
            acceptJson = false,
            hostname = hostname
        )
        if (doh2.isNotEmpty()) {
            cache[key] = CachedEntry(doh2, "DoH 8.8.8.8", now + 180_000L)
            hostSource[key] = "DoH 8.8.8.8"
            return doh2
        }

        throw UnknownHostException("Unable to resolve host \"$hostname\" (System DNS & DoH failed)")
    }

    private fun queryDoh(url: String, acceptJson: Boolean, hostname: String): List<InetAddress> {
        return runCatching {
            val req = Request.Builder().url(url).apply {
                if (acceptJson) header("Accept", "application/dns-json")
            }.get().build()
            dohClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return emptyList()
                val json = JSONObject(res.body?.string().orEmpty())
                val ans = json.optJSONArray("Answer") ?: return emptyList()
                buildList {
                    for (i in 0 until ans.length()) {
                        val rec = ans.optJSONObject(i) ?: continue
                        if (rec.optInt("type") == 1) {
                            val ipStr = rec.optString("data").trim()
                            if (ipStr.isNotBlank()) {
                                val bytes = InetAddress.getByName(ipStr).address
                                add(InetAddress.getByAddress(hostname, bytes))
                            }
                        }
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}
