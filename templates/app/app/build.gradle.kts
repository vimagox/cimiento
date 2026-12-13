// The app: its windows, settings, words and installers.
plugins {
    id("app-java")
    id("app-installer")
}

application {
    mainClass.set("com.example.app.Main")
}

// app.properties: the app's name, id and version, from gradle.properties
tasks.processResources {
    val values = mapOf(
        "name" to project.property("app.name"),
        "id" to project.property("app.id"),
        "version" to project.version.toString(),
    )
    inputs.properties(values)
    filesMatching("**/app.properties") { expand(values) }
}
