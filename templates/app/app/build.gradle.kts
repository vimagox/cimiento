// The app: its windows, settings, words and installers.
plugins {
    id("app-java")
    id("app-installer")
}

application {
    mainClass.set("com.example.app.Main")
}

dependencies {
    implementation(project(":components"))
    // Ladrillo: generic components on Modena's colours, and Words, which reads the app's words first
    implementation(libs.ladrillo)
    // Huella: records what the person does, on this machine only; the recording bar and the control behind settings
    implementation(libs.huella)
    implementation(libs.huella.control)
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
