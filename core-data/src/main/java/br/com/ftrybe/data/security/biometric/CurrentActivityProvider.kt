package br.com.ftrybe.data.security.biometric

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import java.lang.ref.WeakReference

/**
 * Guarda a `FragmentActivity` que está visível (entre `onResume` e `onPause`) para o `BiometricPrompt`, que
 * precisa de uma Activity mas é chamado por camadas que não a conhecem. Usa `WeakReference`: não impede a
 * Activity de ser coletada. Deve ser criado em `Application.onCreate`, antes de qualquer Activity.
 */
class CurrentActivityProvider(application: Application) {

    @Volatile
    private var resumed: WeakReference<FragmentActivity>? = null

    init {
        application.registerActivityLifecycleCallbacks(
            object : Application.ActivityLifecycleCallbacks {
                override fun onActivityResumed(activity: Activity) {
                    if (activity is FragmentActivity) resumed = WeakReference(activity)
                }

                override fun onActivityPaused(activity: Activity) {
                    if (resumed?.get() === activity) resumed = null
                }

                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
                override fun onActivityStarted(activity: Activity) = Unit
                override fun onActivityStopped(activity: Activity) = Unit
                override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
                override fun onActivityDestroyed(activity: Activity) = Unit
            },
        )
    }

    /** A Activity visível agora, ou `null` se o app está em segundo plano. */
    fun current(): FragmentActivity? = resumed?.get()
}
