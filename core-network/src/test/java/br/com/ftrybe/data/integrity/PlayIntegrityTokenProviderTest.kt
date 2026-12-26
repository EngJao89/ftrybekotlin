package br.com.ftrybe.data.integrity

import br.com.ftrybe.domain.integrity.IntegrityEvidence
import br.com.ftrybe.domain.integrity.IntegrityUnavailableReason
import com.google.android.gms.tasks.OnCompleteListener
import com.google.android.gms.tasks.Task
import com.google.android.play.core.integrity.IntegrityManager
import com.google.android.play.core.integrity.IntegrityServiceException
import com.google.android.play.core.integrity.IntegrityTokenRequest
import com.google.android.play.core.integrity.IntegrityTokenResponse
import com.google.android.play.core.integrity.model.IntegrityErrorCode
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import java.util.concurrent.Executor
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayIntegrityTokenProviderTest {

    private val manager = mockk<IntegrityManager>()
    private val sentRequest = slot<IntegrityTokenRequest>()
    private val serverNonce = "nonce-de-teste-do-servidor"

    /** Uma [Task] já concluída que entrega o resultado ao listener, como o Play Services faz. */
    private fun <T> completedTask(result: T? = null, error: Exception? = null): Task<T> {
        val task = mockk<Task<T>>()
        every { task.exception } returns error
        every { task.isCanceled } returns false
        every { task.result } answers { result ?: throw IllegalStateException("sem resultado") }
        every { task.addOnCompleteListener(any<Executor>(), any<OnCompleteListener<T>>()) } answers {
            val executor = firstArg<Executor>()
            val listener = secondArg<OnCompleteListener<T>>()
            executor.execute { listener.onComplete(task) }
            task
        }
        return task
    }

    private fun provider(cloudProjectNumber: Long = 123456789L) =
        PlayIntegrityTokenProvider(integrityManager = { manager }, cloudProjectNumber = cloudProjectNumber)

    @Test
    fun `returns the opaque token requested with the server nonce and the cloud project`() = runTest {
        val response = mockk<IntegrityTokenResponse> { every { token() } returns "token-opaco" }
        every { manager.requestIntegrityToken(capture(sentRequest)) } returns completedTask(response)

        val evidence = provider().requestToken(serverNonce)

        assertEquals(IntegrityEvidence.Token("token-opaco"), evidence)
        assertEquals(serverNonce, sentRequest.captured.nonce())
        assertEquals(123456789L, sentRequest.captured.cloudProjectNumber())
    }

    @Test
    fun `api errors become the reason sent to the server`() = runTest {
        val error = mockk<IntegrityServiceException>(relaxed = true) {
            every { errorCode } returns IntegrityErrorCode.PLAY_SERVICES_VERSION_OUTDATED
        }
        every { manager.requestIntegrityToken(any()) } returns completedTask(error = error)

        assertEquals(
            IntegrityEvidence.Unavailable(IntegrityUnavailableReason.PLAY_SERVICES_UNAVAILABLE),
            provider().requestToken(serverNonce),
        )
    }

    @Test
    fun `error codes are grouped by what the server can do about them`() {
        mapOf(
            IntegrityErrorCode.NETWORK_ERROR to IntegrityUnavailableReason.NETWORK_ERROR,
            IntegrityErrorCode.GOOGLE_SERVER_UNAVAILABLE to IntegrityUnavailableReason.NETWORK_ERROR,
            IntegrityErrorCode.TOO_MANY_REQUESTS to IntegrityUnavailableReason.TOO_MANY_REQUESTS,
            IntegrityErrorCode.PLAY_STORE_NOT_FOUND to IntegrityUnavailableReason.PLAY_SERVICES_UNAVAILABLE,
            IntegrityErrorCode.API_NOT_AVAILABLE to IntegrityUnavailableReason.PLAY_SERVICES_UNAVAILABLE,
            IntegrityErrorCode.APP_UID_MISMATCH to IntegrityUnavailableReason.API_ERROR,
            IntegrityErrorCode.CLOUD_PROJECT_NUMBER_IS_INVALID to IntegrityUnavailableReason.API_ERROR,
            IntegrityErrorCode.INTERNAL_ERROR to IntegrityUnavailableReason.API_ERROR,
        ).forEach { (code, reason) ->
            assertEquals("código $code", reason, PlayIntegrityTokenProvider.reasonFor(code))
        }
    }

    @Test
    fun `is only configured with a cloud project number`() {
        assertTrue(provider().isConfigured)
        assertFalse(provider(cloudProjectNumber = 0).isConfigured)
    }
}
