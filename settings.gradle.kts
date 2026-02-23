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

rootProject.name = "LifeOS"

include(":app")

// Core modules
include(":core:designsystem")
include(":core:database")
include(":core:common")
include(":core:navigation")
include(":core:ai")

// Feature modules
include(":feature:driver")
include(":feature:universidad")
include(":feature:wellness")
include(":feature:gastos")
