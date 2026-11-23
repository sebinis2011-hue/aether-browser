package org.aether.browser.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NavigationResolverTest {
    private val resolver = NavigationResolver()

    @Test
    fun blankInputIsIgnored() {
        assertNull(resolver.resolve("   "))
    }

    @Test
    fun domainGetsHttpsScheme() {
        assertEquals("https://youtube.com/", resolver.resolve("youtube.com"))
    }

    @Test
    fun hostPortAndPathArePreserved() {
        assertEquals(
            "https://localhost:8080/status",
            resolver.resolve("localhost:8080/status")
        )
    }

    @Test
    fun explicitHttpSchemeIsPreserved() {
        assertEquals("http://example.org/", resolver.resolve("http://example.org"))
    }

    @Test
    fun searchTextIsEncodedAsAQueryParameter() {
        assertEquals(
            "https://www.google.com/search?q=fate%20grand%20order",
            resolver.resolve("fate grand order")
        )
    }

    @Test
    fun nonHttpSchemesAreRejected() {
        assertNull(resolver.resolve("javascript:alert(1)"))
        assertNull(resolver.resolve("file:///data/local/tmp/page.html"))
        assertNull(resolver.resolve("data:text/html,hello"))
    }

    @Test
    fun malformedIpv4IsNotTreatedAsAHost() {
        assertEquals(
            "https://www.google.com/search?q=999.999.999.999",
            resolver.resolve("999.999.999.999")
        )
    }

    @Test
    fun urlCredentialsAreRejected() {
        assertNull(resolver.resolve("https://user:password@example.org"))
    }

    @Test
    fun unicodeDomainIsConvertedToAscii() {
        assertEquals(
            "https://xn--bcher-kva.example/",
            resolver.resolve("bücher.example")
        )
    }
    @Test
    fun encodedPathIsPreserved() {
        assertEquals(
            "https://example.org/a%2Fb",
            resolver.resolve("https://example.org/a%2Fb")
        )
    }

    @Test
    fun ipv6LiteralIsAccepted() {
        assertEquals("https://[::1]/", resolver.resolve("[::1]"))
    }

    @Test
    fun invalidPortsAreRejected() {
        assertNull(resolver.resolve("example.org:99999"))
    }

}
