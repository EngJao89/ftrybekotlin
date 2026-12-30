package br.com.ftrybe.presentation.profile

import br.com.ftrybe.presentation.base.LoadState
import br.com.ftrybe.testing.TestData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileReducerTest {

    @Test
    fun `screen started and retry move the content to loading`() {
        val success = ProfileUiState(LoadState.Success(TestData.profile))

        assertEquals(
            ProfileUiState(LoadState.Loading),
            reduceProfile(success, ProfileIntent.ScreenStarted).state,
        )
        assertEquals(
            ProfileUiState(LoadState.Loading),
            reduceProfile(success, ProfileIntent.Retry).state,
        )
    }

    @Test
    fun `loaded profile becomes success without effects`() {
        val reduction = reduceProfile(ProfileUiState(), ProfileIntent.ProfileLoaded(TestData.profile))

        assertEquals(ProfileUiState(LoadState.Success(TestData.profile)), reduction.state)
        assertTrue(reduction.effects.isEmpty())
    }

    @Test
    fun `load failure becomes error and emits a one-shot effect`() {
        val reduction = reduceProfile(ProfileUiState(), ProfileIntent.LoadFailed)

        assertEquals(ProfileUiState(LoadState.Error), reduction.state)
        assertEquals(listOf(ProfileEffect.ShowLoadError), reduction.effects)
    }
}
