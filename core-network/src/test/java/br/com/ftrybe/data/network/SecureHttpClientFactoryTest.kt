package br.com.ftrybe.data.network

import okhttp3.ConnectionSpec
import okhttp3.TlsVersion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecureHttpClientFactoryTest {

    @Test
    fun `client only allows TLS 1_2 and 1_3`() {
        val spec = SecureHttpClientFactory.create().connectionSpecs.single()
        assertTrue(spec.isTls)
        assertEquals(listOf(TlsVersion.TLS_1_3, TlsVersion.TLS_1_2), spec.tlsVersions)
    }

    @Test
    fun `client never allows cleartext or legacy TLS`() {
        val specs = SecureHttpClientFactory.create().connectionSpecs
        assertFalse(specs.contains(ConnectionSpec.CLEARTEXT))
        assertFalse(specs.any { !it.isTls })
        val versions = specs.flatMap { it.tlsVersions.orEmpty() }
        assertFalse(versions.contains(TlsVersion.TLS_1_1) || versions.contains(TlsVersion.TLS_1_0))
    }

    @Test
    fun `client does not follow redirects from https to http`() {
        assertFalse(SecureHttpClientFactory.create().followSslRedirects)
    }
}
