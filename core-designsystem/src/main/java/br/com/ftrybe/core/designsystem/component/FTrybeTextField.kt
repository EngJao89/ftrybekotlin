package br.com.ftrybe.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import br.com.ftrybe.core.designsystem.R
import br.com.ftrybe.core.designsystem.preview.FTrybePreviews
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme

/**
 * Campo de texto padrão (outlined) com label, texto de apoio e mensagem de erro.
 *
 * - [errorMessage] não nulo marca o campo como inválido e substitui o [supportingText].
 * - [isPassword] oculta o conteúdo e adiciona o botão de mostrar/ocultar senha.
 */
@Composable
fun FTrybeTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    supportingText: String? = null,
    errorMessage: String? = null,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    isPassword: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    val isError = errorMessage != null
    val helper = errorMessage ?: supportingText

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = singleLine,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        leadingIcon = leadingIcon?.let { { Icon(it, contentDescription = null) } },
        trailingIcon = if (isPassword) {
            { PasswordToggle(visible = passwordVisible, onToggle = { passwordVisible = !passwordVisible }) }
        } else {
            null
        },
        supportingText = helper?.let {
            {
                Text(
                    text = it,
                    modifier = if (isError) Modifier.testTag(FTrybeTestTags.TEXT_FIELD_ERROR) else Modifier,
                )
            }
        },
        isError = isError,
        visualTransformation = if (isPassword && !passwordVisible) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        keyboardOptions = if (isPassword) {
            keyboardOptions.copy(keyboardType = KeyboardType.Password)
        } else {
            keyboardOptions
        },
        keyboardActions = keyboardActions,
        shape = FTrybeTheme.shapes.small,
    )
}

@Composable
private fun PasswordToggle(visible: Boolean, onToggle: () -> Unit) {
    val description = stringResource(if (visible) R.string.ds_hide_password else R.string.ds_show_password)
    IconButton(onClick = onToggle, modifier = Modifier.testTag(FTrybeTestTags.PASSWORD_TOGGLE)) {
        Icon(imageVector = Icons.Default.Lock, contentDescription = description)
    }
}

@FTrybePreviews
@Composable
private fun FTrybeTextFieldPreview() {
    FTrybeTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(FTrybeTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(FTrybeTheme.spacing.xs),
            ) {
                FTrybeTextField(
                    value = "",
                    onValueChange = {},
                    label = "E-mail",
                    placeholder = "nome@exemplo.com",
                    leadingIcon = Icons.Default.Email,
                    supportingText = "Use o e-mail cadastrado",
                )
                FTrybeTextField(value = "123", onValueChange = {}, label = "Senha", isPassword = true)
                FTrybeTextField(
                    value = "email-invalido",
                    onValueChange = {},
                    label = "E-mail",
                    errorMessage = "E-mail inválido",
                )
                FTrybeTextField(value = "Somente leitura", onValueChange = {}, label = "Nome", enabled = false)
            }
        }
    }
}
