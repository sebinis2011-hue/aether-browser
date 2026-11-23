package org.aether.browser.navigation

import java.net.IDN
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Pure address-bar policy. Only HTTP(S) navigation is accepted; other
 * schemes are rejected instead of being passed to platform intent handlers.
 */
class NavigationResolver(
    private val searchUrl: String = "https://www.google.com/search"
) {
    fun resolve(input: String): String? {
        val value = input.trim()
        if (value.isEmpty()) return null

        val scheme = SCHEME_PREFIX.find(value)?.groupValues?.get(1)?.lowercase()
        if (scheme == "http" || scheme == "https") {
            return normalizeHttpUrl(value)
        }
        if (scheme != null && !isHostWithPort(value)) {
            return null
        }

        if (value.startsWith("//")) {
            return normalizeHttpUrl("https:$value")
        }

        if (value.any(Char::isWhitespace)) return search(value)
        if (looksLikeHostOrAddress(value)) {
            return normalizeHttpUrl("https://$value")
        }

        return search(value)
    }

    private fun normalizeHttpUrl(value: String): String? = runCatching {
        val uri = URI(value)
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "http" && scheme != "https") return null
        if (uri.rawUserInfo != null) return null
        val originalHost = uri.host ?: return null
        if (originalHost.isBlank() || uri.port > 65535) return null

        val host = if (originalHost.startsWith("[") && originalHost.endsWith("]")) {
            originalHost.removePrefix("[").removeSuffix("]")
        } else {
            IDN.toASCII(originalHost)
        }
        URI(
            scheme,
            null,
            host,
            uri.port,
            uri.path.ifEmpty { "/" },
            uri.query,
            uri.fragment
        ).toASCIIString()
    }.getOrNull()

    private fun looksLikeHostOrAddress(value: String): Boolean {
        if (value.equals("localhost", ignoreCase = true)) return true
        if (value.startsWith("[") && value.contains("]")) {
            return runCatching { URI("https://$value").host != null }.getOrDefault(false)
        }

        val authority = value.substringBefore('/')
        val host = authority.substringBefore(':')
        if (host.isBlank()) return false

        if (IPV4_PATTERN.matches(host)) {
            return host.split('.').all { octet ->
                octet.toIntOrNull()?.let { it in 0..255 } == true
            }
        }

        val asciiHost = runCatching { IDN.toASCII(host) }.getOrNull() ?: return false
        return asciiHost.equals("localhost", ignoreCase = true) || asciiHost.contains('.')
    }

    private fun isHostWithPort(value: String): Boolean {
        val authority = value.substringBefore('/')
        val colon = authority.lastIndexOf(':')
        if (colon <= 0 || colon == authority.lastIndex) return false
        val port = authority.substring(colon + 1).toIntOrNull() ?: return false
        if (port !in 1..65535) return false
        val host = authority.substring(0, colon)
        return host.equals("localhost", ignoreCase = true) ||
            host.contains('.') ||
            (host.startsWith("[") && host.endsWith("]"))
    }

    private fun search(query: String): String {
        val separator = if (searchUrl.contains('?')) '&' else '?'
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
            .replace("+", "%20")
        return "$searchUrl$separator" + "q=$encoded"
    }

    private companion object {
        val SCHEME_PREFIX = Regex("^([A-Za-z][A-Za-z0-9+.-]*):")
        val IPV4_PATTERN = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")
    }
}
