package br.com.ftrybe.data.storage

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import br.com.ftrybe.data.security.crypto.DataCipher
import java.io.InputStream
import java.io.OutputStream
import java.security.GeneralSecurityException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * Serializer do DataStore que grava o conteúdo **sempre criptografado** (JSON → AES-GCM → disco).
 * Arquivo ilegível (chave perdida, adulteração, formato antigo) vira [CorruptionException], tratada
 * pelo `ReplaceFileCorruptionHandler` do DataStore, que recomeça vazio em vez de derrubar o app.
 */
class EncryptedSecureStoreSerializer(
    private val cipher: DataCipher,
    private val json: Json = Json,
) : Serializer<SecureStoreDto> {

    override val defaultValue: SecureStoreDto = SecureStoreDto()

    override suspend fun readFrom(input: InputStream): SecureStoreDto {
        val payload = input.readBytes()
        if (payload.isEmpty()) return defaultValue
        return try {
            json.decodeFromString(SecureStoreDto.serializer(), cipher.decrypt(payload).decodeToString())
        } catch (e: GeneralSecurityException) {
            throw CorruptionException("Não foi possível descriptografar o armazenamento seguro", e)
        } catch (e: SerializationException) {
            throw CorruptionException("Conteúdo do armazenamento seguro inválido", e)
        } catch (e: IllegalArgumentException) {
            throw CorruptionException("Conteúdo do armazenamento seguro inválido", e)
        }
    }

    override suspend fun writeTo(t: SecureStoreDto, output: OutputStream) {
        output.write(cipher.encrypt(json.encodeToString(SecureStoreDto.serializer(), t).encodeToByteArray()))
    }
}
