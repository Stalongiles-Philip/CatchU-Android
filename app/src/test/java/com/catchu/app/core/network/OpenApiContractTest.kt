package com.catchu.app.core.network

import com.catchu.app.core.network.model.AuthSession
import com.catchu.app.core.network.model.AvatarUpload
import com.catchu.app.core.network.model.AvatarUploadRequest
import com.catchu.app.core.network.model.City
import com.catchu.app.core.network.model.Consent
import com.catchu.app.core.network.model.CreateMeetingRequest
import com.catchu.app.core.network.model.CursorPage
import com.catchu.app.core.network.model.Device
import com.catchu.app.core.network.model.FacebookFriendsSyncRequest
import com.catchu.app.core.network.model.FacebookSignInRequest
import com.catchu.app.core.network.model.FieldError
import com.catchu.app.core.network.model.Friend
import com.catchu.app.core.network.model.FriendScope
import com.catchu.app.core.network.model.GoogleContactsSyncRequest
import com.catchu.app.core.network.model.GoogleSignInRequest
import com.catchu.app.core.network.model.ItemList
import com.catchu.app.core.network.model.LinkIdentityRequest
import com.catchu.app.core.network.model.Meeting
import com.catchu.app.core.network.model.MeetingParticipant
import com.catchu.app.core.network.model.MeetingPeriod
import com.catchu.app.core.network.model.Notification
import com.catchu.app.core.network.model.NotificationType
import com.catchu.app.core.network.model.OtpChallenge
import com.catchu.app.core.network.model.OtpRequest
import com.catchu.app.core.network.model.PhoneContactsSyncRequest
import com.catchu.app.core.network.model.PhoneContactsSyncResult
import com.catchu.app.core.network.model.ProblemDetail
import com.catchu.app.core.network.model.ProposeTimeRequest
import com.catchu.app.core.network.model.RefreshTokenRequest
import com.catchu.app.core.network.model.RegisterDeviceRequest
import com.catchu.app.core.network.model.SourceSyncStatus
import com.catchu.app.core.network.model.TimeProposal
import com.catchu.app.core.network.model.TokenPair
import com.catchu.app.core.network.model.UpdateConsentRequest
import com.catchu.app.core.network.model.UpdateMeRequest
import com.catchu.app.core.network.model.UpdateMeetingRequest
import com.catchu.app.core.network.model.UpdateRsvpRequest
import com.catchu.app.core.network.model.User
import com.catchu.app.core.network.model.VerifyOtpRequest
import java.io.File
import java.lang.reflect.Method
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type
import java.lang.reflect.WildcardType
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.SerialKind
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.descriptors.elementDescriptors
import kotlinx.serialization.descriptors.elementNames
import kotlinx.serialization.serializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.yaml.snakeyaml.Yaml
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

private typealias YamlMap = Map<String, Any?>

/** Fails when the Kotlin API and docs/api/openapi.yaml disagree. The spec is right; fix the code. */
class OpenApiContractTest {
    private val spec: YamlMap = File("../docs/api/openapi.yaml").inputStream().use { Yaml().load(it) }
    private val schemas: YamlMap = spec.map("components").map("schemas")

    /** Spec schema name to the Kotlin class that represents it. */
    private val models: Map<String, SerialDescriptor> = mapOf(
        "ProblemDetail" to describe<ProblemDetail>(),
        "FieldError" to describe<FieldError>(),
        "OtpRequest" to describe<OtpRequest>(),
        "OtpChallenge" to describe<OtpChallenge>(),
        "VerifyOtpRequest" to describe<VerifyOtpRequest>(),
        "GoogleSignInRequest" to describe<GoogleSignInRequest>(),
        "FacebookSignInRequest" to describe<FacebookSignInRequest>(),
        "RefreshTokenRequest" to describe<RefreshTokenRequest>(),
        "TokenPair" to describe<TokenPair>(),
        "AuthSession" to describe<AuthSession>(),
        "User" to describe<User>(),
        "UpdateMeRequest" to describe<UpdateMeRequest>(),
        "AvatarUploadRequest" to describe<AvatarUploadRequest>(),
        "AvatarUpload" to describe<AvatarUpload>(),
        "LinkIdentityRequest" to describe<LinkIdentityRequest>(),
        "Consent" to describe<Consent>(),
        "ConsentList" to describe<ItemList<Consent>>(),
        "UpdateConsentRequest" to describe<UpdateConsentRequest>(),
        "RegisterDeviceRequest" to describe<RegisterDeviceRequest>(),
        "Device" to describe<Device>(),
        "City" to describe<City>(),
        "CityList" to describe<ItemList<City>>(),
        "PhoneContactsSyncRequest" to describe<PhoneContactsSyncRequest>(),
        "PhoneContactsSyncResult" to describe<PhoneContactsSyncResult>(),
        "GoogleContactsSyncRequest" to describe<GoogleContactsSyncRequest>(),
        "FacebookFriendsSyncRequest" to describe<FacebookFriendsSyncRequest>(),
        "SourceSyncStatus" to describe<SourceSyncStatus>(),
        "SourceSyncStatusList" to describe<ItemList<SourceSyncStatus>>(),
        "Friend" to describe<Friend>(),
        "FriendPage" to describe<CursorPage<Friend>>(),
        "MeetingParticipant" to describe<MeetingParticipant>(),
        "TimeProposal" to describe<TimeProposal>(),
        "Meeting" to describe<Meeting>(),
        "MeetingPage" to describe<CursorPage<Meeting>>(),
        "CreateMeetingRequest" to describe<CreateMeetingRequest>(),
        "UpdateMeetingRequest" to describe<UpdateMeetingRequest>(),
        "UpdateRsvpRequest" to describe<UpdateRsvpRequest>(),
        "ProposeTimeRequest" to describe<ProposeTimeRequest>(),
        "Notification" to describe<Notification>(),
        "NotificationPage" to describe<CursorPage<Notification>>()
    )

    @Test
    fun `every reference in the spec resolves`() {
        val broken = references(spec).filter { runCatching { resolve(it) }.isFailure }
        assertEquals(emptyList<String>(), broken)
    }

    @Test
    fun `operations match the Retrofit functions`() {
        assertEquals(specOperations().toSortedMap(), retrofitOperations().toSortedMap())
    }

    @Test
    fun `every object schema has a Kotlin model`() {
        val objects = schemas.filterValues { it.asMap()["type"] == "object" }.keys
        assertEquals(objects.toSortedSet(), models.keys.toSortedSet())
    }

    @Test
    fun `model fields match the schema properties`() {
        val problems = models.flatMap { (name, descriptor) -> compareObject(name, descriptor) }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun `query enums match the spec`() {
        assertEquals(schemas.map("FriendScope")["enum"], FriendScope.entries.map { it.toString() })
        assertEquals(schemas.map("MeetingPeriod")["enum"], MeetingPeriod.entries.map { it.toString() })
    }

    private fun compareObject(name: String, descriptor: SerialDescriptor): List<String> {
        val schema = schemas.map(name)
        val properties = schema.map("properties")
        val fields = descriptor.elementNames.toSet()
        if (fields != properties.keys) return listOf("$name: spec has ${properties.keys}, Kotlin has $fields")

        val required = schema["required"] as? List<*> ?: emptyList<Any>()
        return properties.flatMap { (field, property) ->
            val index = descriptor.getElementIndex(field)
            val type = descriptor.getElementDescriptor(index)
            listOfNotNull(
                "$name.$field: required in spec is ${field in required}, but not in Kotlin".takeIf {
                    // The type has a default so that unknown values can fall back to it.
                    "$name.$field" != "Notification.type" && (field in required) == descriptor.isElementOptional(index)
                },
                compareType("$name.$field", property.asMap(), type)
            )
        }
    }

    private fun compareType(path: String, property: YamlMap, type: SerialDescriptor): String? {
        val schema = dereference(property)
        val enumValues = schema["enum"] as? List<*>
        val expected = schema["type"]
        val actual = jsonType(type.kind)
        val typeName = type.serialName.substringAfterLast('.').removeSuffix("?")
        val ref = property["\$ref"]?.toString()?.substringAfterLast('/')
        return when {
            expected != actual -> "$path: spec type is $expected, Kotlin type is $actual"
            enumValues != null -> "$path: spec allows $enumValues, Kotlin has ${type.elementNames.toList()}".takeIf {
                enumValues.toSet() != type.elementNames.toSet() - NotificationType.UNKNOWN.name
            }
            actual == "object" -> "$path: spec type is $ref, Kotlin type is $typeName".takeIf { ref != typeName }
            actual == "array" -> compareType("$path[]", schema.map("items"), type.elementDescriptors.first())
            else -> null
        }
    }

    private fun jsonType(kind: SerialKind): String = when (kind) {
        PrimitiveKind.STRING, SerialKind.ENUM -> "string"
        PrimitiveKind.INT, PrimitiveKind.LONG -> "integer"
        PrimitiveKind.BOOLEAN -> "boolean"
        StructureKind.LIST -> "array"
        StructureKind.CLASS -> "object"
        else -> kind.toString()
    }

    /** "GET /v1/me" to a summary of its name, parameters, request body, success response and need for a session. */
    private fun specOperations(): Map<String, String> = spec.map("paths").flatMap { (path, item) ->
        val pathItem = item.asMap()
        val shared = pathItem["parameters"].asList()
        (pathItem - "parameters").map { (verb, value) ->
            val operation = value.asMap()
            val parameters = (shared + operation["parameters"].asList()).map { dereference(it.asMap()) }
                .map { "${it["in"]}:${it["name"]}" }
            val body = operation["requestBody"]?.let { schemaName(it.asMap()) }
            val success = operation.map("responses").entries.single { it.key.startsWith("2") }.value.asMap()
            "${verb.uppercase()} $path" to
                summary(
                    operation["operationId"].toString(),
                    parameters,
                    body,
                    schemaName(dereference(success)),
                    needsSession = operation["security"] != emptyList<Any>()
                )
        }
    }.toMap()

    private fun retrofitOperations(): Map<String, String> = CatchUApi::class.java.methods
        // Default arguments compile to extra synthetic methods.
        .filterNot { it.isSynthetic }
        .associate { method ->
            val annotations = method.parameterAnnotations.flatMap { it.toList() }
            val parameters = annotations.mapNotNull {
                when (it) {
                    is Path -> "path:${it.value}"
                    is Query -> "query:${it.value}"
                    else -> null
                }
            }
            val bodyIndex = method.parameterAnnotations.indexOfFirst { list -> list.any { it is Body } }
            val body = method.genericParameterTypes.getOrNull(bodyIndex)?.let(::modelName)
            httpLine(method) to summary(
                method.name,
                parameters,
                body,
                modelName(resultType(method)),
                needsSession = !method.isAnnotationPresent(Unauthenticated::class.java)
            )
        }

    private fun summary(
        name: String,
        parameters: List<String>,
        body: String?,
        response: String?,
        needsSession: Boolean
    ) = "$name(${parameters.sorted().joinToString()}) body=$body response=$response needsSession=$needsSession"

    private fun httpLine(method: Method): String = method.annotations.firstNotNullOf {
        when (it) {
            is GET -> "GET /${it.value}"
            is POST -> "POST /${it.value}"
            is PUT -> "PUT /${it.value}"
            is PATCH -> "PATCH /${it.value}"
            is DELETE -> "DELETE /${it.value}"
            else -> null
        }
    }

    /** T of `suspend fun f(): NetworkResult<T>`, whose last parameter is `Continuation<? super NetworkResult<T>>`. */
    private fun resultType(method: Method): Type {
        val continuation = method.genericParameterTypes.last() as ParameterizedType
        val result = (continuation.actualTypeArguments.single() as WildcardType).lowerBounds.single()
        return (result as ParameterizedType).actualTypeArguments.single().let {
            if (it is WildcardType) it.upperBounds.single() else it
        }
    }

    private fun modelName(type: Type): String? = if (type == Unit::class.java) {
        null
    } else {
        val descriptor = serializer(type).descriptor
        // Generic wrappers share a name, so compare the element type too.
        models.entries.single { (_, model) ->
            model.serialName == descriptor.serialName && itemName(model) == itemName(descriptor)
        }.key
    }

    private fun itemName(descriptor: SerialDescriptor): String? = descriptor.elementNames.indexOf("items")
        .takeIf { it >= 0 }
        ?.let { descriptor.getElementDescriptor(it).elementDescriptors.first().serialName }

    private fun schemaName(bodyOrResponse: YamlMap): String? = bodyOrResponse["content"]?.asMap()
        ?.map("application/json")?.map("schema")?.get("\$ref")?.toString()?.substringAfterLast('/')

    private fun dereference(node: YamlMap): YamlMap = node["\$ref"]?.let { resolve(it.toString()) } ?: node

    private fun resolve(ref: String): YamlMap =
        ref.removePrefix("#/").split('/').fold(spec) { node, key -> node.map(key) }

    private fun references(node: Any?): List<String> = when (node) {
        is Map<*, *> -> node.flatMap { (key, value) ->
            if (key == "\$ref") listOf(value.toString()) else references(value)
        }
        is List<*> -> node.flatMap(::references)
        else -> emptyList()
    }

    private inline fun <reified T> describe(): SerialDescriptor = serializer<T>().descriptor

    @Suppress("UNCHECKED_CAST")
    private fun Any?.asMap(): YamlMap = this as YamlMap

    private fun Any?.asList(): List<Any?> = this as? List<Any?> ?: emptyList()

    private fun YamlMap.map(key: String): YamlMap = getValue(key).asMap()
}
