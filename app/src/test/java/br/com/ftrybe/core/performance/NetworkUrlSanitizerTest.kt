package br.com.ftrybe.core.performance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NetworkUrlSanitizerTest {

    @Test
    fun `strips query fragment and userinfo from https urls`() {
        assertEquals(
            "https://api.example.com/v1/profile",
            NetworkUrlSanitizer.sanitize("https://user:pass@api.example.com/v1/profile?token=abc#frag"),
        )
    }

    @Test
    fun `keeps explicit port`() {
        assertEquals(
            "https://api.example.com:8443/health",
            NetworkUrlSanitizer.sanitize("https://api.example.com:8443/health?x=1"),
        )
    }

    @Test
    fun `rejects non https urls`() {
        assertNull(NetworkUrlSanitizer.sanitize("http://api.example.com/v1"))
        assertNull(NetworkUrlSanitizer.sanitize("not a url"))
    }
}
