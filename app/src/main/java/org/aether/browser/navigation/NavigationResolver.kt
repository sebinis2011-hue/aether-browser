package org.aether.browser.navigation

import java.net.IDN
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Pure address-bar policy. Only HTTP(S) navigation is accepted; all other
 * input is treated as a search query or rejected rather than passed to
 * platform intent handlers.
 */
class NavigationResolver(
    private val searchUrl: String = "https://www.google.com/search"
) {
    fun resolve(input: String): String? {
        val value = input.trim()
        if (value.isEmpty()) return null

        val schemeMatch = SCHEME_PREFIX.find(value)
        if (schemeMatch != null) {
            val scheme = schemeMatch.groupValues[1].lowercase()
            if (scheme != "http" && scheme != "https") return null
            return normalizeHttpUrl(value)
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
        val host = uri.host ?: return null
        if (host.isBlank()) return null
        URI(
            scheme,
            null,
            host,
            uri.port,
            uri.rawPath.ifEmpty { "/" },
            uri.rawQuery,
            uri.rawFragment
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

        val asciiHost = runCatching { IDN.toASCII(host) }.getOrNull() ?: return false
        if (asciiHost.equals("localhost", ignoreCase = true)) return true
        if (asciiHost.contains('.')) return true

        return IPV4_PATTERN.matches(host) && host.split('.').all {
            it.toIntOrNull() in 0..255
        }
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
