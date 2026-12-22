plugins { id("com.android.library") }

android {
    namespace = "com.android.purebilibili.player.core"
    compileSdk { version = release(37) { minorApiLevel = 0 } }
    defaultConfig { minSdk = 26 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    kotlin { jvmToolchain(21) }
}

dependencies {
    api(project(":core-data"))
    implementation(project(":settings-core"))
    implementation(project(":dolby-ffmpeg-decoder"))
    api("androidx.media3:media3-exoplayer:1.11.1")
    implementation("androidx.media3:media3-exoplayer-dash:1.11.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.11.1")
    implementation("androidx.media3:media3-datasource-okhttp:1.11.1")
    implementation("androidx.media3:media3-datasource-cronet:1.11.1") {
        exclude(group = "org.chromium.net", module = "cronet-api")
        exclude(group = "com.google.android.gms", module = "play-services-cronet")
    }
    implementation("org.chromium.net:cronet-bundled:500.1.0")
    api("androidx.media3:media3-session:1.11.1")
}
