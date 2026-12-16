pluginManagement {
    resolutionStrategy.eachPlugin {
        when (requested.id.id) {
            "com.android.application" ->
                useModule("com.android.tools.build:gradle:${requested.version}")
            "org.jetbrains.kotlin.plugin.compose" ->
                useModule(
                    "org.jetbrains.kotlin:compose-compiler-gradle-plugin:${requested.version}"
                )
            "com.google.devtools.ksp" ->
                useModule(
                    "com.google.devtools.ksp:symbol-processing-gradle-plugin:${requested.version}"
                )
        }
    }
    repositories {
        if (System.getenv("PM_REPO") != null)
            maven(System.getenv("PM_REPO")) { isAllowInsecureProtocol = url.host == "127.0.0.1" }
        else {
            google()
            mavenCentral()
            gradlePluginPortal()
        }
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        if (System.getenv("PM_REPO") != null)
            maven(System.getenv("PM_REPO")) { isAllowInsecureProtocol = url.host == "127.0.0.1" }
        else {
            google()
            mavenCentral()
        }
    }
}

rootProject.name = "ParallelMe"

include(":app")
