package br.com.ftrybe.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FTrybeComponentsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun button_invokesOnClick_andRespectsEnabled() {
        var clicks = 0
        composeTestRule.setContent {
            FTrybeTheme(dynamicColor = false) {
                Column {
                    FTrybeButton(text = "Salvar", onClick = { clicks++ })
                    FTrybeButton(text = "Bloqueado", onClick = { clicks++ }, enabled = false)
                }
            }
        }

        composeTestRule.onNodeWithText("Salvar").assertHasClickAction().performClick()
        composeTestRule.onNodeWithText("Bloqueado").assertIsNotEnabled().performClick()

        assertEquals(1, clicks)
    }

    @Test
    fun textField_updatesValue_andShowsErrorMessage() {
        composeTestRule.setContent {
            FTrybeTheme(dynamicColor = false) {
                var value by remember { mutableStateOf("") }
                FTrybeTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = "E-mail",
                    errorMessage = if (value.contains("@")) null else "E-mail inválido",
                )
            }
        }

        // O texto de apoio é mesclado ao nó do campo; a tag fica na árvore não mesclada.
        composeTestRule.onNodeWithTag(FTrybeTestTags.TEXT_FIELD_ERROR, useUnmergedTree = true)
            .assertTextEquals("E-mail inválido")

        composeTestRule.onNode(hasSetTextAction()).performTextInput("a@b.com")

        composeTestRule.onNodeWithTag(FTrybeTestTags.TEXT_FIELD_ERROR, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun errorState_retryInvokesCallback() {
        var retries = 0
        composeTestRule.setContent {
            FTrybeTheme(dynamicColor = false) { FTrybeErrorState(onRetry = { retries++ }) }
        }

        composeTestRule.onNodeWithTag(FTrybeTestTags.ERROR).assertIsDisplayed()
        composeTestRule.onNodeWithTag(FTrybeTestTags.RETRY_BUTTON).performClick()

        assertEquals(1, retries)
    }

    @Test
    fun loadingAndEmptyStates_areDisplayed() {
        composeTestRule.setContent {
            FTrybeTheme(dynamicColor = false) {
                Column {
                    FTrybeLoading(Modifier.weight(1f))
                    FTrybeEmptyState(message = "Nada por aqui", modifier = Modifier.weight(1f))
                }
            }
        }

        composeTestRule.onNodeWithTag(FTrybeTestTags.LOADING).assertIsDisplayed()
        composeTestRule.onNodeWithTag(FTrybeTestTags.EMPTY).assertIsDisplayed()
    }

    @Test
    fun topBar_showsBackOnlyWhenNavigable() {
        var backs = 0
        composeTestRule.setContent {
            FTrybeTheme(dynamicColor = false) { FTrybeTopBar(title = "Detalhes", onNavigateBack = { backs++ }) }
        }

        composeTestRule.onNodeWithText("Detalhes").assertIsDisplayed()
        composeTestRule.onNodeWithTag(FTrybeTestTags.TOP_BAR_BACK).performClick()

        assertEquals(1, backs)
    }

    @Test
    fun alertDialog_confirmAndDismissButtons() {
        var confirmed = 0
        var dismissed = 0
        composeTestRule.setContent {
            FTrybeTheme(dynamicColor = false) {
                FTrybeAlertDialog(
                    title = "Título",
                    message = "Mensagem",
                    confirmLabel = "OK",
                    dismissLabel = "Cancelar",
                    onConfirm = { confirmed++ },
                    onDismiss = { dismissed++ },
                )
            }
        }

        composeTestRule.onNodeWithTag(FTrybeTestTags.DIALOG_CONFIRM).performClick()
        composeTestRule.onNodeWithTag(FTrybeTestTags.DIALOG_DISMISS).performClick()

        assertEquals(1, confirmed)
        assertEquals(1, dismissed)
    }
}
