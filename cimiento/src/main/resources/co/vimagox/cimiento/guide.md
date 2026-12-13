# Cimiento: the guide

Cimiento makes JavaFX apps that start on solid ground: a main window, settings, a splash screen, translations and
installers, ready on day one. This guide is the same for people and for agents (`cimiento guide`).

## Start an app

```sh
cimiento new app "Field Notes" --id com.acme.notes --vendor "Acme"
cd field-notes
./gradlew :app:run
```

- The name is the app's, as its windows and installers show it. The folder is the name in lower case with dashes
  (`--dir` for another), and the package is the id.
- `--id` is a reversed domain of your own and a name; without it the app gets `com.example.<name>`, which
  `cimiento doctor` points out.
- `--dry-run` lists the files it would make; `--json` says the same for an agent.
- Run again with the same words, it changes nothing. When the folder holds a file that differs, it writes nothing and
  names the file.

## Check it

```sh
cimiento doctor
```

In an app's folder (or with `--dir`): the Java Gradle runs on, the tools the installers need on this system, the app's
name, id, vendor and version, its icon, and its translations, key by key. A problem ends with exit code 1; a warning
does not. It only reads.

## What an app holds

```
app/                  the app: Main, App, MainWindow, SettingsPage, Settings, Messages, Splash, Icons, AppInfo
brand/icon.png        the app's icon: every window, installer and system icon is made from it
buildSrc/             Java and JavaFX for every module; jlink and jpackage for the installers
docs/signing.md       how a person signs and notarizes the installers
gradle.properties     the app's name, id, vendor, version, modules and Java (17 or later)
AGENTS.md, CLAUDE.md  the rules for agents working on the app
```

## Work on it

- **Words** go in `messages.properties` and in every language beside it, never in code: `Messages.get(key, args...)`.
  A test fails when a language is missing a key.
- **Settings** go through `Settings`: one file, `settings.properties`, in the system's place for an app's settings.
  The main window's place and size are remembered there.
- **Slow work at start** goes in `App.init`, which reports its progress to the splash screen.
- **Looks** go in `app.css`, with JavaFX's looked-up colours.
- **Installers**: `./gradlew :app:package` makes the one for this system (`.dmg`, `.msi`, `.deb` and `.rpm`), with a
  Java runtime trimmed to the app's modules. They are not signed: `docs/signing.md` says how a person does it.

## Rules Cimiento keeps

- Every command can run twice: the second run changes nothing. `--dry-run` says what would change; `--json` is for
  agents.
- Releasing is a person's: Cimiento never creates, reads or moves a signing key, a certificate or a store account.
- A new app gets a neutral look and a placeholder icon, never Cimiento's brand.
