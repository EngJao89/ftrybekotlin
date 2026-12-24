package br.com.ftrybe.core.logging

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogSanitizerTest {

    @Test
    fun `masks emails`() {
        val result = LogSanitizer.sanitize("falha ao enviar para maria.silva+x@exemplo.com.br agora")
        assertEquals("falha ao enviar para [email] agora", result)
    }

    @Test
    fun `masks cpf with and without punctuation`() {
        assertEquals("cpf [cpf] e [cpf]", LogSanitizer.sanitize("cpf 123.456.789-09 e 12345678909"))
    }

    @Test
    fun `masks bearer tokens and jwt`() {
        // Montado em partes para não deixar um JWT completo no código-fonte (scanners de segredos).
        val jwt = listOf("eyJhbGciOiJIUzI1NiJ9", "eyJzdWIiOiIxMjM0NTYifQ", "c2lnbmF0dXJl").joinToString(".")
        val result = LogSanitizer.sanitize("Authorization header Bearer abc.DEF-123 jwt=$jwt")
        assertFalse(result.contains("abc.DEF-123"))
        assertFalse(result.contains(jwt))
    }

    @Test
    fun `masks secret key value pairs`() {
        val result = LogSanitizer.sanitize("GET /x?token=abc123&senha=\"p@ss word\" api_key: xyz")
        assertFalse(result.contains("abc123"))
        assertFalse(result.contains("p@ss word"))
        assertFalse(result.contains("xyz"))
        assertTrue(result.contains("token=${LogSanitizer.REDACTED}"))
    }

    @Test
    fun `masks card numbers but keeps timestamps`() {
        assertEquals("[card] / [card]", LogSanitizer.sanitize("4111 1111 1111 1111 / 4111111111111111"))
        assertEquals("ts=1766418000000", LogSanitizer.sanitize("ts=1766418000000"))
    }

    @Test
    fun `keeps harmless text untouched`() {
        val text = "Profile carregado em 120 ms (state=Success)"
        assertEquals(text, LogSanitizer.sanitize(text))
    }

    @Test
    fun `redacts attribute values by sensitive key and sanitizes the others`() {
        val result = LogSanitizer.sanitizeAttributes(
            mapOf(
                "user_email" to "a@b.com",
                "AuthToken" to "abc",
                "screen" to "profile",
                "detail" to "erro para a@b.com",
            ),
        )
        assertEquals(LogSanitizer.REDACTED, result["user_email"])
        assertEquals(LogSanitizer.REDACTED, result["AuthToken"])
        assertEquals("profile", result["screen"])
        assertEquals("erro para [email]", result["detail"])
    }
}
