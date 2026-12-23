plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

/** Reads a GitHub Actions value (environment) or a local -P / gradle.properties value. */
fun config(name: String): String? =
    (System.getenv(name) ?: findProperty(name) as String?)?.trim()?.takeIf { it.isNotEmpty() }

// Google's public sample IDs. They always serve test ads and never earn money.
val testAds = mapOf(
    "ADMOB_APP_ID" to "ca-app-pub-3940256099942544~3347511713",
    "ADMOB_BANNER_ID" to "ca-app-pub-3940256099942544/9214589741",
    "ADMOB_INTERSTITIAL_ID" to "ca-app-pub-3940256099942544/1033173712",
    "ADMOB_REWARDED_ID" to "ca-app-pub-3940256099942544/5224354917",
)
val keystorePath = config("ANDROID_KEYSTORE_FILE")

android {
    namespace = "com.wordhunt.englishmaster"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.wordhunt.englishmaster"
        minSdk = 24
        targetSdk = 36
        versionCode = config("VERSION_CODE")?.toInt() ?: 1
        versionName = config("VERSION_NAME") ?: "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // CHILD, TEEN or UNSPECIFIED. The audience includes school-age learners, so the default is the strictest.
        val age = config("ADMOB_AGE_TREATMENT") ?: "CHILD"
        require(age in setOf("CHILD", "TEEN", "UNSPECIFIED")) { "ADMOB_AGE_TREATMENT must be CHILD, TEEN or UNSPECIFIED" }
        buildConfigField("String", "ADMOB_AGE_TREATMENT", "\"$age\"")
        buildConfigField("String", "PRIVACY_POLICY_URL", "\"${config("PRIVACY_POLICY_URL").orEmpty()}\"")
    }

    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = config("KEYSTORE_PASSWORD")
                keyAlias = config("KEY_ALIAS")
                keyPassword = config("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            // Debug builds ignore any configured IDs, so nobody can click live ads while developing.
            adIds { testAds.getValue(it) }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
            // The release workflow runs checkReleaseConfig first, which refuses to continue on a missing or test ID.
            adIds { config(it) ?: testAds.getValue(it) }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    sourceSets {
        // The same end-to-end tests run on the JVM (Robolectric) and on a real emulator.
        getByName("test").kotlin.srcDir("src/sharedTest/kotlin")
        getByName("androidTest").kotlin.srcDir("src/sharedTest/kotlin")
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.maxHeapSize = "3g"
                it.systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2")
                it.systemProperty("robolectric.graphicsMode", "NATIVE")
                it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
                it.systemProperty("screenshots.dir", layout.buildDirectory.dir("screenshots").get().asFile.path)
            }
        }
    }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1,LICENSE*,NOTICE*}" }
    lint {
        abortOnError = true
        // Library versions are pinned on purpose and updated deliberately, not whenever lint notices a new one.
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "OldTargetApi")
    }
}

fun com.android.build.api.dsl.ApplicationBuildType.adIds(id: (String) -> String) {
    manifestPlaceholders["admobAppId"] = id("ADMOB_APP_ID")
    testAds.keys.forEach { buildConfigField("String", it, "\"${id(it)}\"") }
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
ksp { arg("room.schemaLocation", "$projectDir/schemas") }

tasks.register("checkReleaseConfig") {
    group = "verification"
    description = "Fails unless real AdMob IDs and the signing key are configured."
    val ids = testAds.keys.associateWith { config(it) }
    val missingSigning = listOf("ANDROID_KEYSTORE_FILE", "KEYSTORE_PASSWORD", "KEY_ALIAS", "KEY_PASSWORD").filter { config(it) == null }
    doLast {
        val problems = ids.mapNotNull { (name, value) ->
            val shape = if (name == "ADMOB_APP_ID") Regex("ca-app-pub-\\d{16}~\\d{10}") else Regex("ca-app-pub-\\d{16}/\\d{10}")
            when {
                value == null -> "$name is not set"
                "3940256099942544" in value -> "$name is still a Google test ID"
                !shape.matches(value) -> "$name does not look like an AdMob ID"
                else -> null
            }
        } + missingSigning.map { "$it is not set" }
        if (problems.isNotEmpty()) throw GradleException("Release is not configured:\n" + problems.joinToString("\n"))
    }
}

dependencies {
    implementation(project(":engine"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.icons)
    implementation(libs.androidx.core)
    implementation(libs.androidx.splash)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.compose)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.navigation)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.coroutines.android)
    implementation(libs.ads)
    implementation(libs.ump)
    implementation(libs.billing)

    debugImplementation(libs.compose.ui.test.manifest)
    for (scope in listOf("testImplementation", "androidTestImplementation")) {
        add(scope, platform(libs.compose.bom))
        add(scope, libs.compose.ui.test.junit4)
        add(scope, libs.androidx.test.junit)
        add(scope, libs.junit)
        add(scope, libs.coroutines.test)
    }
    testImplementation(libs.robolectric)
    androidTestImplementation(libs.androidx.test.runner)
}
