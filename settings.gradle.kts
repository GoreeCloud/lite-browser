pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "LiteBrowser"
include(":core", ":app")

// GoreeCloud UI, pinned as a git submodule. Never edited here.
include(":gc-ui-compose")
project(":gc-ui-compose").projectDir =
    file("third_party/gc-ui/android/material3-expressive/gc-ui-compose")
