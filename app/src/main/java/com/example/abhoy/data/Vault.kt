package com.example.abhoy.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.io.IOException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val KEY_ALIAS = "abhoy_vault"
private const val IV_SIZE = 12
private const val TAG_BITS = 128

/**
 * Small encrypted files, AES-GCM with a random IV stored in front of the data.
 * The file name is authenticated too, so one file cannot stand in for another.
 */
class Vault(private val folder: File, private val key: () -> SecretKey) {

    fun exists(name: String) = File(folder, name).exists()

    @Synchronized
    fun write(name: String, data: ByteArray) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        cipher.updateAAD(name.toByteArray())
        val encrypted = cipher.iv + cipher.doFinal(data)

        // Write beside the old file first, so a crash cannot leave half a file.
        folder.mkdirs()
        val temporary = File(folder, "$name.tmp")
        temporary.outputStream().use {
            it.write(encrypted)
            it.fd.sync()
        }
        if (!temporary.renameTo(File(folder, name))) throw IOException("Could not replace $name")
    }

    /** Returns null if the file does not exist. Throws if it cannot be decrypted. */
    @Synchronized
    fun read(name: String): ByteArray? {
        if (!exists(name)) return null
        val stored = File(folder, name).readBytes()
        if (stored.size <= IV_SIZE) throw IOException("$name is damaged")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, stored, 0, IV_SIZE))
        cipher.updateAAD(name.toByteArray())
        return cipher.doFinal(stored, IV_SIZE, stored.size - IV_SIZE)
    }

    @Synchronized
    fun delete(name: String) {
        val file = File(folder, name)
        if (file.exists() && !file.delete()) throw IOException("Could not delete $name")
    }
}

/** The key is created on first use and never leaves the Android Keystore. */
fun keystoreKey(): SecretKey {
    val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

    val spec = KeyGenParameterSpec.Builder(
        KEY_ALIAS,
        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
    )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .build()
    return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        .apply { init(spec) }
        .generateKey()
}
