import java.io.File
import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.kotlinAndroid)
    alias(libs.plugins.licenseReport)
}

android {
    namespace = "com.fadcam"
    compileSdk = 36

    /**
     * Version suffix for the debug/beta channel.
     */
    val DEBUG_VERSION_SUFFIX = "-beta1"

    val isBundle = gradle.startParameter.taskNames.any { it.lowercase().contains("bundle") }

    splits {
        abi {
            isEnable = !isBundle
            reset()
            include("arm64-v8a", "armeabi-v7a")
            isUniversalApk = true
        }
    }

    // ── Brand (single source of truth) ──────────────────────────────
    val brandName = "LensLock"
    val brandSlug = "LensLockRoot"
    val brandPackageId = "com.lenslock.root"

    defaultConfig {
        applicationId = brandPackageId
        minSdk = 24
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        versionCode = 45
        versionName = "4.5.0"
        buildConfigField("boolean", "LITE_EDITION", "false")
        buildConfigField("boolean", "ENABLE_PRO_REMINDER", "false")
        buildConfigField("String", "TIER", "\"FREE\"")
        buildConfigField("String", "BRAND_NAME", "\"$brandName\"")
        buildConfigField("String", "BRAND_SLUG", "\"$brandSlug\"")
        resValue("string", "app_name", "LensLock Root")
        buildConfigField("boolean", "ROOT_BUILD", "true")
        vectorDrawables.useSupportLibrary = true
        
        ndk {
            debugSymbolLevel = "FULL"
        }
    }

    signingConfigs {
        create("release") {
            val props = Properties()
            val propsFile = rootProject.file("local.properties")
            require(propsFile.exists()) {
                "local.properties is missing. It must define KEYSTORE_FILE, KEYSTORE_PASSWORD, KEY_ALIAS and KEY_PASSWORD."
            }
            propsFile.inputStream().use { props.load(it) }
            val keystoreFile = props.getProperty("KEYSTORE_FILE", "")
            require(keystoreFile.isNotEmpty() && file(keystoreFile).exists()) {
                "KEYSTORE_FILE in local.properties is missing or points at a file that does not exist. Release and debug builds are signed with this key."
            }
            storeFile = file(keystoreFile)
            storePassword = props.getProperty("KEYSTORE_PASSWORD", "")
            keyAlias = props.getProperty("KEY_ALIAS", "")
            keyPassword = props.getProperty("KEY_PASSWORD", "")
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".beta"
            isDebuggable = true
            versionNameSuffix = "-beta1"
            resValue("string", "app_name", "LensLock Root Beta")
            signingConfig = signingConfigs.getByName("release")
        }
        
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            isDebuggable = false
            signingConfig = signingConfigs.getByName("release")
        }
    }
    
    flavorDimensions += "pro"
    
    productFlavors {
        create("default") {
            dimension = "pro"
        }
        create("full") {
            dimension = "pro"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.systemProperty("fadcamModuleDir", project.projectDir.absolutePath)
                it.systemProperty("fadcamRepoDir", project.rootDir.absolutePath)
            }
        }
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    sourceSets {
        getByName("main") {
            java.srcDir("libs/AppLockLibrary/src/main/java")
            res.srcDir("libs/AppLockLibrary/src/main/res")
        }
        
        // Full flavor source set for FadRec screen recording, dual-cam, Faditor, etc.
        getByName("full") {
            java.srcDir("src/full/java")
            res.srcDir("src/full/res")
        }
    }

    configurations.configureEach {
        exclude(group = "com.google.android.play")
    }

    packaging {
        jniLibs {
            excludes += listOf("**/x86/**", "**/x86_64/**", "**/mips/**", "**/mips64/**")
            excludes += listOf(
                "**/libc++_shared.so",
                "**/libopencv_java5.so",
                "**/libavcodec.so",
                "**/libavformat.so",
                "**/libavfilter.so",
                "**/libavdevice.so",
                "**/libavutil.so",
                "**/libswscale.so",
                "**/libswresample.so",
                "**/libffmpegkit.so",
                "**/libffmpegkit_abidetect.so",
            )
            useLegacyPackaging = false
        }
        resources {
            excludes += listOf(
                "META-INF/LICENSE",
                "META-INF/LICENSE.txt",
                "META-INF/NOTICE",
                "META-INF/NOTICE.txt",
                "META-INF/DEPENDENCIES",
                "META-INF/*.kotlin_module",
                "META-INF/AL2.0",
                "META-INF/LGPL2.1",
                "**/*.kotlin_module",
                "**/*.kotlin_builtins",
                "**/*.proto",
                "assets/PSDs/**"
            )
        }
    }

    androidResources {
        additionalParameters.add("--no-version-vectors")
        localeFilters.addAll(listOf(
            "en", "ar", "de", "el", "es", "et", "fr", "in", "it", "ps", "ru", "tr", "zh-rCN"
        ))
    }

    buildFeatures {
        buildConfig = true
    }

    licenseReport {
        copyHtmlReportToAssets = false
        copyJsonReportToAssets = false
        copyCsvReportToAssets = false
        copyTextReportToAssets = false
    }

    lint {
        checkReleaseBuilds = false
        disable += "MissingTranslation"
        disable += "WearPasswordInput"
        // Upstream intentionally reads Material's internal NavigationBarItemView for
        // the monochrome nav labels.
        disable += "RestrictedApi"
        // Faditor uses media3's unstable APIs deliberately.
        disable += "UnsafeOptInUsageError"
        disable += "ForegroundServiceType"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")

    implementation(libs.activity)
    implementation(libs.appintro.v631)
    implementation(libs.appcompat)
    implementation(libs.camerax.camera2)
    implementation(libs.camerax.core)
    implementation(libs.camerax.extensions)
    implementation(libs.camerax.view)
    implementation(libs.zxing.android.embedded)
    implementation(libs.camerax.lifecycle)
    implementation(libs.camerax.video)
    implementation(libs.constraintlayout)
    implementation(libs.gridlayout)
    implementation(libs.core.ktx)
    implementation(libs.androidx.biometric)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
    implementation(libs.media3.transformer)
    implementation(libs.media3.effect)
    implementation(libs.media)
    implementation(libs.glide)
    implementation(libs.gson)
    implementation(libs.lottie)
    implementation(libs.material)
    implementation(libs.navigation.fragment.ktx)
    implementation(libs.navigation.ui.ktx)
    implementation(libs.swiperefreshlayout)
    
    // SplashScreen for splash theme
    implementation("androidx.core:core-splashscreen:1.0.1")
    
    // Missing dependencies
    implementation(libs.documentfile)
    implementation(libs.lifecycle.process)
    implementation(libs.osmdroid.android)
    
    // Root capabilities
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.1")

    // Full flavor dependencies (screen recording, dual-cam, motion/detection, Faditor, etc.)
    // Scoped to the "full" flavor only: the stripped "default" flavor does not compile
    // src/full/java, so it must not pull in LiteRT/OpenCV/ffmpeg.
    val fullFlavors = listOf("full")
    fullFlavors.forEach { flavor ->
        add("${flavor}Implementation", libs.litert)
        add("${flavor}Implementation", libs.litert.api)
        add("${flavor}Implementation", libs.litert.gpu)
        add("${flavor}Implementation", libs.opencv.android)
        add("${flavor}Implementation", libs.okhttp)
    }

    // Media3 for fragmented MP4 muxing
    implementation(libs.media3.muxer)
    implementation(libs.media3.common)
    implementation(libs.media3.container)
    
    // NanoHTTPD for HTTP streaming server
    implementation(libs.nanohttpd.core)
    
    // Room database
    implementation(libs.room.runtime)
    
    annotationProcessor(libs.compiler)
    annotationProcessor(libs.room.compiler)

    // ffmpeg-kit (Full flavor only — src/full code: Faditor, remux, batch export, probe)
    val ffmpegAar = mapOf("name" to "ffmpeg-kit-full-6.0-2.LTS", "ext" to "aar")
    add("fullImplementation", ffmpegAar)

    implementation(libs.smart.exception.java)
    implementation(fileTree(mapOf("dir" to "libs/aar", "include" to listOf("*.aar"))))

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation("org.mockito:mockito-core:5.2.0")
    testImplementation("org.mockito.kotlin:mockito-kotlin:5.1.0")
    testImplementation("org.json:json:20240303")

    androidTestImplementation(libs.okhttp)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}

// License Report
abstract class PrepareLicenseAsset : DefaultTask() {
    @get:InputFile
    abstract val report: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun copy() {
        val out = outputDir.get().asFile
        out.mkdirs()
        report.get().asFile.copyTo(File(out, "open_source_licenses.json"), overwrite = true)
    }
}

androidComponents {
    onVariants { variant ->
        val cap = variant.name.replaceFirstChar { it.uppercase() }
        val reportDir = layout.buildDirectory.dir("reports/licenses/${variant.name}")
        tasks.matching { it.name == "license${cap}Report" }.configureEach {
            try {
                javaClass.getMethod("setOutputDir", File::class.java)
                    .invoke(this, reportDir.get().asFile)
            } catch (e: NoSuchMethodException) {
                logger.warn("License report task has no setOutputDir; reports may collide")
            }
        }
        val prepare = tasks.register<PrepareLicenseAsset>("prepare${cap}LicenseAsset") {
            group = "reporting"
            description = "Copies the license report for the ${variant.name} variant onto its asset path."
            dependsOn("license${cap}Report")
            report.set(reportDir.map { it.file("license${cap}Report.json") })
            outputDir.set(layout.buildDirectory.dir("generated/licenses/${variant.name}"))
        }
        variant.sources.assets?.addGeneratedSourceDirectory(prepare) { it.outputDir }
    }
}