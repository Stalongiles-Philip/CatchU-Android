package com.catchu.app.core.session

import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.aead.PredefinedAeadParameters
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Real files and real encryption. Only the Android Keystore, which the JVM does not have, is replaced. */
class SessionStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val session = Session("user-1", "access-secret", "refresh-secret", onboardingCompleted = true)
    private val file by lazy { File(folder.root, "session") }

    @Test
    fun `starts signed out`() = runTest {
        assertNull(createSessionStore(newKey()) { file }.data.first())
    }

    @Test
    fun `a saved session can be read after a restart`() = runTest {
        val key = newKey()
        createSessionStore(key) { file }.updateData { session }

        assertEquals(session, createSessionStore(key) { copyOfFile() }.data.first())
    }

    @Test
    fun `a deleted session stays deleted after a restart`() = runTest {
        val key = newKey()
        createSessionStore(key) { file }.apply {
            updateData { session }
            updateData { null }
        }

        assertNull(createSessionStore(key) { copyOfFile() }.data.first())
    }

    @Test
    fun `the file does not contain the session in plain text`() = runTest {
        createSessionStore(newKey()) { file }.updateData { session }

        val content = file.readBytes().toString(Charsets.ISO_8859_1)
        listOf("access-secret", "refresh-secret", "user-1").forEach { assertFalse(it, it in content) }
    }

    @Test
    fun `a file from another device counts as signed out and can be replaced`() = runTest {
        createSessionStore(newKey()) { file }.updateData { session }

        val store = createSessionStore(newKey()) { copyOfFile() }
        assertNull(store.data.first())
        store.updateData { session }
        assertEquals(session, store.data.first())
    }

    @Test
    fun `tokens are not printed`() {
        assertFalse("secret" in session.toString())
    }

    /** DataStore allows one instance per file and process, so a "restart" opens a copy. */
    private fun copyOfFile(): File = file.copyTo(File(folder.root, "restarted"))

    private fun newKey(): Aead {
        AeadConfig.register()
        val config = RegistryConfiguration.get()
        val key = KeysetHandle.generateNew(PredefinedAeadParameters.AES256_GCM, config)
        return key.getPrimitive(config, Aead::class.java)
    }
}
