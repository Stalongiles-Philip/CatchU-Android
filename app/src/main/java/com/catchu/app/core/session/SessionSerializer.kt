package com.catchu.app.core.session

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.json.Json

/** Session as JSON. Null means signed out. Encryption is added around this in [SessionModule]. */
object SessionSerializer : Serializer<Session?> {
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = Session.serializer().nullable

    override val defaultValue: Session? = null

    override suspend fun readFrom(input: InputStream): Session? = try {
        json.decodeFromString(serializer, input.readBytes().decodeToString())
    } catch (e: SerializationException) {
        throw CorruptionException("Unreadable session", e)
    }

    override suspend fun writeTo(t: Session?, output: OutputStream) =
        output.write(json.encodeToString(serializer, t).encodeToByteArray())
}
