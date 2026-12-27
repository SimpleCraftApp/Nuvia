import java.security.KeyStore
import java.security.MessageDigest
import java.security.cert.X509Certificate
import java.util.Properties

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

// Store only the path in local.properties. Supply the password for one build.
val releaseStore = providers.environmentVariable("NUVIA_PRODUCTION_STORE").orNull
    ?: Properties().apply {
        rootProject.file("local.properties").takeIf { it.isFile }?.inputStream()?.use { load(it) }
    }.getProperty("nuvia.production.store")
val releasePassword = providers.environmentVariable("NUVIA_PRODUCTION_PASSWORD").orNull
val releaseAlias = "nuvia-release"
val releaseFingerprint = "5fd2721dd53f17e07d2307e5fcd8027e6e5639b4454c5b9bee1e62a8fd557b7b"
val verifyProductionSigner = tasks.register("verifyProductionSigner") {
    doLast {
        val path = releaseStore?.takeIf { it.isNotBlank() }
            ?: error("Set nuvia.production.store in local.properties or NUVIA_PRODUCTION_STORE.")
        val password = releasePassword?.takeIf { it.isNotBlank() }?.toCharArray()
            ?: error("Missing production signing password. See docs/production-signing.md.")
        try {
            val store = KeyStore.getInstance("PKCS12")
            project.file(path).inputStream().use { store.load(it, password) }
            check(store.isKeyEntry(releaseAlias)) { "Missing production key entry." }
            val certificate = store.getCertificate(releaseAlias) as X509Certificate
            certificate.checkValidity()
            val actual = MessageDigest.getInstance("SHA-256").digest(certificate.encoded)
                .joinToString("") { "%02x".format(it) }
            check(actual == releaseFingerprint) { "The supplied key is not Nuvia's production signer." }
        } finally {
            password.fill('\u0000')
        }
    }
}
tasks.matching { it.name in setOf("packageRelease", "validateSigningRelease", "signReleaseBundle", "packageReleaseBundle", "assembleRelease", "bundleRelease") }
    .configureEach { dependsOn(verifyProductionSigner) }

android {
    namespace = "com.simplecraft.nuvia"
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
        applicationId = "com.simplecraft.nuvia"
        // You can update the following values to match your application needs.
        // For more information, see: https://flutter.dev/to/review-gradle-config.
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        minSdk = 29
        targetSdk = 36
        versionCode = flutter.versionCode
        versionName = flutter.versionName
    }

    // The in-app language selector works offline, including Play-delivered installs.
    bundle.language.enableSplit = false

    val production = signingConfigs.create("production") {
        storeType = "PKCS12"
        storeFile = file(releaseStore?.takeIf { it.isNotBlank() } ?: "missing-production-store.p12")
        storePassword = releasePassword
        keyAlias = releaseAlias
        keyPassword = releasePassword
    }

    val targetAbis = providers.gradleProperty("target-platform").orNull?.split(",")?.mapNotNull {
        when (it) {
            "android-arm" -> "armeabi-v7a"
            "android-arm64" -> "arm64-v8a"
            "android-x86" -> "x86"
            "android-x64" -> "x86_64"
            else -> null
        }
    }.orEmpty()
    buildTypes.configureEach {
        // Flutter filters its own engine, but JNI libraries from AARs also
        // need the same ABI selection in local development APKs.
        if (name in setOf("debug", "profile") && targetAbis.isNotEmpty() &&
            !providers.gradleProperty("split-per-abi").isPresent) {
            ndk.abiFilters.addAll(targetAbis)
        }
    }

    buildTypes.getByName("release") {
        signingConfig = production
        // Flutter 3.29 filters its own libraries, but not JNI libraries in AARs.
        if (providers.gradleProperty("target-platform").orNull == "android-arm64") {
            ndk.abiFilters.add("arm64-v8a")
        }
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
