// Publishing the command line to Maven Central as co.vimagox.cimiento:cimiento: sources and javadoc jars, the POM Central asks for,
// a signature when a key is given, and a local staging repository (build/central at the repository's root) that the root
// build's stageForCentral bundles. The signing key comes from Gradle properties or the environment, never the repository:
//   signingInMemoryKey, signingInMemoryKeyPassword (ORG_GRADLE_PROJECT_signingInMemoryKey...): an ASCII-armoured secret key;
//   or signing.gnupg.keyName (and gpg on the PATH): the local gpg's key.
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.api.publish.maven.tasks.PublishToMavenRepository
import org.gradle.plugins.signing.SigningExtension

apply(plugin = "maven-publish")
apply(plugin = "signing")

configure<JavaPluginExtension> {
    withSourcesJar()
    withJavadocJar()
}

configure<PublishingExtension> {
    repositories {
        maven {
            name = "staging"
            url = uri(rootDir.resolve("build/central/repository"))
        }
    }
    publications.create("maven", MavenPublication::class.java) {
        from(components.getByName("java"))
        pom {
            name.set("Cimiento")
            description.set(provider { project.description })
            url.set("https://vimagox.dev/cimiento/")
            inceptionYear.set("2026")
            licenses {
                license {
                    name.set("MIT License")
                    url.set("https://opensource.org/licenses/MIT")
                    distribution.set("repo")
                }
            }
            developers {
                developer {
                    id.set("vimagox")
                    name.set("vimagox")
                    url.set("https://github.com/vimagox")
                }
            }
            scm {
                url.set("https://github.com/vimagox/cimiento")
                connection.set("scm:git:https://github.com/vimagox/cimiento.git")
                developerConnection.set("scm:git:ssh://git@github.com/vimagox/cimiento.git")
            }
            issueManagement {
                system.set("GitHub")
                url.set("https://github.com/vimagox/cimiento/issues")
            }
        }
    }
}

// this version's earlier files go first: a jar built again beside an old signature would pass the bundle's check and fail at Central
val stagingRoot = rootDir.resolve("build/central/repository")
tasks.withType(PublishToMavenRepository::class.java).configureEach {
    val staging = repository.name == "staging"
    doFirst {
        val p = publication
        if (staging) stagingRoot.resolve("${p.groupId.replace('.', '/')}/${p.artifactId}/${p.version}").deleteRecursively()
    }
}

configure<SigningExtension> {
    val key = findProperty("signingInMemoryKey") as String?
    val publications = the<PublishingExtension>().publications
    when {
        // -Pcentral.sign=false: nothing signed, and the key is left alone
        findProperty("central.sign") == "false" -> {}
        key != null -> {
            useInMemoryPgpKeys(findProperty("signingInMemoryKeyId") as String?, key, findProperty("signingInMemoryKeyPassword") as String?)
            sign(publications)
        }
        findProperty("signing.gnupg.keyName") != null -> {
            useGpgCmd()
            sign(publications)
        }
        // no key: staged unsigned, to look at; publishToCentral refuses it
    }
}
