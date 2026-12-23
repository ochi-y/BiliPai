pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    // IDE 自带 JBR 可能高于项目要求；缺少 JDK 21 时允许 Gradle 获取对应工具链。
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

// ASM 补丁插件（ComposeDetachedOwnerGuard）以组合构建提供，独立 classpath，不进入 buildSrc。
includeBuild("build-logic")


dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google {
            content { excludeModule("org.jetbrains.kotlin", "compose-group-mapping") }
        }
        mavenCentral()
        maven {
            url = uri("https://jitpack.io")
            content { includeGroupByRegex("com\\.github\\..*") }
        }
        // 专用依赖只查询对应仓库，避免在公共仓库和其他私服逐个探测。
        exclusiveContent {
            forRepository {
                ivy {
                    name = "SharedViewKit"
                    url = uri("https://gitee.com/itgsa_sharedviewkit/SharedViewDemo/raw/8a353abbd49ca922ae70253236efab81c68f1c3c/app/libs/")
                    patternLayout { artifact("[module]-[revision].[ext]") }
                    metadataSources { artifact() }
                }
            }
            filter { includeModule("gsai.sdk", "sharedview-kit") }
        }
    }
}

rootProject.name = "BiliPai"
include(":app")
include(":system-animation-stubs")
include(":core-data")
include(":core-player")
include(":settings-core")
include(":network-core")
include(":design-system")
include(":design-tokens")
include(":material-icons")
include(":brand-motion")
include(":dolby-ffmpeg-decoder")
include(":danmaku-engine")
include(":ci-lint")
