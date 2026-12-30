package br.com.ftrybe.core.logging

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AppLoggerTest {

    private class RecordingSink : RemoteLogSink {
        data class Entry(val level: LogLevel, val tag: String, val message: String, val attributes: Map<String, String>)
        data class Captured(
            val tag: String,
            val message: String,
            val throwable: Throwable,
            val attributes: Map<String, String>,
        )

        val logs = mutableListOf<Entry>()
        val captured = mutableListOf<Captured>()

        override fun log(level: LogLevel, tag: String, message: String, attributes: Map<String, String>) {
            logs += Entry(level, tag, message, attributes)
        }

        override fun captureException(
            tag: String,
            message: String,
            throwable: Throwable,
            attributes: Map<String, String>,
        ) {
            captured += Captured(tag, message, throwable, attributes)
        }
    }

    private val sink = RecordingSink()

    @Before
    fun setUp() {
        AppLogger.init(isDebuggable = false)
        AppLogger.installRemote(sink)
    }

    @After
    fun tearDown() {
        AppLogger.installRemote(null)
    }

    @Test
    fun `info and warn are forwarded as structured logs without capturing exceptions`() {
        AppLogger.i("Tag", "hello", mapOf("feature" to "home"))
        AppLogger.w("Tag", "careful")

        assertEquals(listOf(LogLevel.INFO, LogLevel.WARN), sink.logs.map { it.level })
        assertEquals(mapOf("feature" to "home"), sink.logs.first().attributes)
        assertTrue(sink.captured.isEmpty())
    }

    @Test
    fun `error with throwable is logged and captured as an event`() {
        val boom = IllegalStateException("boom")
        AppLogger.e("Tag", "failed", boom, mapOf("screen" to "profile"))

        assertEquals(LogLevel.ERROR, sink.logs.single().level)
        val captured = sink.captured.single()
        assertSame(boom, captured.throwable)
        assertEquals(mapOf("screen" to "profile"), captured.attributes)
    }

    @Test
    fun `error without throwable is only logged`() {
        AppLogger.e("Tag", "failed")
        assertEquals(1, sink.logs.size)
        assertTrue(sink.captured.isEmpty())
    }

    @Test
    fun `debug is never sent to the remote sink`() {
        AppLogger.d("Tag", "verbose")
        assertTrue(sink.logs.isEmpty())
    }

    @Test
    fun `personal data is sanitized before reaching the sink`() {
        AppLogger.w(
            "Tag",
            "sync falhou para maria@exemplo.com token=abc",
            attributes = mapOf("cpf" to "123.456.789-09"),
        )
        AppLogger.e("Tag", "erro 12345678909", RuntimeException("x"))

        val warn = sink.logs.first()
        assertEquals("sync falhou para [email] token=${LogSanitizer.REDACTED}", warn.message)
        assertEquals(mapOf("cpf" to LogSanitizer.REDACTED), warn.attributes)
        assertEquals("erro [cpf]", sink.captured.single().message)
    }

    @Test
    fun `a failing sink never breaks the caller`() {
        AppLogger.installRemote(object : RemoteLogSink {
            override fun log(level: LogLevel, tag: String, message: String, attributes: Map<String, String>) =
                error("sink down")

            override fun captureException(
                tag: String,
                message: String,
                throwable: Throwable,
                attributes: Map<String, String>,
            ) = error("sink down")
        })
        AppLogger.e("Tag", "still fine", RuntimeException("x"))
    }

    @Test
    fun `no remote sink means logging is a no-op`() {
        AppLogger.installRemote(null)
        AppLogger.e("Tag", "nothing happens", RuntimeException("x"))
        assertNull(sink.logs.firstOrNull())
    }
}
