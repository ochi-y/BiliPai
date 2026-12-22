plugins {
    `java-library`
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

dependencies {
    // Keep aligned with AGP 9.3.2; this jar is consumed by Lint, never the APK.
    compileOnly("com.android.tools.lint:lint-api:32.3.2")
}

tasks.jar {
    manifest.attributes["Lint-Registry-v2"] = "com.android.purebilibili.lint.CiIssueRegistry"
}
