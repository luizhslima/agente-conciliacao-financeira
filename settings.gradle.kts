pluginManagement {
    includeBuild("build-logic")
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        mavenCentral()
    }
}

rootProject.name = "recon-agent"

// Aplicações implantáveis
include(":apps:recon-api")

// Bibliotecas compartilhadas (sem Spring)
include(":libs:recon-domain")

// Ferramentas de desenvolvimento e avaliação
include(":tools:data-generator")
