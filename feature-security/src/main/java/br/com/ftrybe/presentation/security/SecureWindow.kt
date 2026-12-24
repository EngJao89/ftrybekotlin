package br.com.ftrybe.presentation.security

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext

/**
 * Aplica `FLAG_SECURE` à janela da Activity enquanto [secure] for `true`, bloqueando capturas de
 * tela, gravação e a miniatura em "Recentes".
 *
 * Telas sensíveis não chamam isto diretamente: declare `requiresSecureScreen = true` na
 * `AppRoute` correspondente e o `MainRoute` cuida do resto.
 */
@Composable
fun SecureWindow(secure: Boolean) {
    val activity = LocalContext.current.findActivity()
    DisposableEffect(activity, secure) {
        val window = activity?.window
        if (secure && window != null) {
            window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
            onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
        } else {
            onDispose {}
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
