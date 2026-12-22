plugins {
    id("com.android.library")
    // AGP 9+ built-in Kotlin
}

android {
    namespace = "com.bytedance.danmaku.render.engine"
    compileSdk {
        version = release(37) {
            minorApiLevel = 0
        }
    }

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    kotlin {
        jvmToolchain(21)
    }

    buildFeatures {
        buildConfig = true
    }

}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")

    // android.jar 的 org.json 是桩；BAS(JSON) 解析单测需要真实实现
}
