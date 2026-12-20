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
        maven { url = uri("https://nexus-external.rustore.ru/repository/maven-rustore-exposed") } // Репозиторий RuStore
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://nexus-external.rustore.ru/repository/maven-rustore-exposed") } // Репозиторий RuStore
    }
}

rootProject.name = "TarotApp"
include(":app")