import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.kotlinCocoapods)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    iosArm64()
    iosSimulatorArm64()

    jvm()

    js {
        browser()
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }

    cocoapods {
        summary = "ONNX Runtime KMP wrapper"
        homepage = "https://github.com/example/onnxruntime-kmp"
        version = "1.0.0"
        ios.deploymentTarget = "16.0"

        framework {
            baseName = "OnnxRuntimeKmp"
            isStatic = true
        }

        pod("onnxruntime-objc") {
            version = "~> 1.21.0"
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
        }
        androidMain.dependencies {
            implementation("com.microsoft.onnxruntime:onnxruntime-android:1.21.0")
        }
        jvmMain.dependencies {
            implementation("com.microsoft.onnxruntime:onnxruntime:1.21.0")
        }
        jsMain.dependencies {
            implementation(npm("onnxruntime-web", "1.21.0"))
        }
        wasmJsMain.dependencies {
            implementation(npm("onnxruntime-web", "1.21.0"))
        }
    }
}

android {
    namespace = "com.suho.kmmonnx.onnxruntime"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
