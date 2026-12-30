# My App

A JavaFX app, started from [Cimiento](https://github.com/vimagox/cimiento).

## Build and run

```sh
./gradlew build            # compile and test (headless), on Java 21 (gradle.properties: jdk=21)
./gradlew :app:run         # the app
./gradlew :app:package     # its installer for this system, in app/build/installer
./gradlew :workbench:run   # the app's own components, each in its variants and themes (Abanico)
```

Gradle runs on Java 17 or later (`JAVA_HOME`). The app's own Java is a Gradle toolchain: `-Pjdk=25` for another, which
is downloaded when none installed matches.

## What it holds

```
app/                  the app: main window, settings, themes, splash screen, words, recordings, installers
components/           the app's own components, and its themes (themes/light.css, themes/dark.css)
workbench/            every component in its variants and themes, shown and checked with Abanico
brand/icon.png        the app's icon: every window, installer and system icon is made from it
buildSrc/             app-java (Java and JavaFX, the same on every module) and app-installer (jlink and jpackage)
docs/signing.md       how a person signs and notarizes the installers (nothing of it is automated)
gradle.properties     the app's name, id, vendor, version and Java
```

- **Settings** are in one file, `settings.properties`, in the system's place for an app's settings (on macOS
  `~/Library/Application Support/My App`), or in the folder the `app.home` system property names. They hold the main
  window's place and size, the language, the theme, the splash screen and the recording switches.
- **Themes** are stylesheets that set JavaFX's looked-up colours; the app's components and
  [Ladrillo](https://vimagox.dev/ladrillo/)'s follow them. The settings page switches them at once.
- **Recordings**: [Huella](https://vimagox.dev/huella/) records what the person does, on their machine. Its recording
  bar (Shortcut+Shift+R) and the control for local tools are settings, off until the person turns them on.
- **Components** are built in `components/`, and each is shown in its variants on the
  [Abanico](https://vimagox.dev/abanico/) workbench, where `./gradlew :workbench:abanicoCheck` checks every one.
  Ladrillo's components are there too, after the app's own, to look at before using one. A person can accept a whole
  component there once it looks right; the acceptance records their name from `-Papprover="Your Name"` (or
  `approver=Your Name` in `~/.gradle/gradle.properties`), else this computer's user name, which a public repository
  would publish.
- **Words** are in `app/src/main/resources/com/example/app/messages*.properties`: English first, then Spanish. A test
  fails when a language is missing a key. A new language is `cimiento add language <tag>`: a file, and a line in `Messages.LANGUAGES`.
- **The splash screen** shows while the app starts (`App.init`, the place for slow work at start), with the progress the
  app reports. Settings turn it off.
- **The installers** carry a Java runtime trimmed to the app's modules (`app.modules` in `gradle.properties`): `.dmg` on
  macOS, `.msi` on Windows (with [WiX 3](https://wixtoolset.org)), `.deb` and `.rpm` on Linux (`rpmbuild` for the
  `.rpm`). CI builds the three and keeps them.

## Make it yours

1. `gradle.properties`: the app's vendor and description. `cimiento new app` set its name and id, and named the
   package after the id.
2. `brand/icon.png`: a square PNG, 1024 pixels.
3. `cimiento doctor` says what is left.
