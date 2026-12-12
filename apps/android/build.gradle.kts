plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val releaseStoreFile = providers.gradleProperty("BITOS_RELEASE_STORE_FILE").orNull
val releaseStorePassword = providers.gradleProperty("BITOS_RELEASE_STORE_PASSWORD").orNull
val releaseKeyAlias = providers.gradleProperty("BITOS_RELEASE_KEY_ALIAS").orNull
val releaseKeyPassword = providers.gradleProperty("BITOS_RELEASE_KEY_PASSWORD").orNull
val appVersionName = providers.gradleProperty("BITOS_APP_VERSION_NAME").orNull
    ?: error("BITOS_APP_VERSION_NAME must be configured in gradle.properties.")
val appVersionCode = providers.gradleProperty("BITOS_APP_VERSION_CODE").orNull
    ?.toIntOrNull()
    ?.takeIf { it > 0 }
    ?: error("BITOS_APP_VERSION_CODE must be a positive integer.")
val releaseSigningValues = listOf(
    releaseStoreFile,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword,
)

require(releaseSigningValues.none { it != null } || releaseSigningValues.all { it != null }) {
    "Configure all BITOS_RELEASE_* signing properties or none of them."
}

// Store builds pass -PBITOS_REQUIRE_SIGNING=true so an unsigned AAB can never
// be uploaded to Play by accident. Direct/GitHub APK builds may stay unsigned.
val requireReleaseSigning = providers.gradleProperty("BITOS_REQUIRE_SIGNING").orNull == "true"
require(!requireReleaseSigning || releaseSigningValues.all { it != null }) {
    "A release keystore is required for store builds. Configure BITOS_RELEASE_* " +
        "or use the direct-distribution packaging command."
}

android {
    namespace = "space.bitos.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "space.bitos.app"
        minSdk = 29
        // Google Play requires targetSdk 36 for new apps and updates from
        // August 2026. Keep this at the current Play requirement.
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true

        // Store builds hide the developer donation flow: external payment
        // calls to action conflict with Play/App Store billing policies.
        buildConfigField(
            "boolean",
            "STORE_BUILD",
            (providers.gradleProperty("BITOS_STORE_BUILD").orNull ?: "false"),
        )

        // Identity kill-switches (plan §feature flags): off by default;
        // internal builds flip these to exercise NIP-46/NIP-55 end to end.
        // Blocking setup/requests only — never account or draft deletion.
        buildConfigField("boolean", "IDENTITY_NIP46_ENABLED", "false")
        buildConfigField("boolean", "IDENTITY_NIP55_ENABLED", "false")

        // Studio Create-hub source pickers (MEM-003/MEM-005, plan
        // create-hub-sound-remix-plan.md §rollout): off by default, on in
        // internal (debug) builds. A kill switch hides the corresponding
        // hub entry only — it never removes drafts, Bitz-card sound/remix
        // actions, local sound-library assets or relay access.
        buildConfigField("boolean", "STUDIO_SOUND_SOURCE_PICKER_ENABLED", "false")
        buildConfigField("boolean", "STUDIO_REMIX_SOURCE_PICKER_ENABLED", "false")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            // Internal builds exercise the Create-hub source pickers.
            buildConfigField("boolean", "STUDIO_SOUND_SOURCE_PICKER_ENABLED", "true")
            buildConfigField("boolean", "STUDIO_REMIX_SOURCE_PICKER_ENABLED", "true")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        create("benchmark") {
            initWith(buildTypes.getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
            isDebuggable = false
        }
    }

    if (releaseSigningValues.all { it != null }) {
        val releaseSigningConfig = signingConfigs.create("release") {
            storeFile = file(checkNotNull(releaseStoreFile))
            storePassword = checkNotNull(releaseStorePassword)
            keyAlias = checkNotNull(releaseKeyAlias)
            keyPassword = checkNotNull(releaseKeyPassword)
        }
        buildTypes.getByName("release").signingConfig = releaseSigningConfig
    }

    packaging.resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
}

composeCompiler {
    stabilityConfigurationFiles.add(layout.projectDirectory.file("compose_stability.conf"))
    if (providers.gradleProperty("composeCompilerReports").orNull == "true") {
        val reportsDir = layout.buildDirectory.dir("compose_compiler")
        reportsDestination.set(reportsDir)
        metricsDestination.set(reportsDir)
    }
}

dependencies {
    implementation(project(":shared:business-core"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.ui)
    implementation(libs.androidx.media3.transformer)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.video)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.work.runtime)
    implementation(libs.okhttp)
    implementation(libs.coil.compose)
    implementation(libs.coil.gif)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.zxing.core)
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation(libs.kotlinx.coroutines.android)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.kotlinx.coroutines.core)
    testImplementation(libs.kotlinx.serialization.json)
}
