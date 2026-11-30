pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://ads.maven.yandex.net/")
        maven("https://developer.huawei.com/repo/")
        maven("https://jitpack.io")
    }
}

rootProject.name = "JetAdsSub"
include(":jetadssub")
