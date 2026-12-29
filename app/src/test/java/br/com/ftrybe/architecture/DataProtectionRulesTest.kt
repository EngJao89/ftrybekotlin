package br.com.ftrybe.architecture

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guardrails da proteção de dados locais e em trânsito (FTR-42):
 * dados sensíveis só em armazenamento criptografado, rede somente TLS, sem backup e sem dados em logs.
 */
class DataProtectionRulesTest {

    private val mainDir = File("src/main")
    private val manifest get() = File(mainDir, "AndroidManifest.xml").readText()
    private fun xml(name: String) = File(mainDir, "res/xml/$name.xml").readText()
        .replace(Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL), "")

    private fun kotlinSources() = ProjectSources.kotlinSources()

    private fun codeLines(file: File) = file.readLines()
        .map { it.trim() }
        .filterNot { it.startsWith("//") || it.startsWith("*") || it.startsWith("/*") }

    private fun assertNoMatch(description: String, regex: Regex, allowedFiles: Set<String> = emptySet()) {
        val violations = kotlinSources()
            .filter { it.name !in allowedFiles }
            .flatMap { file ->
                codeLines(file).filter { regex.containsMatchIn(it) }.map { "${ProjectSources.describe(file)}: $it" }
            }
        assertTrue("$description: $violations", violations.isEmpty())
    }

    // --- Rede (TLS) ----------------------------------------------------------------------------

    @Test
    fun `network security config blocks cleartext and user certificates`() {
        assertTrue(
            "Manifesto deve referenciar a network_security_config",
            manifest.contains("""android:networkSecurityConfig="@xml/network_security_config""""),
        )
        val config = xml("network_security_config")
        assertTrue(
            "base-config deve bloquear texto claro",
            config.contains("""<base-config cleartextTrafficPermitted="false">"""),
        )
        assertTrue("Não permita texto claro por domínio", !config.contains("""cleartextTrafficPermitted="true""""))
        assertTrue("Não confie em CAs de usuário", !config.contains("""src="user""""))
        assertTrue("Não use debug-overrides", !config.contains("debug-overrides"))
        assertTrue("Confie apenas nas CAs do sistema", config.contains("""<certificates src="system" />"""))
    }

    @Test
    fun `http clients are only created by SecureHttpClientFactory`() {
        assertNoMatch(
            "Use SecureHttpClientFactory (ou o OkHttpClient do Koin) para criar clientes HTTP",
            Regex("""\bOkHttpClient(\.Builder)?\(|HttpURLConnection|\bURL\([^)]*\)\.openConnection"""),
            allowedFiles = setOf("SecureHttpClientFactory.kt"),
        )
    }

    @Test
    fun `no plain http urls or trust-all certificate validation`() {
        assertNoMatch("URLs http:// em texto claro são proibidas", Regex(""""http://"""))
        assertNoMatch(
            "Não desative a validação de certificado/hostname",
            Regex(
                """X509TrustManager|HostnameVerifier|hostnameVerifier\(|sslSocketFactory\(|SSLContext\.getInstance""",
            ),
        )
    }

    // --- Dados locais ----------------------------------------------------------------------------

    @Test
    fun `sensitive data is not persisted outside the encrypted storage`() {
        assertNoMatch(
            "Persista dados sensíveis via SecureStorage (criptografado), não em SharedPreferences/arquivos",
            Regex(
                """getSharedPreferences\(|PreferenceManager|preferencesDataStore\(|SQLiteOpenHelper|openFileOutput\(|FileOutputStream\(|\.writeText\(|\.writeBytes\(""",
            ),
            allowedFiles = setOf("EncryptedSecureStoreSerializer.kt"),
        )
    }

    @Test
    fun `secure store keeps AES-GCM with Keystore key`() {
        val cipher = ProjectSources.file("data/security/crypto/AesGcmDataCipher.kt").readText()
        assertTrue(cipher.contains("AES/GCM/NoPadding"))
        val keys = ProjectSources.file("data/security/crypto/KeystoreKeyProvider.kt").readText()
        assertTrue(keys.contains("AndroidKeyStore") && keys.contains("setRandomizedEncryptionRequired(true)"))
        val serializer = ProjectSources.file("data/storage/EncryptedSecureStoreSerializer.kt").readText()
        assertTrue(
            "O serializer deve criptografar ao gravar e descriptografar ao ler",
            serializer.contains("cipher.encrypt(") && serializer.contains("cipher.decrypt("),
        )
        val modules = ProjectSources.file("core/data/di/CoreDataModule.kt").readText()
        assertTrue(
            "O DI deve usar a chave do Keystore e o serializer criptografado",
            modules.contains("KeystoreKeyProvider()") && modules.contains("EncryptedSecureStoreSerializer("),
        )
    }

    // --- Backup ---------------------------------------------------------------------------------------

    @Test
    fun `backup and device transfer exclude all app data`() {
        val requiredDomains = listOf("root", "file", "database", "sharedpref")
        val rules = listOf(xml("backup_rules"), xml("data_extraction_rules"))
        rules.forEach { content ->
            requiredDomains.forEach { domain ->
                assertTrue(
                    "Domínio $domain deve ser excluído do backup",
                    content.contains("""<exclude domain="$domain" path="." />"""),
                )
            }
            assertTrue("Backup não deve incluir dados", !content.contains("<include"))
        }
        val extraction = xml("data_extraction_rules")
        assertTrue(extraction.contains("<cloud-backup>") && extraction.contains("<device-transfer>"))
    }

    // --- Logs ------------------------------------------------------------------------------------------

    @Test
    fun `logs do not interpolate sensitive values`() {
        val sensitive = Regex(
            """AppLogger\.[diwe]\(.*(token|password|senha|secret|email|cpf|authorization|bearer)""",
            RegexOption.IGNORE_CASE,
        )
        assertNoMatch("Não registre dados sensíveis em logs", sensitive)
    }
}
