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

rootProject.name = "FitBite"

include(":app")
include(":core:model")
include(":core:domain")
include(":core:designsystem")
include(":core:data")
include(":core:mascot")
include(":feature:dashboard")
include(":feature:onboarding")
include(":feature:search")
include(":feature:diary")
include(":feature:planner")
include(":feature:profile")
include(":feature:widget")
include(":feature:reminder")
include(":feature:health")
include(":feature:friends")
