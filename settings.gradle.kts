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

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Momo"

include(
    ":app",
    ":core:model",
    ":core:security",
    ":core:database",
    ":core:datastore",
    ":core:designsystem",
    ":ai:api",
    ":ai:openai",
    ":ai:gemini",
    ":ai:anthropic",
    ":ai:openrouter",
    ":ai:ollama",
    ":agent:core",
)
