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

## The family

- **Abanico** is the workbench: every variant of a component, side by side.
- **Ladrillo** is the building blocks: generic components for JavaFX apps.
- **Cimiento** is the foundation: an app that wires them together, ready to build on.
- **Huella** is the replay button: what a person did in the app, step by step.

## Install

Cimiento 0.1.0 is a command line that runs on Java 8 or later. Download `cimiento-0.1.0.zip` from the
[release](https://github.com/vimagox/cimiento/releases/tag/v0.1.0), unzip it, and put its `bin` folder on your PATH.
The apps it makes build on Java 17 or later. Then:

```sh
cimiento new app "Field Notes" --id com.acme.notes --vendor "Acme"
cd field-notes
./gradlew :app:run
```

[The guide](https://vimagox.co/cimiento/docs/guide.html) has the rest, and [`PLAN.md`](PLAN.md) says what comes
next. The jar is also on Maven Central as `co.vimagox.cimiento:cimiento`.

## License

MIT. See [`LICENSE`](LICENSE).
