<picture>
  <source media="(prefers-color-scheme: dark)" srcset="brand/cimiento-logo-reversed.svg">
  <img src="brand/cimiento-logo.svg" alt="Cimiento" width="280">
</picture>

**The foundation for your JavaFX app.**<br>
**Start on solid ground, keep building.**

Cimiento is the opinionated starting point for JavaFX apps. It wires Abanico, Ladrillo and Huella together and sets up the
work that isn't about components at all: themes, a splash screen, translations and installers. You start from a working
app, then keep building on it.

*Cimiento* is Spanish for "foundation": the first part of a building, the part that stays, and the part everything else
stands on.

## Quick start

You need Java 8 or later for the command line, and Java 17 or later for the app it makes; without Java 21, the
app's first build downloads it. In a terminal:

```sh
curl -LO https://github.com/vimagox/cimiento/releases/download/v0.1.0/cimiento-0.1.0.zip
unzip cimiento-0.1.0.zip
export PATH="$PWD/cimiento-0.1.0/bin:$PATH"
cimiento new app "Field Notes"
cd field-notes
./gradlew :app:run
```

The first run downloads Gradle and the app's libraries, then a splash screen shows and the main window opens. Try
File > Settings for the language and the light and dark themes, then `./gradlew :workbench:run` for the app's
components in their variants. [The guide](https://vimagox.dev/cimiento/docs/guide.html) is the next step.

With an agent: in the new app's folder, say this to your coding agent.

```text
Read AGENTS.md, then use Cimiento to add French to this app and translate every key it marks. Run ./gradlew build so the tests check it.
```

## The family

- **Abanico** is the workbench: every variant of a component, side by side.
- **Ladrillo** is the building blocks: generic components for JavaFX apps.
- **Cimiento** is the foundation: an app that wires them together, ready to build on.
- **Huella** is the replay button: what a person did in the app, step by step.

## Install

The quick start puts `bin` on the PATH for one terminal; add the folder to your PATH for good. Give a new app your own
id and vendor with `--id com.acme.notes --vendor "Acme"`; without them it gets `com.example.<name>`. The
[release](https://github.com/vimagox/cimiento/releases/tag/v0.1.0) has the zip, the jar is also on Maven Central as
`co.vimagox.cimiento:cimiento`, and [`PLAN.md`](PLAN.md) says what comes next.

## License

MIT. See [`LICENSE`](LICENSE).
