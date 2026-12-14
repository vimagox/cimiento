# Cimiento: the plan

Cimiento is the opinionated starting point for JavaFX apps. One command makes a repository with a working app, its own
component library and a workbench, with Abanico, Ladrillo and Huella wired together, and with the work that is not about
components already set up: themes, a splash screen, translations and installers. People and agents start from it, then
keep building.

The brand is the family's Sunset palette, Sora, Inter and JetBrains Mono; the logo is the stepped courses. The
files, and how to use them, are in `brand/`.

## Decided

- Repository `vimagox/cimiento` (public, MIT).
- Maven `co.vimagox.cimiento:cimiento`, package `co.vimagox.cimiento`.
- **Not a fourth library.** Abanico, Ladrillo and Huella each do one thing and stay small; Cimiento is the layer that
  wires them together and decides for the app. Nothing in the three libraries depends on Cimiento, and nothing from
  Cimiento moves into them.
- **A template first, the command line second.** `templates/app/` is a repository as a person (or an agent) starts it,
  built in CI on every change. The command line copies and fills parts of it; the template stays the one source of
  what a correct app looks like.
- **The command line calls the libraries' own tools**, never copies them: `abanico new` and `abanico promote` for
  components, Abanico's MCP server for agents, Huella's player for scripts.
- **Every command can run again**: it changes nothing when there is nothing to do, and says what it would change with
  `--dry-run`. Output as text, or JSON with `--json`, for agents.
- **Releasing is a person's.** Cimiento builds installers; it never creates, reads or moves a signing key, a
  certificate or a store account. Signing and notarizing are documented, not automated.
- **Generic only**: names and words are UI words, never one application's.
- **A new app is Java 17+** with OpenJFX: `jpackage` needs 14 or later. The command line and any library code stay
  Java 8.
- **Installers by default**: the system's own when a person runs `package`; CI builds the three.
- **The libraries come in when they are on Maven Central**, never as sources beside the template. Until then the
  template holds what does not need them: window and settings, the splash screen, the app's own words, installers.

## What a new app holds

```
my-app/
  app/                  the application: main window, settings, themes, splash, translations, Huella
  components/           the app's own component library, on Ladrillo
  workbench/            Abanico: Ladrillo's components and the app's own, every variant side by side
  buildSrc/             the Java and JavaFX setup, the same on every module
  gradle/libs.versions.toml   released versions of Abanico, Ladrillo and Huella
  .github/workflows/    build and test on every push; installers on Windows, macOS and Linux
  AGENTS.md, CLAUDE.md  rules for agents, the same words and rules as the family's
  .mcp.json             Abanico's MCP server, and Cimiento's
```

What it does on day one:

- **Themes.** Light, dark and high contrast, switched at runtime and remembered. A theme is a stylesheet of looked-up
  colours (Ladrillo's `-ladrillo-*` variables), so the app's components, Ladrillo's and the workbench follow it. Adding
  one is a file and a line.
- **Splash screen.** Shown while the app starts, with the app's icon, name and progress; off with one setting.
- **Translations.** The app's words in resource bundles, English and Spanish to begin with; Ladrillo's `Words` take the
  app's words first. A missing key is found by a test, not by a person.
- **Huella on by default.** The app records what a person does, locally and never sent anywhere; a bug report can
  carry the steps. The recording bar is off until a person turns it on. Passwords are never recorded (Huella's rule).
- **Window and settings.** Place, size and the last view remembered; settings in one place, with a page for them.
- **Installers.** One task builds the app's installer for the system it runs on (`jpackage`, with a trimmed runtime
  from `jlink`): `.msi` on Windows, `.dmg` on macOS, `.deb` and `.rpm` on Linux. CI builds the three.
- **Tests.** Headless (Monocle), a look test for the app's components, one Huella script that starts the app and
  walks its main window.

## The command line

```
cimiento new app <name>           a new repository from the template
cimiento new library <name>       a component library on its own (Abanico's library template)
cimiento add component <name>     a component in components/ and its variants in the workbench (abanico new)
cimiento add theme <name>         a theme stylesheet, listed in the app's theme menu and in the workbench
cimiento add language <tag>       resource bundles for a language, with the keys to translate
cimiento package                  the installer for this system
cimiento doctor                   what is missing or out of date: JDK, versions, keys, translations
cimiento guide                    the guide for people and agents, the same text
cimiento mcp                      the commands above as an MCP server
```

## Phases

Each phase ends with the template built and tested in CI on 17, 21 and 25 (the command line also on 8), and a note in
`design/`.

The order follows what is ready: until Abanico, Ladrillo and Huella are on Maven Central, the phases that do not need
them come first (0 without the libraries, 5, 2, the app's own part of 3); then 1, the rest of 3, and 4.

### 0. Set up

- This repository: README, brand, PLAN, AGENTS. Done.
- Gradle build as Abanico's and Huella's; CI. A `cimiento` module for the command line. Done.
- `templates/app/` as the first, hand-written app: one window, settings, its tests. Done. One component in
  `components/` (Done) and its workbench (with Abanico).
- `templates/try.sh`: builds the template as a new app gets it, with the libraries' released versions. Done.

### 1. Themes

- Light and dark in the template, chosen on the settings page, shown at once and remembered. Done in 0.1.0. High
  contrast, and a theme menu, next.
- The workbench shows each component in every theme.
- Tests: every theme loads without a CSS warning; text reaches 4.5:1 on its background in each.

### 2. Splash screen

- A splash window while the app starts, with progress the app reports; one setting to turn it off. Done.
- Tests: its progress, and its end when the main window comes. Done.

### 3. Translations

- Resource bundles, English and Spanish; the language in settings. Done.
- Ladrillo's `Words` read the app's first. Done.
- `cimiento add language`. Done.
- Tests: no missing key in any language; a window laid out in the longest language does not cut a label.

### 4. Huella by default

- Huella included in the app, recordings kept locally, the recording bar and the control for local tools each behind a
  setting. Done. A bug report with the steps, next.
- A Huella script in the template's tests, played in the main window. Done; walking the whole window comes with more
  of it to walk.

### 5. Installers

- `package` task: `jpackage` with a `jlink` runtime, the app icon from `brand/icon.png`. Done. `cimiento package`
  runs it. Done.
- CI builds the installer on Windows, macOS and Linux and keeps it as an artifact. Done.
- `docs/signing.md` in the template: how a person signs and notarizes; nothing of it automated. Done.

### 6. The command line

- `new app`, `doctor`, `guide`. Done: the template is inside the jar, so `new app` copies it as it is.
- `add language` and `package`. Done.
- `new library`, `add component` (with Abanico), `add theme` (with Ladrillo).
- Each command tested on a copy of the template: run twice, the second changes nothing. Done for `new app` and
  `add language`; CI makes an app with the command line, adds a language, builds it and makes its installers.

### 7. For agents

- `cimiento mcp`: the commands as tools, nothing but protocol on stdout (as Abanico's). Done.
- The guide as a resource, the same for people and agents; `AGENTS.md` in a new app points at it. Done.
- An end-to-end test: an empty folder to an app with a component, a theme and a language, by commands only.

## Waiting on

- Releases of Abanico, Ladrillo and Huella on Maven Central. Until then the template holds what does not need them; the
  command line ships only when it can name released versions.
- Huella's capture and replay (its phases 3 and 4) before phase 4 here.

## Later, maybe

- `cimiento upgrade`: move an app to newer versions of the libraries and the template, change by change.
- Auto-update for an installed app.
- More languages and themes in the template.
- A runtime library (`cimiento-kit`) for the pieces every app repeats (theme switching, splash, settings), once they
  have settled in the template. Until then they are code the app owns.

## Open

- **How the command line is installed**: a jar from Maven Central run with a small script, a Gradle plugin (as Abanico's
  tasks), or both.
- **Where Huella's recordings go** in a new app: a folder beside the settings, kept for a number of days, or only when a
  person starts one.
- **One brand or the app's own**: the template ships with a neutral look and a placeholder icon the app replaces, never
  with Cimiento's brand.
