# Releasing

A release of Cimiento is two things, both made by `./gradlew stageRelease -Pversion=x.y.z`:

| What | Where | For |
|---|---|---|
| `co.vimagox.cimiento:cimiento` | Maven Central | the command line's jar, with sources and javadoc, the template inside it |
| `cimiento-x.y.z.zip` and `SHA256SUMS` | a GitHub release | the command line to unzip and put on the PATH: `bin/cimiento`, `bin/cimiento.bat` |

The jar is Java 8 bytecode with no dependency. A new app made by it names released versions of Abanico, Ladrillo and
Huella, so Cimiento is released after them.

Releasing is a person's: the steps that need an account, a key or a token are theirs, and nothing here holds one.

## Once

The account, the namespace `co.vimagox` (which covers `co.vimagox.cimiento`), the user token and the signing key are
the same as Abanico's: its [RELEASING.md](https://github.com/vimagox/abanico/blob/main/RELEASING.md) says how to make
each. Gradle reads them from
`~/.gradle/gradle.properties`, outside the repository: `centralUsername`, `centralPassword`, and either
`signing.gnupg.keyName` (with gpg) or `signingInMemoryKey` and `signingInMemoryKeyPassword`.

## Each release

1. **The libraries.** `templates/app/gradle/libs.versions.toml` names the versions of Abanico, Ladrillo and Huella
   that are on Maven Central. Before they are, try their candidates from Maven local:

   ```sh
   LOCAL=1 templates/try.sh                          # the template, with gradle/try-local.init.gradle.kts
   ```

2. **Main is green** in CI, on every Java and every system.
3. **Rehearse it as a user would.** Unzip the staged command line (step 4) somewhere of your own, put its `bin` on the
   PATH, and follow the guide: `cimiento new app`, `cimiento doctor`, `./gradlew :app:run`, `cimiento package`.
4. **Stage it**, without uploading:

   ```sh
   ./gradlew stageRelease -Pversion=0.1.0
   ```

   It writes `build/central/cimiento-0.1.0-central.zip` and says "The bundle is complete: signed, with checksums, sources
   and javadoc", or what is missing; and `build/release/cimiento-0.1.0.zip` with `SHA256SUMS`. With
   `-Pcentral.sign=false` nothing is signed, to look at the files without the key.
5. **Upload it** (a person, with their token and key):

   ```sh
   ./gradlew publishToCentral -Pversion=0.1.0
   ```

   It refuses a `-SNAPSHOT` version, an unsigned bundle or missing credentials. The deployment waits in the portal
   (<https://central.sonatype.com/publishing/deployments>): look at its files, then press **Publish**.
6. **Tag it and make the GitHub release** with the zip:

   ```sh
   git tag v0.1.0 && git push origin v0.1.0
   gh release create v0.1.0 build/release/cimiento-0.1.0.zip build/release/SHA256SUMS --title "Cimiento 0.1.0" --draft
   ```

   Read the draft, then publish it.
7. **The site.** Once Central shows the version, the guide's install section and the site speak of it (they wait until
   then, because `main` publishes the site). Then set `version` in `gradle.properties` to the next `-SNAPSHOT`.

A version on Central can never be changed or taken back: a mistake is fixed by the next version.
