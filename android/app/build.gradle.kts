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
    compileSdk = flutter.compileSdkVersion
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
        targetSdk = flutter.targetSdkVersion
        versionCode = flutter.versionCode
        versionName = flutter.versionName
        buildConfigField("boolean", "GOOGLE_DRIVE_CONFIGURED",
            (providers.environmentVariable("NUVIA_GOOGLE_DRIVE_CONFIGURED").orNull == "1").toString())
        buildConfigField("String", "ONEDRIVE_CLIENT_ID", "\"$oneDriveClient\"")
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

val latinOcr = "com.google.mlkit:text-recognition:16.0.1"
val experiment = providers.environmentVariable("NUVIA_TESSERACT_MODE").orNull
require(experiment == null || experiment in setOf("english", "latin"))
val experimentDir = experiment?.let {
    file(requireNotNull(providers.environmentVariable("NUVIA_TESSERACT_INPUTS").orNull) {
        "Set NUVIA_TESSERACT_INPUTS to the prepared, verified benchmark inputs"
    })
}
android.sourceSets.getByName("main").java.srcDir(
    if (experiment == null) "src/mlkit/kotlin" else "src/tesseract/kotlin"
)
if (experiment != null) {
    require(gradle.startParameter.taskNames.none { it.contains("release", ignoreCase = true) }) {
        "Experimental OCR cannot be packaged with a release task"
    }
    androidComponents.beforeVariants(androidComponents.selector().withBuildType("release")) { it.enable = false }
    android.defaultConfig.buildConfigField("String", "TESSERACT_MODE", "\"$experiment\"")
    android.sourceSets.getByName("main").assets.srcDir(experimentDir!!.resolve(experiment))
}
val latinOcrNotices by configurations.creating {
    isCanBeConsumed = false
    isTransitive = false
}
val bundleLatinOcrNotices by tasks.registering(Sync::class) {
    from({ zipTree(latinOcrNotices.singleFile) }) {
        include("third_party_licenses.json", "third_party_licenses.txt")
        into("licenses/ml-kit-ocr")
    }
    into(layout.buildDirectory.dir("generated/ocrNotices"))
}
if (experiment == null) {
    android.sourceSets.getByName("main").assets.srcDir(bundleLatinOcrNotices.map { it.destinationDir })
    tasks.matching { it.name.startsWith("merge") && it.name.endsWith("Assets") }.configureEach {
        dependsOn(bundleLatinOcrNotices)
    }
}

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
    if (experimentDir == null) {
        implementation(latinOcr)
        add(latinOcrNotices.name, "$latinOcr@aar")
    } else {
        implementation(files(experimentDir.resolve("tesseract4android-4.9.0.aar")))
    }
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.xerial:sqlite-jdbc:3.46.1.0")
}
