plugins {
    // AGP 9 Kotlin desteğini kendi içinde getirir; ayrı kotlin-android eklentisi gerekmez.
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.chessarenaplus.app"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "com.chessarenaplus.app"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 5
        versionName = "0.4.0"

        // İkisi de herkese açık değerlerdir; yetkiyi veritabanındaki RLS kuralları belirler. Gizli anahtar
        // (service_role, sb_secret_...) buraya asla yazılmaz.
        buildConfigField("String", "SUPABASE_URL", "\"https://vqjwhunssevjzlwfdroc.supabase.co\"")
        buildConfigField("String", "SUPABASE_KEY", "\"sb_publishable_cBC-24PGuZ5sIco2GRABPg_kJpeuHYO\"")
    }

    ndkVersion = libs.versions.ndk.get()

    defaultConfig {
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }
        externalNativeBuild {
            cmake {
                arguments += listOf("-DANDROID_STL=c++_static", "-DCMAKE_BUILD_TYPE=Release")
                targets += "stockfish"
            }
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = libs.versions.cmake.get()
        }
    }

    // Stockfish ayrı bir program olarak çalıştırılır; bunun için diske çıkarılması gerekir.
    packaging {
        jniLibs.useLegacyPackaging = true
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
        // Telefonda elle deneme: yayın sürümü gibi iyileştirilir, debug anahtarıyla imzalanır. Debug
        // paketinde Android kodu iyileştirmediği için Compose arayüzü gerçekte olduğundan yavaş çalışır.
        create("preview") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

// Testler aynı motor kaynağını bilgisayar için derleyip gerçek Stockfish ile çalışır.
val hostEngineDir = layout.buildDirectory.dir("host-engine")
val cmakeExecutable = androidComponents.sdkComponents.sdkDirectory.map {
    it.file("cmake/${libs.versions.cmake.get()}/bin/cmake").asFile.path
}
// Windows'ta C++ derleyicisi genelde kurulu değildir; orada motor testleri atlanır.
val canBuildHostEngine = !System.getProperty("os.name").startsWith("Windows")
val configureHostEngine = tasks.register<Exec>("configureHostEngine") {
    enabled = canBuildHostEngine
    inputs.file("src/main/cpp/CMakeLists.txt")
    outputs.file(hostEngineDir.map { it.file("CMakeCache.txt") })
    val source = file("src/main/cpp").path
    val target = hostEngineDir.get().asFile.path
    executable = cmakeExecutable.get()
    args("-S", source, "-B", target, "-DCMAKE_BUILD_TYPE=Release")
}
val buildHostEngine = tasks.register<Exec>("buildHostEngine") {
    enabled = canBuildHostEngine
    dependsOn(configureHostEngine)
    inputs.dir("src/main/cpp")
    outputs.file(hostEngineDir.map { it.file("stockfish") })
    executable = cmakeExecutable.get()
    args("--build", hostEngineDir.get().asFile.path, "--parallel", "4")
}
tasks.withType<Test>().configureEach {
    dependsOn(buildHostEngine)
    systemProperty("stockfish.path", hostEngineDir.get().file("stockfish").asFile.path)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.kotlinx.coroutines.android)

    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.auth)
    implementation(libs.supabase.postgrest)
    implementation(libs.supabase.storage)
    implementation(libs.supabase.functions)
    implementation(libs.ktor.client.android)

    implementation(libs.chessgame)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    testImplementation(libs.hilt.android.testing)
    kspTest(libs.hilt.compiler)
}
