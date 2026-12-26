package com.catchu.app.core.session

import com.google.crypto.tink.Aead
import com.google.crypto.tink.integration.android.AndroidKeystore
import java.io.IOException
import java.security.GeneralSecurityException

/**
 * Encrypts with an AES-256-GCM key that the Android Keystore creates and never hands out, not even to
 * this app. A copy of the encrypted file is useless on any other device.
 *
 * The key is created on first use, which is slow, so use this off the main thread.
 */
class KeystoreAead(private val keyAlias: String) : Aead {
    private val aead: Aead by lazy {
        if (!AndroidKeystore.hasKey(keyAlias)) AndroidKeystore.generateNewAes256GcmKey(keyAlias)
        AndroidKeystore.getAead(keyAlias)
    }

    /** Reports a Keystore failure as an [IOException], so callers handle it like any failed write. */
    override fun encrypt(plaintext: ByteArray, associatedData: ByteArray?): ByteArray = try {
        aead.encrypt(plaintext, associatedData)
    } catch (e: GeneralSecurityException) {
        throw IOException("The Keystore could not encrypt", e)
    }

    override fun decrypt(ciphertext: ByteArray, associatedData: ByteArray?): ByteArray =
        aead.decrypt(ciphertext, associatedData)
}
