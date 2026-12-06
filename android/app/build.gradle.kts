plugins {
    id("com.android.application")
    id("kotlin-android")
    // The Flutter Gradle Plugin must be applied after the Android and Kotlin Gradle plugins.
    id("dev.flutter.flutter-gradle-plugin")
}

val oneDriveClient = providers.environmentVariable("NUVIA_ONEDRIVE_CLIENT_ID").orNull.orEmpty()
require(oneDriveClient.isEmpty() || oneDriveClient.matches(Regex("[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}"))) {
    "NUVIA_ONEDRIVE_CLIENT_ID must be the public application client UUID"
}

val developmentSigningRequired = providers.environmentVariable("NUVIA_DEVELOPMENT_SIGNING").orNull == "1"
fun developmentSigningValue(name: String): String =
    providers.environmentVariable(name).orNull?.takeIf { it.isNotBlank() }
        ?: error("Missing development signing input: $name")

android {
    namespace = "com.aylinlabs.nuvia"
    buildFeatures { buildConfig = true }
    compileSdk = 36
    ndkVersion = flutter.ndkVersion

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = JavaVersion.VERSION_11.toString()
    }

    defaultConfig {
        // TODO: Specify your own unique Application ID (https://developer.android.com/studio/build/application-id.html).
        applicationId = "com.aylinlabs.nuvia"
        // You can update the following values to match your application needs.
        // For more information, see: https://flutter.dev/to/review-gradle-config.
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        minSdk = 29
        targetSdk = 36
        versionCode = flutter.versionCode
        versionName = flutter.versionName
        buildConfigField("boolean", "GOOGLE_DRIVE_CONFIGURED",
            (providers.environmentVariable("NUVIA_GOOGLE_DRIVE_CONFIGURED").orNull == "1").toString())
        buildConfigField("String", "ONEDRIVE_CLIENT_ID", "\"$oneDriveClient\"")
    }

    // The in-app language selector works offline, including Play-delivered installs.
    bundle.language.enableSplit = false

    buildTypes.getByName("release") {
        isMinifyEnabled = true
        isShrinkResources = true
        proguardFile("ocr-jni.pro")
    }

    if (developmentSigningRequired) {
        val development = signingConfigs.create("development") {
            storeFile = file(developmentSigningValue("NUVIA_DEV_KEYSTORE_PATH"))
            storePassword = developmentSigningValue("NUVIA_DEV_STORE_PASSWORD")
            keyAlias = developmentSigningValue("NUVIA_DEV_KEY_ALIAS")
            keyPassword = developmentSigningValue("NUVIA_DEV_KEY_PASSWORD")
        }
        buildTypes.getByName("debug").signingConfig = development
    }
}

flutter {
    source = "../.."
}

val ocrInputs = providers.environmentVariable("NUVIA_TESSERACT_INPUTS").orNull
    ?.let(::file) ?: rootProject.file("../.dart_tool/nuvia-ocr")
val ocrAar = ocrInputs.resolve("tesseract4android-4.9.0.aar")
val ocrAssets = ocrInputs.resolve("latin")
val ocrLanguages = setOf("eng", "deu", "fra", "spa", "por", "ind")
val ocrNotices = setOf("wrapper", "tesseract", "tessdata_fast", "leptonica", "libjpeg", "libpng")
require(ocrAar.isFile &&
    ocrAssets.resolve("tessdata").list()?.toSet() == ocrLanguages.map { "$it.traineddata" }.toSet() &&
    ocrAssets.resolve("licenses/tesseract").list()?.toSet() == ocrNotices.map { "$it.txt" }.toSet()) {
    "Prepare the pinned OCR inputs with python tools/prepare_ocr_benchmark.py <inputs directory>"
}
android.sourceSets.getByName("main").assets.srcDir(ocrAssets)

dependencies {
    constraints {
        implementation("com.google.guava:guava:33.7.2-android") {
            because("Resolve the Android runtime dependency with the fix for GHSA-xxph-c9ww-hj94")
        }
    }
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.window:window-java:1.2.0")
    implementation("com.google.crypto.tink:tink-android:1.16.0")
    implementation("net.zetetic:sqlcipher-android:4.17.0@aar")
    implementation("androidx.sqlite:sqlite:2.6.2")
    val media3Version = "1.9.4"
    implementation("androidx.media3:media3-exoplayer:$media3Version")
    implementation("androidx.media3:media3-ui:$media3Version")
    implementation("androidx.exifinterface:exifinterface:1.4.2")
    implementation("com.google.android.gms:play-services-auth:22.0.0")
    implementation(files(ocrAar))
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.xerial:sqlite-jdbc:3.46.1.0")
}
