pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "LumenVideoStudio"
include(":app", ":core:common", ":core:design", ":core:database", ":core:datastore", ":core:media", ":domain", ":data")
