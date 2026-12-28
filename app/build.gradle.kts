import com.google.gms.googleservices.GoogleServicesPlugin
import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import java.util.Base64
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.google.services)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

// Sign-in keys come from local.properties, which is not in git. A blank key switches that sign-in option off.
// docs/setup/social-sign-in.md explains where each one comes from.
val localProperties = Properties().apply {
    providers.fileContents(rootProject.layout.projectDirectory.file("local.properties")).asText.orNull
        ?.let { load(it.reader()) }
}

fun signInKey(name: String): String = (localProperties.getProperty("catchu.$name") ?: "").trim()

val googleWebClientId = signInKey("googleWebClientId")
val facebookAppId = signInKey("facebookAppId")
val facebookClientToken = signInKey("facebookClientToken")

// Phone sign-in in `prod` uses Firebase, which needs the google-services.json of the Firebase project. Without the
// file the build still works, without the mobile number button. In app/ the file would also apply to the `mock`
// flavor, whose package name Firebase does not know, so it belongs in app/src/prod.
val hasFirebaseConfig = file("src/prod/google-services.json").exists()
require(!file("google-services.json").exists()) {
    "Move app/google-services.json to app/src/prod/google-services.json (docs/setup/social-sign-in.md)"
}

// The server the `prod` flavor talks to: the hosted backend on Render, unless local.properties sets
// catchu.baseUrl, for example to a backend on this machine. Retrofit needs the trailing slash.
val prodBaseUrl = signInKey("baseUrl").ifEmpty { "https://catchu-backend.onrender.com/" }.also {
    require(it.endsWith("/")) { "catchu.baseUrl must end with a slash: $it" }
}

android {
    namespace = "com.catchu.app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.catchu.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")
        buildConfigField(
            "boolean",
            "FACEBOOK_CONFIGURED",
            (facebookAppId.isNotEmpty() && facebookClientToken.isNotEmpty()).toString()
        )
        // The Facebook SDK reads these from the manifest. A number placed there directly would become an Int.
        resValue("string", "facebook_app_id", facebookAppId)
        resValue("string", "facebook_client_token", facebookClientToken)
        manifestPlaceholders["facebookLoginScheme"] =
            if (facebookAppId.isEmpty()) "fb-not-configured" else "fb$facebookAppId"
    }

    // Which backend the app talks to. `mock` = in-memory fake (Days 1-38), `prod` = real server (Day 39+).
    flavorDimensions += "backend"
    productFlavors {
        create("mock") {
            dimension = "backend"
            applicationIdSuffix = ".mock"
            versionNameSuffix = "-mock"
            // "Continue with Mobile Number", as in the storyboard. No SMS goes out: the code is always 123456.
            buildConfigField("boolean", "PHONE_SIGN_IN", "true")
        }
        create("prod") {
            dimension = "backend"
            buildConfigField("String", "BASE_URL", "\"$prodBaseUrl\"")
            // Firebase texts and checks the codes (plan decision 1), so the button needs it set up.
            buildConfigField("boolean", "PHONE_SIGN_IN", hasFirebaseConfig.toString())
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }

    lint {
        warningsAsErrors = false
        abortOnError = true
        checkDependencies = true
    }
}

// Without app/src/prod/google-services.json the plugin does nothing, so the `mock` flavor and a fresh checkout build.
googleServices {
    missingGoogleServicesStrategy = GoogleServicesPlugin.MissingGoogleServicesStrategy.IGNORE
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    // The defaults only cover main and test. Flavor code is added here; flavor tests (src/testMock) are left to
    // ktlint, because detekt's built-in exceptions for tests only apply to src/test.
    source.setFrom("src/main/java", "src/mock/java", "src/prod/java", "src/test/java")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)

    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    implementation(libs.facebook.login)
    // Only `prod` talks to Firebase: the `mock` flavor stands in for it.
    "prodImplementation"(platform(libs.firebase.bom))
    "prodImplementation"(libs.firebase.auth)
    "prodImplementation"(libs.kotlinx.coroutines.play.services)

    implementation(libs.androidx.datastore)
    implementation(libs.androidx.datastore.tink)
    implementation(libs.tink.android)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.snakeyaml)
}

// OpenApiContractTest reads the spec, so editing the spec must re-run the tests.
tasks.withType<Test>().configureEach {
    inputs.file(rootProject.file("docs/api/openapi.yaml")).withPathSensitivity(PathSensitivity.RELATIVE)
}

// ./gradlew :app:signingKeys prints what Google Cloud and Meta ask for, for every build variant.
val signingKeys = tasks.register<SigningKeysTask>("signingKeys") {
    group = "help"
    description = "Prints package names and signing certificate fingerprints for Google, Firebase and Facebook sign-in."
    googleConfigured.set(googleWebClientId.isNotEmpty())
    facebookConfigured.set(facebookAppId.isNotEmpty() && facebookClientToken.isNotEmpty())
    firebaseConfigured.set(hasFirebaseConfig)
}

androidComponents.onVariants { variant ->
    val signing = android.buildTypes.getByName(variant.buildType.orEmpty()).signingConfig
    val keystore = signing?.storeFile?.let { file ->
        listOf(file.path, signing.keyAlias, signing.storePassword).joinToString("|")
    }
    signingKeys.configure {
        variants.add(listOf(variant.name, variant.applicationId.get(), keystore.orEmpty()).joinToString("|"))
    }
}

/** Reads each variant's signing certificate. Prints instead of failing, so it also helps on a fresh machine. */
abstract class SigningKeysTask : DefaultTask() {
    /** name|applicationId|keystorePath|alias|storePassword, with an empty keystore when the variant is unsigned. */
    @get:Input
    abstract val variants: ListProperty<String>

    @get:Input
    abstract val googleConfigured: Property<Boolean>

    @get:Input
    abstract val facebookConfigured: Property<Boolean>

    @get:Input
    abstract val firebaseConfigured: Property<Boolean>

    @TaskAction
    fun print() {
        val lines = mutableListOf(
            "",
            "Register these in Google Cloud (Android OAuth clients), Firebase and Meta for Developers."
        )
        lines += ""
        variants.get().sorted().forEach { entry ->
            val (name, applicationId, path, alias, password) = (entry.split("|") + List(5) { "" }).take(5)
            lines += "$name  ($applicationId)"
            lines += when {
                path.isEmpty() -> listOf("  not signed yet: release signing is added on Day 20")
                !File(path).exists() -> listOf("  $path does not exist yet: build a debug APK once, then try again")
                else -> fingerprints(File(path), alias, password)
            }
            lines += ""
        }
        lines += "Google web client ID in local.properties: " + if (googleConfigured.get()) "set" else "MISSING"
        lines += "Facebook app ID and client token in local.properties: " +
            if (facebookConfigured.get()) "set" else "MISSING"
        lines += "Firebase google-services.json in app/src/prod (phone sign-in): " +
            if (firebaseConfigured.get()) "set" else "MISSING"
        lines += "Facebook class name: com.catchu.app.MainActivity"
        lines += "Release builds from Google Play are re-signed: also add the SHA-1 from Play Console > App integrity."
        logger.lifecycle(lines.joinToString("\n"))
    }

    private fun fingerprints(file: File, alias: String, password: String): List<String> {
        val certificate = KeyStore.getInstance(file, password.toCharArray()).getCertificate(alias)
            ?: return listOf("  no key named $alias in $file")
        fun digest(algorithm: String) = MessageDigest.getInstance(algorithm).digest(certificate.encoded)
        fun hex(bytes: ByteArray) = bytes.joinToString(":") { "%02X".format(it) }
        return listOf(
            "  keystore           $file ($alias)",
            "  SHA-1              ${hex(digest("SHA-1"))}",
            "  SHA-256            ${hex(digest("SHA-256"))}",
            "  Facebook key hash  ${Base64.getEncoder().encodeToString(digest("SHA-1"))}"
        )
    }
}
