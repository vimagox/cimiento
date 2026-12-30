# Cimiento: the guide

Cimiento makes JavaFX apps that start on solid ground: a main window, settings, a splash screen, translations and
installers, ready on day one. This guide is the same for people and for agents (`cimiento guide`).

## Install

Download `cimiento-0.1.0.zip` from [the release](https://github.com/vimagox/cimiento/releases/tag/v0.1.0), unzip it,
and put its `bin` folder on your PATH. `cimiento` runs on Java 8 or later; the apps it makes build on Java 17 or
later, with Gradle, which each app carries.

```sh
cimiento version
```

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

## Add a language

```sh
cimiento add language fr
```

The app's words in French: `messages_fr.properties` beside the English ones, every key with its English words under a
`# to translate` comment, and `fr` in `Messages.LANGUAGES`, so the settings page offers it and the tests check it.
Translate each key and take its comment away; `cimiento doctor` counts what is left. A tag is a language, or a language
and a region: `fr`, `pt-BR`. Run again, it adds only the keys English has gained since.

## Make the installers

```sh
cimiento package
```

The app's installers for this system, by its own build (`./gradlew :app:package`): `.dmg` on macOS, `.msi` on Windows,
`.deb` and `.rpm` on Linux; `--type` for another this system makes. It stops first when `doctor` finds what would make
them fail, as a version that starts with 0. With `--json`, Gradle's output goes to stderr and stdout is the list of
installers. Run again, Gradle finds them up to date. They are not signed: `docs/signing.md` in the app says how.

## For agents

```sh
cimiento mcp
```

The same commands as the tools of an MCP server on stdin and stdout: `guide`, `new_app`, `add_language`, `doctor` and
`package`, each with the command's options (`dry_run` for `--dry-run`). The guide is also the resource
`cimiento://guide`. A new app's `.mcp.json` starts it for agents that read that file.

## What an app holds

```
app/                  the app: Main, App, MainWindow, SettingsPage, Settings, Messages, Themes, Recording, Splash
components/           the app's own components, and its themes
workbench/            every component in its variants and themes, with Abanico: ./gradlew :workbench:run
brand/icon.png        the app's icon: every window, installer and system icon is made from it
buildSrc/             Java and JavaFX for every module; jlink and jpackage for the installers
docs/signing.md       how a person signs and notarizes the installers
gradle.properties     the app's name, id, vendor, version, modules and Java (17 or later)
AGENTS.md, CLAUDE.md  the rules for agents working on the app
.mcp.json             Cimiento's MCP server, for agents
```

## Work on it

- **Words** go in `messages.properties` and in every language beside it, never in code: `Messages.get(key, args...)`.
  A test fails when a language is missing a key; `cimiento add language <tag>` adds a language.
- **Settings** go through `Settings`: one file, `settings.properties`, in the system's place for an app's settings.
  The main window's place and size are remembered there.
- **Slow work at start** goes in `App.init`, which reports its progress to the splash screen.
- **Looks** go in `app.css`, with JavaFX's looked-up colours. Light and dark themes switch at once from the settings
  page; each is a stylesheet in `themes/` that sets those colours.
- **Components** come from [Ladrillo](https://vimagox.dev/ladrillo/), which follows the theme and writes its few words
  in the app's language. The app's own go in `components/`, each shown in its variants and themes on
  [Abanico](https://vimagox.dev/abanico/)'s workbench (`./gradlew :workbench:run`), where
  `./gradlew :workbench:abanicoCheck` checks every one. Ladrillo's components are there too, after the app's own, to look at before using one. A person can accept a whole
  component there once it looks right; the acceptance records their name from `-Papprover="Your Name"` (or
  `approver=Your Name` in `~/.gradle/gradle.properties`), else this computer's user name, which a public repository
  would publish.
- **Recordings**: [Huella](https://vimagox.dev/huella/) records what the person does as steps, on their machine. Its
  recording bar (Shortcut+Shift+R) and its control for local tools are settings, off until the person turns them on.
  A test can play a recorded `.huella` script in the main window.
- **Installers**: `cimiento package` (or `./gradlew :app:package`) makes the one for this system (`.dmg`, `.msi`, `.deb` and `.rpm`), with a
  Java runtime trimmed to the app's modules. They are not signed: `docs/signing.md` says how a person does it.

## Rules Cimiento keeps

- Every command can run twice: the second run changes nothing. `--dry-run` says what would change; `--json` is for
  agents.
- Releasing is a person's: Cimiento never creates, reads or moves a signing key, a certificate or a store account.
- A new app gets a neutral look and a placeholder icon, never Cimiento's brand.
