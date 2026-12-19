package br.com.ftrybe.data.security

import br.com.ftrybe.domain.security.SecuritySignal
import org.junit.Assert.assertEquals
import org.junit.Test

class DetectorsTest {

    private val realDevice = BuildInfo(
        fingerprint = "google/husky/husky:15/AP4A/1:user/release-keys",
        model = "Pixel 8 Pro",
        manufacturer = "Google",
        brand = "google",
        device = "husky",
        product = "husky",
        hardware = "husky",
    )

    private val emulator = BuildInfo(
        fingerprint = "google/sdk_gphone64_x86_64/emu64xa:15/AP4A/1:userdebug/dev-keys",
        model = "sdk_gphone64_x86_64",
        manufacturer = "Google",
        brand = "google",
        device = "emu64xa",
        product = "sdk_gphone64_x86_64",
        hardware = "ranchu",
    )

    @Test
    fun `root detector finds su binary, management app and test keys`() {
        val detector = RootDetector(
            fileExists = { it == "/system/xbin/su" },
            isPackageInstalled = { it == "com.topjohnwu.magisk" },
            buildTags = "test-keys",
        )
        assertEquals(
            setOf(
                SecuritySignal.ROOT_SU_BINARY,
                SecuritySignal.ROOT_MANAGEMENT_APP,
                SecuritySignal.ROOT_TEST_KEYS,
            ),
            detector.detect(),
        )
    }

    @Test
    fun `root detector reports nothing on a clean device`() {
        val detector = RootDetector({ false }, { false }, buildTags = "release-keys")
        assertEquals(emptySet<SecuritySignal>(), detector.detect())
    }

    @Test
    fun `debug detector maps each flag to its signal`() {
        assertEquals(
            setOf(SecuritySignal.DEBUGGER_ATTACHED, SecuritySignal.APP_DEBUGGABLE),
            DebugDetector({ true }, { true }).detect(),
        )
        assertEquals(emptySet<SecuritySignal>(), DebugDetector({ false }, { false }).detect())
    }

    @Test
    fun `emulator detector distinguishes emulator from real device`() {
        assertEquals(setOf(SecuritySignal.EMULATOR), EmulatorDetector(emulator).detect())
        assertEquals(emptySet<SecuritySignal>(), EmulatorDetector(realDevice).detect())
    }

    @Test
    fun `signature detector is disabled when nothing is expected`() {
        assertEquals(emptySet<SecuritySignal>(), SignatureDetector(emptySet()) { setOf("AA") }.detect())
    }

    @Test
    fun `signature detector accepts matching certificate in any hex format`() {
        val detector = SignatureDetector(SignatureDetector.parseExpected("aa:bb:cc, DD:EE")) { setOf("AABBCC") }
        assertEquals(emptySet<SecuritySignal>(), detector.detect())
    }

    @Test
    fun `signature detector flags a different certificate`() {
        val detector = SignatureDetector(setOf("AABBCC")) { setOf("112233") }
        assertEquals(setOf(SecuritySignal.SIGNATURE_MISMATCH), detector.detect())
    }

    @Test
    fun `signature detector ignores unreadable certificates`() {
        assertEquals(emptySet<SecuritySignal>(), SignatureDetector(setOf("AABBCC")) { emptySet() }.detect())
    }
}
