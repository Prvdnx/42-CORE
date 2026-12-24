// Top-level settings. Without this file Android Studio cannot sync the
// project (it would not know the :app module or where plugins come from).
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
    }
}
rootProject.name = "ft_hangouts"
include(":app")
