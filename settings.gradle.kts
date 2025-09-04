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
        maven { url = uri("https://repo1.maven.org/maven2") } // mirror directo
        maven { url = uri("https://maven.pkg.jetbrains.space/kotlin/p/kotlin/gradle") } // repo oficial de Kotlin
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://repo1.maven.org/maven2") } // mirror directo
        maven { url = uri("https://maven.pkg.jetbrains.space/kotlin/p/kotlin/gradle") } // repo oficial de Kotlin

    }
}


rootProject.name = "HouseholdStock"
include(":app")
