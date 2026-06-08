pluginManagement {
    repositories {
        maven { setUrl("file:///workspace/local-maven-repo") }
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        maven { setUrl("file:///workspace/local-maven-repo") }
    }
}

rootProject.name = "NetworkLatencyTest"
include(":app")
