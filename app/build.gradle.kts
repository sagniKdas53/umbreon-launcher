import com.android.build.api.artifact.SingleArtifact
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmDefaultMode
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

/**
 * Release signing is opt-in and never committed. Provide either a `keystore.properties`
 * file in the repository root (git-ignored) or the matching environment variables:
 *
 *   storeFile=/absolute/path/umbreon.jks   ->  UMBREON_STORE_FILE
 *   storePassword=...                      ->  UMBREON_STORE_PASSWORD
 *   keyAlias=...                           ->  UMBREON_KEY_ALIAS
 *   keyPassword=...                        ->  UMBREON_KEY_PASSWORD
 *
 * When nothing is configured the release build is simply left unsigned.
 */
val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun secret(key: String, env: String): String? =
    keystoreProperties.getProperty(key)?.takeIf { it.isNotBlank() }
        ?: System.getenv(env)?.takeIf { it.isNotBlank() }

val releaseStoreFile = secret("storeFile", "UMBREON_STORE_FILE")

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
        // Same as the old -Xjvm-default=all: real interface default methods, no DefaultImpls.
        jvmDefault = JvmDefaultMode.NO_COMPATIBILITY
    }
}

android {
    namespace = "io.github.sagnikdas53.umbreon"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.sagnikdas53.umbreon"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "1.2.0"

        // No instrumentation runner, no test orchestrator: nothing ships that is not used.
        vectorDrawables.useSupportLibrary = false
    }

    signingConfigs {
        if (releaseStoreFile != null) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storePassword = secret("storePassword", "UMBREON_STORE_PASSWORD")
                keyAlias = secret("keyAlias", "UMBREON_KEY_ALIAS")
                keyPassword = secret("keyPassword", "UMBREON_KEY_PASSWORD")
                enableV1Signing = false
                enableV2Signing = true
                enableV3Signing = true
                enableV4Signing = false
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // Keep the APK free of anything that is not code or resources we authored.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/*.version",
                "/META-INF/*.kotlin_module",
                "DebugProbesKt.bin",
                "kotlin-tooling-metadata.json",
            )
        }
    }

    lint {
        warningsAsErrors = false
        abortOnError = true
        disable += setOf("MissingApplicationIcon")
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    // The real org.json for unit tests; Android's copy is only a stub off-device.
    testImplementation(libs.org.json)
    testImplementation(libs.kotlinx.coroutines.test)
}

/**
 * Hard guarantee that no dependency ever sneaks a network / advertising permission into the
 * merged manifest. A launcher has no business talking to the internet, and this build fails
 * loudly if that ever changes.
 */
/** The only permissions Umbreon may hold, each tied to a feature that is off until turned on. */
val allowedPermissions = setOf(
    "android.permission.BIND_APPWIDGET", // hosting widgets
    "android.permission.READ_CONTACTS", // optional contact search
    "android.permission.CALL_PHONE", // optional one-tap call from a contact in search, asked on first use
    "android.permission.USE_BIOMETRIC", // optional lock on hidden apps (system prompt only)
    "android.permission.ACCESS_HIDDEN_PROFILES", // Android 15 Private Space, shown only while unlocked
    "android.permission.REQUEST_DELETE_PACKAGES", // "Uninstall" opens the system's own confirmation
    "android.permission.SET_WALLPAPER", // "Choose wallpaper" sets a picture the person picked
)

abstract class VerifyNoNetworkPermissionTask : DefaultTask() {

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val mergedManifest: RegularFileProperty

    @get:Input
    abstract val allowed: SetProperty<String>

    @get:OutputFile
    abstract val report: RegularFileProperty

    @TaskAction
    fun verify() {
        val manifest = mergedManifest.get().asFile.readText()
        val forbidden = listOf(
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE",
            "android.permission.ACCESS_WIFI_STATE",
            "com.google.android.gms.permission.AD_ID",
        ).filter { it in manifest }

        if (forbidden.isNotEmpty()) {
            throw GradleException(
                "Umbreon must stay offline, but the merged manifest requests: " +
                    forbidden.joinToString() +
                    ". Remove the dependency that pulled it in, or strip it with tools:node=\"remove\"."
            )
        }
        // Every permission must be one a feature in this repository is known to need. Adding a
        // feature that needs another means adding it here, in the same change, on purpose.
        val requested = Regex("""<uses-permission(?:-sdk-\d+)?\s[^>]*android:name="([^"]+)"""")
            .findAll(manifest).map { it.groupValues[1] }.toSet()
        val unexpected = requested.filterNot { name ->
            name in allowed.get() || name.endsWith(".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION")
        }
        if (unexpected.isNotEmpty()) {
            throw GradleException(
                "The merged manifest requests permissions outside the allowlist: " +
                    unexpected.joinToString() +
                    ". Add them to allowedPermissions in app/build.gradle.kts only if a feature needs them."
            )
        }
        report.get().asFile.writeText(
            "No network or advertising permissions in merged manifest.\n" +
                "Permissions: ${requested.sorted().joinToString()}\n"
        )
    }
}

val verifyNoNetworkPermission = tasks.register("verifyNoNetworkPermission") {
    group = "verification"
    description = "Fails if any variant's merged manifest requests network or advertising permissions."
}

androidComponents {
    onVariants { variant ->
        val name = variant.name.replaceFirstChar { it.uppercase() }
        val task = tasks.register<VerifyNoNetworkPermissionTask>("verify${name}NoNetworkPermission") {
            group = "verification"
            mergedManifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
            allowed.set(allowedPermissions)
            report.set(layout.buildDirectory.file("reports/umbreon/${variant.name}-offline-check.txt"))
        }
        verifyNoNetworkPermission.configure { dependsOn(task) }
    }
}
