pluginManagement {
    repositories {
        google { content { includeGroupByRegex("com[.]android.*|androidx.*|com[.]google[.]testing.*") } }
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google { content { includeGroupByRegex("com[.]android.*|androidx.*|com[.]google[.]testing.*") } }
        mavenCentral()
    }
}

rootProject.name = "FoundFootage"
include(":app", ":capture", ":media", ":projects", ":presets", ":render-core", ":render-gl")
