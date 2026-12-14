// The workbench: the app's own components in all their variants, in each of the app's themes, shown and checked with
// Abanico (./gradlew :workbench:run, :workbench:abanicoCheck). The components live in :components; nothing moves from here.
plugins {
    id("app-java")
    application
    alias(libs.plugins.abanico)
}

dependencies {
    implementation(project(":components"))
    implementation(libs.abanico.app)
    // Ladrillo's components in their variants, after the app's own: to look at one before using it
    implementation(libs.ladrillo.variants)
    testImplementation(libs.abanico.test)
}

abanico {
    title.set("My App components")
    // no pictures: a person looks at each variant here, in each theme
    pictures.set(false)
}

application {
    mainClass.set("com.example.app.workbench.Workbench")
}

tasks.named<JavaExec>("run") {
    // the Source tab reads the variants from here
    workingDir = projectDir
    // who accepts a component, as the acceptances record it: -Papprover="Your Name", else this computer's user name
    findProperty("approver")?.let { systemProperty("abanico.approver", it) }
}
