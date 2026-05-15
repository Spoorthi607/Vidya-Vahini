import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use(::load)
    }
}

fun secret(name: String, fallback: String): String {
    return localProperties.getProperty(name)
        ?: System.getenv(name)
        ?: fallback
}

android {
    namespace = "com.mindmatrix.vidyavahini"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.mindmatrix.vidyavahini"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        manifestPlaceholders["MAPS_API_KEY"] = secret("MAPS_API_KEY", "YOUR_GOOGLE_MAPS_ANDROID_API_KEY")

        buildConfigField("String", "FIREBASE_API_KEY", "\"${secret("FIREBASE_API_KEY", "YOUR_FIREBASE_WEB_API_KEY")}\"")
        buildConfigField("String", "FIREBASE_APP_ID", "\"${secret("FIREBASE_APP_ID", "1:1234567890:android:replace_me")}\"")
        buildConfigField("String", "FIREBASE_PROJECT_ID", "\"${secret("FIREBASE_PROJECT_ID", "vidya-vahini-demo")}\"")
        buildConfigField("String", "FIREBASE_DATABASE_URL", "\"${secret("FIREBASE_DATABASE_URL", "https://vidya-vahini-demo-default-rtdb.asia-southeast1.firebasedatabase.app")}\"")
        buildConfigField("String", "FIREBASE_STORAGE_BUCKET", "\"${secret("FIREBASE_STORAGE_BUCKET", "vidya-vahini-demo.appspot.com")}\"")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_1_8)
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.00"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")

    implementation(platform("com.google.firebase:firebase-bom:33.5.1"))
    implementation("com.google.firebase:firebase-auth-ktx")
    implementation("com.google.firebase:firebase-database-ktx")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")

    implementation("com.google.android.gms:play-services-maps:19.0.0")
    implementation("com.google.maps.android:maps-compose:4.4.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
