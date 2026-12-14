// Abanico, Ladrillo and Huella from Maven local (each library's ./gradlew publishLocal), for an app that is set up as the
// template is: Central only. Give it to the app's Gradle, which then also looks in Maven local, for the three groups alone:
//
//     ./gradlew build --init-script <cimiento>/gradle/try-local.init.gradle.kts
//     LOCAL=1 templates/try.sh
//
// The app itself never names Maven local, so a version that is not on Central yet fails without this.
val libraries = listOf("co.vimagox.abanico", "co.vimagox.ladrillo", "co.vimagox.huella")
fun RepositoryHandler.librariesLocal() = mavenLocal { content { libraries.forEach { includeGroup(it) } } }

settingsEvaluated {
    // plugins (Abanico's): with no repositories of its own, Gradle's default (the Plugin Portal) stays
    val plugins = pluginManagement.repositories
    if (plugins.isEmpty()) plugins.gradlePluginPortal()
    plugins.librariesLocal()

    // where the settings list repositories, there; else in every project
    val shared = dependencyResolutionManagement.repositories
    if (shared.isNotEmpty()) shared.librariesLocal()
    else gradle.allprojects { repositories.librariesLocal() }
}
