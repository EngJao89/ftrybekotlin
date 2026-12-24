package br.com.ftrybe.data.antifraud

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import br.com.ftrybe.domain.antifraud.CoarseLocation
import br.com.ftrybe.domain.antifraud.LocationSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * Localização **aproximada** a partir da última posição conhecida do sistema. Nunca solicita atualizações
 * (não liga o GPS nem gasta bateria) e só devolve algo se o usuário concedeu `ACCESS_COARSE_LOCATION`.
 * A posição é arredondada por [CoarseLocation.approximate] antes de sair desta classe.
 */
class AndroidLocationSource(
    context: Context,
    private val dispatcher: CoroutineDispatcher,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) : LocationSource {

    private val appContext = context.applicationContext

    @SuppressLint("MissingPermission") // a permissão é verificada logo abaixo
    override suspend fun coarseLocation(): CoarseLocation? = withContext(dispatcher) {
        val granted = ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) return@withContext null
        val manager = appContext.getSystemService(LocationManager::class.java) ?: return@withContext null
        manager.getProviders(true)
            .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
            .filter { nowMillis() - it.time <= MAX_AGE_MILLIS }
            .maxByOrNull(Location::getTime)
            ?.let { CoarseLocation.approximate(it.latitude, it.longitude) }
    }

    private companion object {
        /** Posições mais antigas que isso não dizem onde a pessoa está agora. */
        const val MAX_AGE_MILLIS = 24 * 60 * 60 * 1_000L
    }
}
