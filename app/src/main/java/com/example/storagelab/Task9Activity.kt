package com.example.storagelab

import android.os.Bundle
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.storagelab.databinding.ActivityTask9Binding
import java.io.File
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class Task9Activity : AppCompatActivity() {
    private lateinit var b: ActivityTask9Binding

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "storagelab_aes_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH_BITS = 128
        private const val ENCRYPTED_FILENAME = "secret_vault.enc"
    }

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    // Retrieve or generate hardware-backed AES-256 key inside AndroidKeyStore
    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existingEntry = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existingEntry != null) {
            return existingEntry.secretKey
        }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            KEYSTORE_PROVIDER
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()

        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    // Encrypt plaintext -> "Base64(IV):Base64(Ciphertext+AuthTag)"
    private fun encryptString(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv // 12-byte random IV generated automatically by Keystore
        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val cipherB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
        return "$ivB64:$cipherB64"
    }

    // Decrypt "Base64(IV):Base64(Ciphertext+AuthTag)" -> plaintext
    private fun decryptString(payload: String): String {
        val parts = payload.split(":")
        if (parts.size != 2) throw GeneralSecurityException("Invalid encrypted payload format")

        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        val spec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), spec)

        val plainBytes = cipher.doFinal(cipherBytes)
        return String(plainBytes, Charsets.UTF_8)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask9Binding.inflate(layoutInflater)
        setContentView(b.root)

        val vaultFile = File(filesDir, ENCRYPTED_FILENAME)

        b.btnEncryptSave.setOnClickListener {
            val secret = b.etSecretInput.text.toString()
            if (secret.isEmpty()) {
                Toast.makeText(this, "Enter a secret first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val encryptedPayload = encryptString(secret)
            vaultFile.writeText(encryptedPayload)
            b.etSecretInput.text.clear()

            show("\n[Encrypted & Saved to ${vaultFile.name}]")
            show("Stored Payload (IV:Ciphertext):\n$encryptedPayload")
        }

        b.btnDecryptLoad.setOnClickListener {
            if (!vaultFile.exists()) {
                show("\nError: secret_vault.enc not found.")
                return@setOnClickListener
            }
            try {
                val payload = vaultFile.readText()
                val decrypted = decryptString(payload)
                show("\n[Decrypted Successfully]")
                show("Recovered Secret: $decrypted")
            } catch (e: GeneralSecurityException) {
                show("\n[Decryption Failed - Integrity/Key Error]: ${e.javaClass.simpleName}")
            }
        }

        b.btnInspectRaw.setOnClickListener {
            if (!vaultFile.exists()) {
                show("\nNo encrypted file on disk yet.")
                return@setOnClickListener
            }
            show("\n[Raw Disk Contents of ${vaultFile.name}]")
            show(vaultFile.readText())
        }

        // Modify/Investigate: Flip 1 character in ciphertext to prove AES-GCM tamper detection
        b.btnTamperTest.setOnClickListener {
            if (!vaultFile.exists()) {
                show("\nSave a secret first before tampering.")
                return@setOnClickListener
            }
            val original = vaultFile.readText()
            val lastChar = original.last()
            val flipped = if (lastChar == 'A') 'B' else 'A'
            val tampered = original.dropLast(1) + flipped
            vaultFile.writeText(tampered)

            show("\n[Simulated File Tampering] Modified 1 byte on disk.")
            try {
                decryptString(tampered)
            } catch (e: GeneralSecurityException) {
                show("[AEADBadTagException Caught!] GCM rejected tampered ciphertext.")
            }
        }
    }
}