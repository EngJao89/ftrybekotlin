package br.com.ftrybe

import android.app.Application
import android.content.pm.ApplicationInfo
import br.com.ftrybe.core.logging.AppLogger
import br.com.ftrybe.di.appModules
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class FTrybeApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLogger.init(isDebuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0)
        startKoin {
            androidContext(this@FTrybeApplication)
            modules(appModules)
        }
    }
}
