import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    id("com.google.gms.google-services")
}

// Loads local, gitignored secrets.properties (see secrets.properties.example).
val secretsProperties = Properties()
val secretsPropertiesFile = rootProject.file("secrets.properties")
if (secretsPropertiesFile.exists()) {
    secretsProperties.load(FileInputStream(secretsPropertiesFile))
}
fun secret(key: String): String = secretsProperties.getProperty(key, "")

android {
    namespace = "com.example.vpmonline"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.vpmonline"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Injected into AndroidManifest.xml in place of ${MAPS_API_KEY}
        manifestPlaceholders["MAPS_API_KEY"] = secret("MAPS_API_KEY")

        // Injected as BuildConfig.* constants for use in Java/Kotlin code
        buildConfigField("String", "CLOUDINARY_CLOUD_NAME", "\"${secret("CLOUDINARY_CLOUD_NAME")}\"")
        buildConfigField("String", "CLOUDINARY_API_KEY", "\"${secret("CLOUDINARY_API_KEY")}\"")
        buildConfigField("String", "CLOUDINARY_API_SECRET", "\"${secret("CLOUDINARY_API_SECRET")}\"")
        buildConfigField("String", "SEMAPHORE_API_KEY", "\"${secret("SEMAPHORE_API_KEY")}\"")
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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
}

dependencies {

    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.firebase.firestore)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

    implementation(platform("com.google.firebase:firebase-bom:33.16.0"))
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.google.firebase:firebase-database")
    implementation("com.google.firebase:firebase-auth")

    implementation ("com.squareup.okhttp3:okhttp:4.11.0")


    implementation("com.google.firebase:firebase-database:20.3.0")

    implementation("com.github.bumptech.glide:glide:4.16.0")
    annotationProcessor("com.github.bumptech.glide:compiler:4.16.0")

    implementation("com.airbnb.android:lottie:6.0.0")

    implementation ("com.cloudinary:cloudinary-android:2.0.0")
    implementation ("com.squareup.picasso:picasso:2.8")

    implementation ("io.getstream:photoview:1.0.3")

    implementation ("com.google.firebase:firebase-messaging:23.4.1")

    implementation("com.google.android.gms:play-services-maps:18.2.0")
    implementation("com.google.android.gms:play-services-location:21.2.0")

    implementation ("com.squareup.okhttp3:okhttp:4.10.0")
    implementation ("com.google.code.gson:gson:2.10.1")


    implementation("androidx.fragment:fragment-ktx:1.6.1")


}