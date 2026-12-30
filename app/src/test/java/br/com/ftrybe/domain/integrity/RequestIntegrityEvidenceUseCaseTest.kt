package br.com.ftrybe.domain.integrity

import br.com.ftrybe.domain.antifraud.SensitiveAction
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RequestIntegrityEvidenceUseCaseTest {

    private val validNonce = "nonce-de-teste-do-servidor-123"

    private class FakeNonces(
        override var isConfigured: Boolean = true,
        var next: suspend (SensitiveAction) -> String = { "" },
    ) : IntegrityNonceSource {
        val actions = mutableListOf<SensitiveAction>()
        override suspend fun newNonce(action: SensitiveAction): String {
            actions += action
            return next(action)
        }
    }

    private class FakeTokens(
        override var isConfigured: Boolean = true,
        var result: suspend (String) -> IntegrityEvidence = { IntegrityEvidence.Token("token-opaco") },
    ) : IntegrityTokenProvider {
        val nonces = mutableListOf<String>()
        override suspend fun requestToken(nonce: String): IntegrityEvidence {
            nonces += nonce
            return result(nonce)
        }
    }

    private val nonces = FakeNonces(next = { validNonce })
    private val tokens = FakeTokens()
    private val useCase = RequestIntegrityEvidenceUseCase(nonces, tokens)

    private fun unavailable(reason: IntegrityUnavailableReason) = IntegrityEvidence.Unavailable(reason)

    @Test
    fun `requests the token with the nonce issued by the server for the action`() = runTest {
        val evidence = useCase(SensitiveAction.PAYMENT)

        assertEquals(IntegrityEvidence.Token("token-opaco"), evidence)
        assertEquals(listOf(SensitiveAction.PAYMENT), nonces.actions)
        assertEquals(listOf(validNonce), tokens.nonces)
    }

    @Test
    fun `reports not configured without asking the server or the api`() = runTest {
        nonces.isConfigured = false

        assertEquals(unavailable(IntegrityUnavailableReason.NOT_CONFIGURED), useCase(SensitiveAction.LOGIN))
        assertTrue(nonces.actions.isEmpty())

        nonces.isConfigured = true
        tokens.isConfigured = false
        assertEquals(unavailable(IntegrityUnavailableReason.NOT_CONFIGURED), useCase(SensitiveAction.LOGIN))
        assertTrue(nonces.actions.isEmpty())
        assertTrue(tokens.nonces.isEmpty())
    }

    @Test
    fun `a failure fetching the nonce never falls back to a local nonce`() = runTest {
        nonces.next = { throw IllegalStateException("servidor fora") }

        assertEquals(unavailable(IntegrityUnavailableReason.NONCE_UNAVAILABLE), useCase(SensitiveAction.LOGIN))
        assertTrue(tokens.nonces.isEmpty())
    }

    @Test
    fun `nonces outside the play integrity format are rejected`() = runTest {
        listOf("curto", "tem espaço no meio do nonce", "inválido+/caracteres==", "a".repeat(501)).forEach { bad ->
            nonces.next = { bad }
            assertEquals(bad, unavailable(IntegrityUnavailableReason.NONCE_UNAVAILABLE), useCase(SensitiveAction.LOGIN))
        }
        assertTrue(tokens.nonces.isEmpty())
    }

    @Test
    fun `api reasons are forwarded and unexpected errors become api_error`() = runTest {
        tokens.result = { unavailable(IntegrityUnavailableReason.PLAY_SERVICES_UNAVAILABLE) }
        assertEquals(unavailable(IntegrityUnavailableReason.PLAY_SERVICES_UNAVAILABLE), useCase(SensitiveAction.LOGIN))

        tokens.result = { throw IllegalStateException("falha simulada") }
        assertEquals(unavailable(IntegrityUnavailableReason.API_ERROR), useCase(SensitiveAction.LOGIN))
    }

    @Test(expected = CancellationException::class)
    fun `cancellation is propagated`() = runTest {
        tokens.result = { throw CancellationException("cancelado") }
        useCase(SensitiveAction.LOGIN)
    }

    @Test
    fun `the token is never exposed by toString`() {
        assertEquals("Token(***)", IntegrityEvidence.Token("segredo").toString())
    }

    @Test
    fun `server decisions are parsed leniently and unknown values are ignored`() {
        assertEquals(IntegrityDecision.BLOCK, IntegrityDecision.fromWireName(" Block "))
        assertEquals(IntegrityDecision.ALLOW, IntegrityDecision.fromWireName("allow"))
        assertNull(IntegrityDecision.fromWireName("bloquear"))
        assertNull(IntegrityDecision.fromWireName(null))
    }

    @Test
    fun `only limit and block restrict sensitive actions, and every non allow decision notifies`() {
        assertEquals(
            listOf(IntegrityDecision.LIMIT, IntegrityDecision.BLOCK),
            IntegrityDecision.entries.filter { it.restrictsSensitiveActions },
        )
        assertEquals(
            listOf(IntegrityDecision.ALERT, IntegrityDecision.LIMIT, IntegrityDecision.BLOCK),
            IntegrityDecision.entries.filter { it.notifiesUser },
        )
    }
}
