package br.com.ftrybe.data.antifraud

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import br.com.ftrybe.domain.antifraud.NetworkSignalSource

/** Detecta VPN pela rede ativa (`TRANSPORT_VPN`). Requer `ACCESS_NETWORK_STATE` (permissão normal). */
class AndroidNetworkSignalSource(context: Context) : NetworkSignalSource {

    private val appContext = context.applicationContext

    override fun isVpnActive(): Boolean? {
        val manager = appContext.getSystemService(ConnectivityManager::class.java) ?: return null
        val network = manager.activeNetwork ?: return null
        val capabilities = manager.getNetworkCapabilities(network) ?: return null
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
    }
}
