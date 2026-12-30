plugins {
    // Downloads the JDK of -Pcimiento.java when no installed one matches.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "cimiento"

// The command line. The template in templates/app/ is a build of its own (templates/try.sh), and also inside the
// command line's jar, for `cimiento new app`.
include("cimiento")
// The site, vimagox.dev/cimiento: site/ and the Markdown pages site/docs.txt lists. Not published.
include("cimiento-site")
