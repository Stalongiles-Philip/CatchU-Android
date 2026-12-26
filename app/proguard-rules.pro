# Project-specific R8 rules. Most libraries (Retrofit, kotlinx.serialization, ...) ship their own.

# Retrofit reads T in NetworkResult<T> from the generic signature of suspend functions. R8 full mode drops
# that signature from classes that are not kept, so T would be lost in release builds.
-keep,allowobfuscation,allowshrinking class com.catchu.app.core.network.NetworkResult

# API models are created only by the JSON parser, through those signatures. R8 cannot see that, treats them
# as unused and removes them, which crashes the first API call.
-keep,allowobfuscation @kotlinx.serialization.Serializable class com.catchu.app.core.network.model.**

# Credential Manager finds its Google Play services provider by reflection (documented by androidx.credentials).
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** {
  *;
}
