package com.catchu.app.core.session

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import androidx.datastore.tink.AeadSerializer
import com.google.crypto.tink.Aead
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

private const val SESSION_FILE = "session"

@Module
@InstallIn(SingletonComponent::class)
interface SessionModule {
    @Binds
    @Singleton
    fun bindSessionRepository(impl: DefaultSessionRepository): SessionRepository

    companion object {
        @Provides
        @Singleton
        fun provideSessionStore(@ApplicationContext context: Context): DataStore<Session?> =
            createSessionStore(KeystoreAead(keyAlias = "catchu_session")) { context.dataStoreFile(SESSION_FILE) }
    }
}

/** A file that cannot be decrypted or parsed counts as signed out: signing in again repairs it. */
internal fun createSessionStore(aead: Aead, produceFile: () -> File): DataStore<Session?> = DataStoreFactory.create(
    serializer = AeadSerializer(aead, SessionSerializer, associatedData = SESSION_FILE.encodeToByteArray()),
    corruptionHandler = ReplaceFileCorruptionHandler { null },
    produceFile = produceFile
)
