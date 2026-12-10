plugins {
    id("com.android.application")
    id("kotlin-android")
    // The Flutter Gradle Plugin must be applied after the Android and Kotlin Gradle plugins.
    id("dev.flutter.flutter-gradle-plugin")
}


val developmentSigningRequired = providers.environmentVariable("NUVIA_DEVELOPMENT_SIGNING").orNull == "1"
fun developmentSigningValue(name: String): String =
    providers.environmentVariable(name).orNull?.takeIf { it.isNotBlank() }
        ?: error("Missing development signing input: $name")

// Google's unmodified SDK brings a diagnostics transport and INTERNET. The
// default offline artifact does not include it. See docs/stage-8e5a2-play-billing.md.
val includePlaySdk = providers.environmentVariable("NUVIA_INCLUDE_PLAY_BILLING_SDK").orNull == "1"
val proBillingEnabled = providers.environmentVariable("NUVIA_PLAY_BILLING_ENABLED").orNull == "1"
val proBillingKey = providers.environmentVariable("NUVIA_PLAY_BILLING_PUBLIC_KEY").orNull.orEmpty()
require(!proBillingEnabled || (includePlaySdk && proBillingKey.length in 300..2048 && proBillingKey.matches(Regex("[A-Za-z0-9+/=]+")))) {
    "Configured billing requires the Base64 Play licensing public key"
}

android {
    namespace = "com.simplecraft.nuvia"
    buildFeatures { buildConfig = true }
    sourceSets.getByName("main").java.srcDir(
        if (includePlaySdk) "src/playBilling/kotlin" else "src/offlineBilling/kotlin"
    )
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
        applicationId = "com.simplecraft.nuvia"
        // You can update the following values to match your application needs.
        // For more information, see: https://flutter.dev/to/review-gradle-config.
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("boolean", "PLAY_BILLING_ENABLED", proBillingEnabled.toString())
        buildConfigField("String", "PLAY_BILLING_KEY", "\"${if (proBillingEnabled) proBillingKey else ""}\"")
        minSdk = 29
        targetSdk = 36
        versionCode = flutter.versionCode
        versionName = flutter.versionName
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
android.sourceSets.getByName("androidTest").assets.srcDir("src/test/resources")

dependencies {
    constraints {
        implementation("com.google.guava:guava:33.7.2-android") {
            because("Resolve the Android runtime dependency with the fix for GHSA-xxph-c9ww-hj94")
        }
    }
    if (includePlaySdk) implementation("com.android.billingclient:billing:9.0.0")
    testImplementation("org.json:json:20180813")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.window:window-java:1.2.0")
    implementation("com.google.crypto.tink:tink-android:1.16.0")
    implementation("net.zetetic:sqlcipher-android:4.17.0@aar")
    implementation("androidx.sqlite:sqlite:2.6.2")
    val media3Version = "1.9.4"
    implementation("androidx.media3:media3-exoplayer:$media3Version")
    implementation("androidx.media3:media3-ui:$media3Version")
    implementation("androidx.exifinterface:exifinterface:1.4.2")
    implementation(files(ocrAar))
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.xerial:sqlite-jdbc:3.46.1.0")
}
