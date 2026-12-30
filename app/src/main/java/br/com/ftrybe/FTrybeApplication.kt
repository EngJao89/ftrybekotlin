package br.com.ftrybe

import android.app.Application
import android.content.pm.ApplicationInfo
import br.com.ftrybe.core.logging.AppLogger
import br.com.ftrybe.core.logging.SentryCrashReporter
import br.com.ftrybe.core.performance.AppStartupMonitor
import br.com.ftrybe.core.performance.FirebasePerformanceMonitoring
import br.com.ftrybe.core.performance.FirebasePerformanceTracer
import br.com.ftrybe.core.performance.PerformanceMonitoring
import br.com.ftrybe.di.appModules
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class FTrybeApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val isDebuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        AppLogger.init(isDebuggable = isDebuggable)
        // Crash reporting + logs estruturados (FTR-47); inativo sem DSN. Antes do Koin para capturar
        // falhas de inicialização.
        SentryCrashReporter.init(
            context = this,
            dsn = BuildConfig.SENTRY_DSN,
            applicationId = BuildConfig.APPLICATION_ID,
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            isDebuggable = isDebuggable,
        )
        // Performance (FTR-48): inativo sem App ID/API key/Project ID. O trace `startup` cobre
        // Application + Koin até o primeiro frame da MainActivity.
        val performanceEnabled = FirebasePerformanceMonitoring.init(
            context = this,
            applicationId = BuildConfig.FIREBASE_APP_ID,
            apiKey = BuildConfig.FIREBASE_API_KEY,
            projectId = BuildConfig.FIREBASE_PROJECT_ID,
        )
        if (performanceEnabled) {
            PerformanceMonitoring.install(FirebasePerformanceTracer())
        }
        AppStartupMonitor.start()
        startKoin {
            androidContext(this@FTrybeApplication)
            modules(appModules)
        }
    }
}
