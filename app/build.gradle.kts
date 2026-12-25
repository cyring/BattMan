plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    // BEGIN(Firebase:Crashlytics)
    id("com.google.gms.google-services") apply false
    id("com.google.firebase.crashlytics") apply false
    // END(Firebase:Crashlytics)
}

// BEGIN(Firebase:Crashlytics)
val enableFirebase: Boolean =
    (providers.gradleProperty("enableFirebase").orNull)?.toBooleanStrictOrNull() ?: false

if (enableFirebase) {
    pluginManager.apply("com.google.gms.google-services")
    pluginManager.apply("com.google.firebase.crashlytics")
}
// END(Firebase:Crashlytics)

android {
    namespace = "fr.cyring.battman"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "fr.cyring.battman"
        minSdk = 26
        targetSdk = 37
        versionCode = 50
        versionName = "0.50"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // BEGIN(Firebase:Crashlytics)
        buildConfigField("boolean", "ENABLE_FIREBASE", enableFirebase.toString())
        // END(Firebase:Crashlytics)
    }

    buildTypes {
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
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }

    @Suppress("UnstableApiUsage")
    androidResources {
        generateLocaleConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.compose.material.icons.extended)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    // ML Kit GenAI capabilities
    implementation(libs.genai.prompt)
    implementation(libs.genai.summarization)
    // com.google.mlkit.genai.imagedescription
    implementation(libs.mlkit.genai.image.description)
    // BEGIN(Firebase:Crashlytics)
    if (enableFirebase) {
        implementation(platform(libs.firebase.bom))
        implementation(libs.google.firebase.crashlytics)
        implementation(libs.google.firebase.analytics)
    }
    // END(Firebase:Crashlytics)
}