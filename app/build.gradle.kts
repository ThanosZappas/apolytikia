import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "gr.apolytikia"
    compileSdk = 36

    defaultConfig {
        applicationId = "gr.apolytikia"
        minSdk = 29
        targetSdk = 36
        versionCode = 4
        versionName = "1.3.0"
    }

    // Release signing: keystore.properties (not in git) next to settings.gradle.kts, e.g.
    //   storeFile=/home/me/keys/apolytikia.jks
    //   storePassword=…  keyAlias=apolytikia  keyPassword=…
    // Without it, assembleRelease produces an unsigned APK.
    val keystoreProperties = rootProject.file("keystore.properties")
    if (keystoreProperties.exists()) {
        val props = Properties().apply { keystoreProperties.inputStream().use(::load) }
        signingConfigs.create("release") {
            storeFile = file(props.getProperty("storeFile"))
            storePassword = props.getProperty("storePassword")
            keyAlias = props.getProperty("keyAlias")
            keyPassword = props.getProperty("keyPassword")
        }
        buildTypes.getByName("release").signingConfig = signingConfigs.getByName("release")
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    jvmToolchain(17)
}

/** Copies the scraped year files (data/<year>.json) into the APK's assets/data/. */
abstract class CopyHymnDataTask : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val yearFiles: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun copy() {
        val years = yearFiles.files.filter { it.name.matches(Regex("""\d{4}\.json""")) }
        if (years.isEmpty()) throw GradleException("no data/<year>.json files to bundle")
        val target = outputDir.get().asFile.resolve("data")
        target.deleteRecursively()
        target.mkdirs()
        years.forEach { it.copyTo(target.resolve(it.name)) }
    }
}

val copyHymnData = tasks.register<CopyHymnDataTask>("copyHymnData") {
    // Ant patterns have no character classes; the task keeps only 4-digit names.
    yearFiles.from(rootProject.fileTree("data") { include("????.json") })
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(copyHymnData, CopyHymnDataTask::outputDir)
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.glance.appwidget)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.org.json)
}
