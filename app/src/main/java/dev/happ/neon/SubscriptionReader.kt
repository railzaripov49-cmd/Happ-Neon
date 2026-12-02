package dev.happ.neon

import android.net.Uri
import android.util.Base64
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class SubscriptionServer(
    val name: String,
    val location: String,
    val protocol: String,
    val address: String,
    val port: Int?,
    val category: ServerCategory
)

enum class ServerCategory { WHITELIST, NORMAL }

object SubscriptionReader {
    fun load(link: String): List<SubscriptionServer> {
        val connection = (URL(link).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 20000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "Happ-Neon/0.1 Android")
            instanceFollowRedirects = true
        }
        val body = try {
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
        require(body.isNotBlank()) { "Сервер подписки вернул пустой ответ" }

        val decoded = decodeSubscription(body)
        val entries = decoded.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
        val servers = entries.mapNotNull { parseEntry(it) }.toList()
        require(servers.isNotEmpty()) {
            "Не удалось распознать серверы. Формат подписки может быть несовместим."
        }
        return servers
    }

    private fun decodeSubscription(raw: String): String {
        val text = raw.trim()
        if (text.contains("://")) return text
        val compact = text.replace("\\s".toRegex(), "")
        val candidates = listOf(Base64.DEFAULT, Base64.NO_WRAP, Base64.URL_SAFE or Base64.NO_WRAP)
        for (flags in candidates) {
            try {
                val result = Base64.decode(compact, flags).toString(Charsets.UTF_8)
                if (result.contains("://")) return result
            } catch (_: IllegalArgumentException) { }
        }
        return text
    }

    private fun parseEntry(line: String): SubscriptionServer? {
        if (line.startsWith("vmess://", true)) {
            return try {
                val payload = line.substringAfter("://").substringBefore("#")
                val json = JSONObject(Base64.decode(payload, Base64.DEFAULT).toString(Charsets.UTF_8))
                val name = json.optString("ps").ifBlank { json.optString("add") }
                val address = json.optString("add")
                SubscriptionServer(
                    name = name.ifBlank { "VMess server" },
                    location = name,
                    protocol = "VMess",
                    address = address,
                    port = json.optInt("port").takeIf { it > 0 },
                    category = categoryFor(name)
                )
            } catch (_: Exception) { null }
        }

        val scheme = line.substringBefore("://", "").lowercase()
        if (scheme !in setOf("vless", "trojan", "ss", "socks", "http", "https", "hysteria2", "hy2", "tuic")) return null
        return try {
            val uri = Uri.parse(line)
            val label = Uri.decode(uri.fragment.orEmpty()).substringBefore("|").trim()
            val host = uri.host.orEmpty()
            if (host.isBlank()) return null
            val protocol = when (scheme) {
                "hy2" -> "Hysteria2"
                else -> scheme.uppercase()
            }
            SubscriptionServer(
                name = label.ifBlank { host },
                location = label.ifBlank { host },
                protocol = protocol,
                address = host,
                port = uri.port.takeIf { it > 0 },
                category = categoryFor("$label $line")
            )
        } catch (_: Exception) { null }
    }

    private fun categoryFor(value: String): ServerCategory =
        if (value.contains("💵")) ServerCategory.WHITELIST else ServerCategory.NORMAL
}
