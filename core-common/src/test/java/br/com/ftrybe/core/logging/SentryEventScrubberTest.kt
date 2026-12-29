package br.com.ftrybe.core.logging

import io.sentry.Breadcrumb
import io.sentry.SentryEvent
import io.sentry.SentryLogEvent
import io.sentry.SentryLogEventAttributeValue
import io.sentry.SentryLogLevel
import io.sentry.protocol.Message
import io.sentry.protocol.Request
import io.sentry.protocol.SentryException
import io.sentry.protocol.SentryId
import io.sentry.protocol.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SentryEventScrubberTest {

    @Test
    fun `scrubs message, exceptions, tags, extras and breadcrumbs of an event`() {
        val event = SentryEvent().apply {
            message = Message().apply { this.message = "falha para a@b.com" }
            exceptions = listOf(SentryException().apply { value = "token=abc inválido" })
            setTag("owner", "a@b.com")
            setExtra("cpf", "123.456.789-09")
            setExtra("user_email", "a@b.com")
            setExtra("token", "abc")
            setExtra("count", 3)
            addBreadcrumb(
                Breadcrumb().apply {
                    message = "abrindo perfil de a@b.com"
                    setData("authorization", "Bearer xyz")
                },
            )
            user = User().apply { email = "a@b.com" }
            request = Request().apply { url = "https://x.test/?token=abc" }
        }

        val scrubbed = SentryEventScrubber.scrub(event)

        assertEquals("falha para [email]", scrubbed.message?.message)
        assertEquals("token=${LogSanitizer.REDACTED} inválido", scrubbed.exceptions?.single()?.value)
        assertEquals("[email]", scrubbed.tags?.get("owner"))
        assertEquals(LogSanitizer.REDACTED, scrubbed.extras?.get("cpf"))
        assertEquals(LogSanitizer.REDACTED, scrubbed.extras?.get("user_email"))
        assertEquals(LogSanitizer.REDACTED, scrubbed.extras?.get("token"))
        assertEquals(3, scrubbed.extras?.get("count"))
        assertEquals("abrindo perfil de [email]", scrubbed.breadcrumbs?.single()?.message)
        assertEquals(LogSanitizer.REDACTED, scrubbed.breadcrumbs?.single()?.data?.get("authorization"))
        assertNull(scrubbed.user)
        assertNull(scrubbed.request)
    }

    @Test
    fun `scrubs structured log body and string attributes`() {
        val log = SentryLogEvent(SentryId(), 1.0, "erro para a@b.com", SentryLogLevel.ERROR).apply {
            setAttribute("password", SentryLogEventAttributeValue("string", "123"))
            setAttribute("screen", SentryLogEventAttributeValue("string", "home"))
        }

        val scrubbed = SentryEventScrubber.scrub(log)

        assertEquals("erro para [email]", scrubbed.body)
        assertEquals(LogSanitizer.REDACTED, scrubbed.attributes?.get("password")?.value)
        assertEquals("home", scrubbed.attributes?.get("screen")?.value)
    }
}
