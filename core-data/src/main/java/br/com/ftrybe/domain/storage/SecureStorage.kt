package br.com.ftrybe.domain.storage

/**
 * Armazenamento local chave-valor para dados sensíveis (tokens, sessão, dados pessoais em cache).
 *
 * A implementação garante que nada é gravado em texto puro no dispositivo (FTR-42). Dados sensíveis
 * devem ser persistidos **somente** por aqui; nunca em SharedPreferences, arquivos ou bancos sem criptografia.
 */
interface SecureStorage {
    suspend fun get(key: String): String?
    suspend fun put(key: String, value: String)
    suspend fun remove(key: String)
    suspend fun clear()
}
