package br.com.ftrybe

import android.app.Application
import br.com.ftrybe.di.appModules
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class FTrybeApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@FTrybeApplication)
            modules(appModules)
        }
    }
}
