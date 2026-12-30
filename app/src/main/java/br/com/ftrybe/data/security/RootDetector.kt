package br.com.ftrybe.data.security

import br.com.ftrybe.domain.security.SecuritySignal

/** Heurísticas de root. Qualquer uma pode ser burlada; por isso só geram sinais ponderados. */
class RootDetector(
    private val fileExists: (String) -> Boolean,
    private val isPackageInstalled: (String) -> Boolean,
    private val buildTags: String?,
) : SignalDetector {

    override fun detect(): Set<SecuritySignal> = buildSet {
        if (SU_PATHS.any(fileExists)) add(SecuritySignal.ROOT_SU_BINARY)
        if (ROOT_PACKAGES.any(isPackageInstalled)) add(SecuritySignal.ROOT_MANAGEMENT_APP)
        if (buildTags?.contains("test-keys") == true) add(SecuritySignal.ROOT_TEST_KEYS)
    }

    companion object {
        val SU_PATHS = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/system/su",
            "/system/sd/xbin/su",
            "/system/bin/failsafe/su",
            "/vendor/bin/su",
            "/data/local/su",
            "/data/local/bin/su",
            "/data/local/xbin/su",
            "/su/bin/su",
        )

        /** Também declarados em `<queries>` no AndroidManifest (necessário no Android 11+). */
        val ROOT_PACKAGES = listOf(
            "com.topjohnwu.magisk",
            "eu.chainfire.supersu",
            "com.koushikdutta.superuser",
            "com.noshufou.android.su",
            "com.thirdparty.superuser",
        )
    }
}
