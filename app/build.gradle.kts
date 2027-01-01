import java.io.File

plugins { id("com.android.application") }
val anahtar = System.getenv("MYG_KEYSTORE_FILE")?.let(::File)?.takeIf { it.exists() }
val surumNo = System.getenv("MYG_VERSION")?.toIntOrNull() ?: 1

android {
    namespace = "com.mygtech.orbit"
    compileSdk = 36
    buildToolsVersion = "37.0.0"
    defaultConfig { applicationId = "com.mygtech.orbit"; minSdk = 28; targetSdk = 36; versionCode = surumNo; versionName = "1.0.$surumNo" }
    signingConfigs {
        if (anahtar != null) create("yayin") {
            storeFile = anahtar
            storePassword = System.getenv("MYG_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("MYG_KEY_ALIAS")
            keyPassword = System.getenv("MYG_KEY_PASSWORD")
        }
    }
    // Anahtar yalnızca GitHub Actions'ta var; yerel derleme debug anahtarıyla imzalanır
    buildTypes { release { signingConfig = signingConfigs.getByName(if (anahtar != null) "yayin" else "debug"); isMinifyEnabled = false } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303") // testte Android'in boş org.json'u yerine
    implementation("androidx.webkit:webkit:1.18.0")
    val media3 = "1.11.2"
    implementation("androidx.media3:media3-exoplayer:$media3")
    implementation("androidx.media3:media3-exoplayer-hls:$media3")
    implementation("androidx.media3:media3-exoplayer-dash:$media3")
    implementation("androidx.media3:media3-ui:$media3")
}
