# Decisions

What has been decided, why, and what was turned down, newest first. A decision changes here first, then in the code.
What is still open is at the end of [the plan](../PLAN.md#open).

## 0.1.0: the libraries wired in, at the least that proves them

*2026-12-14.* The first version is built on Abanico 0.2.0, Ladrillo 0.1.0 and Huella 0.1.0 from Maven Central, with
each wired in at the least that shows it works with the others: Ladrillo's components and `Words` with the app's own
light and dark themes, Huella's recording bar and control behind settings, and the app's own components on Abanico's
workbench. It is the command line's jar on Maven Central, `co.vimagox.cimiento:cimiento:0.1.0`, and its zip on a
GitHub release.

- **Why:** a sound first version sooner, which the next ones build on.
- **Turned down for 0.1.0:** `new library`, `add component` and `add theme`, high contrast, a bug report with the
  steps; Homebrew and other ways to install. They come next.

## The site shows what works and what is a design

*2026-12-14.* Every page on vimagox.dev/cimiento says its status: **works** (built, tested in CI, written as
instructions), **next** (being designed now), **planned** (decided, not started) or **idea**. Designs are written
here before they are built, so they can be read and argued about as pages.

- **Why:** a page that says "you run this, you get that" shows a weak decision sooner than code does, and reviewing
  prose is quicker than reviewing a diff.
- **Turned down:** describing planned features as if they worked ("fake it until we make it"): a reader who runs a
  command that does not exist stops trusting the rest of the site.

## Agents get the same commands, as an MCP server

*2026-12-13.* `cimiento mcp` offers each command as a tool that runs it with `--json`; the guide is a tool and a
resource. Nothing but the protocol goes to stdout. There is no tool to sign or to publish.

- **Why:** one set of commands to keep right, and an agent sees what a person sees.
- **Turned down:** tools of their own for agents, which would drift from the commands.

## Every command can run twice

*2026-12-13.* The second run changes nothing. `--dry-run` says what would change; `--json` writes one object for
agents. `new app` writes nothing when one file in the folder differs.

- **Why:** people and agents retry. A command that is safe to repeat needs no "did it work?" question first.

## Releasing is a person's

*2026-12-13.* Cimiento builds installers and never creates, reads or moves a signing key, a certificate, Central
credentials or a store account. Signing and notarizing are described in the app's `docs/signing.md`, not automated.

- **Why:** keys and accounts belong to the person who answers for the release, and a tool that holds them is a tool
  that can leak them.
- **Turned down:** signing in CI with secrets the template sets up.

## Installers: the system's own, from the app's own build

*2026-12-13.* `./gradlew :app:package` makes the installers of the system it runs on: `.dmg`, `.msi`, `.deb` and
`.rpm`, with `jpackage` and a runtime from `jlink`. CI builds all three systems'. `cimiento package` runs that same
task. JavaFX's native libraries go inside the runtime.

- **Why:** the build is where people look when something fails, and the installer then holds every file it runs, so
  notarizing can cover them all.
- **Turned down:** a Gradle plugin for `jlink` and `jpackage`, one more thing to keep up; leaving JavaFX to unpack its
  native libraries into the user's home folder.

## A new app is Java 17+; the command line is Java 8

*2026-12-13.* Apps use OpenJFX from Maven (21 on Java 17 to 22, 25 on 23 and later). The command line, like
Abanico, Ladrillo and Huella, is Java 8 bytecode.

- **Why:** `jpackage` needs Java 14 or later and current OpenJFX needs 17; the command line runs wherever the
  libraries run.
- **Turned down:** Java 8 apps, which would have no `jpackage` and no OpenJFX from Maven.

## The libraries come from Maven Central

*2026-12-13.* A new app uses the released versions of Abanico, Ladrillo and Huella from Maven Central, never their
sources: Abanico 0.2.0, Ladrillo 0.1.0 and Huella 0.1.0.

- **Why:** an app made today must build tomorrow without sources beside it.
- **Turned down:** included builds of the libraries' sources inside the template.

## A neutral look, never Cimiento's brand

*2026-12-13.* A new app gets a slate placeholder icon and plain names (`My App`, `com.example.app`, `Example`), which
`cimiento doctor` points out until they are replaced. Words are UI words, never one application's.

- **Why:** the app is the person's, from the first commit.

## The command line calls the libraries' tools

*2026-12-13.* It runs Abanico's, Ladrillo's and Huella's own commands and never copies their code; nothing goes into
those libraries for Cimiento's sake.

- **Why:** each library stays the one place that knows how it works.

## A template first, the command line second

*2026-12-13.* `templates/app/` is an app as a person starts it, built and tested in CI on every change. The command
line carries it inside its jar and fills in the names; it never generates code the template does not hold.

- **Why:** one source of what a correct app looks like, and CI proves it builds.
- **Turned down:** generating an app from code templates scattered through the command line.

## Not a fourth library

*2026-12-13.* Abanico, Ladrillo and Huella each do one thing. Cimiento is the layer that wires them together and
decides for the app; nothing in the libraries depends on it.

- **Why:** small libraries stay easy to adopt one at a time.
