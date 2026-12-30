package br.com.ftrybe.core.performance

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.perf.FirebasePerformance

/**
 * Inicializa o Firebase Performance (FTR-48) só quando App ID, API key e Project ID estão presentes.
 * A inicialização automática (`FirebaseInitProvider`) está removida no manifesto.
 *
 * Privacidade: sem usuário, sem Analytics e sem atributos com PII. URLs de rede passam por
 * [NetworkUrlSanitizer] antes de virar métrica.
 */
object FirebasePerformanceMonitoring {
    /**
     * @return `true` se o SDK foi inicializado e a coleta ficou ativa.
     */
    fun init(context: Context, applicationId: String, apiKey: String, projectId: String): Boolean {
        if (applicationId.isBlank() || apiKey.isBlank() || projectId.isBlank()) return false
        if (FirebaseApp.getApps(context).isEmpty()) {
            val options = FirebaseOptions.Builder()
                .setApplicationId(applicationId)
                .setApiKey(apiKey)
                .setProjectId(projectId)
                .build()
            FirebaseApp.initializeApp(context, options)
        }
        FirebasePerformance.getInstance().isPerformanceCollectionEnabled = true
        return true
    }
}
