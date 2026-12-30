# AGENTS.md

Cimiento makes JavaFX apps that start with Abanico, Ladrillo and Huella wired together, plus themes, a splash screen,
translations and installers. Read `PLAN.md` (what it is and what comes when) before writing code.

## Rules

- The template (`templates/app/`) is the one source of what a correct app looks like. The command line copies and fills
  parts of it; a change to one is a change to the other, and CI builds the template on every change.
- The command line calls Abanico's, Ladrillo's and Huella's own tools; it never copies their code. Nothing goes into those
  libraries for Cimiento's sake.
- Every command can run twice: the second run changes nothing. `--dry-run` says what would change; `--json` is for agents.
- Releasing is a person's: never create, read or move a signing key, a certificate, Central credentials or a store account.
  Signing and notarizing are documented, not automated.
- Generic only: names and words are UI words, never one application's. A new app gets a neutral look and a placeholder
  icon, never Cimiento's brand.
- Java 8 source in the command line and any library code (no `var`, records, text blocks, `List.of`, switch expressions);
  no JavaFX internals (`com.sun.*`).
- Words: Cimiento (capital C in prose; the logo is lowercase), app, component, variant, workbench, theme, translation,
  installer, recording, step.
- Brand: the files in `brand/` are copied from the brand book; never redraw or edit them.
- `site/` is vimagox.dev/cimiento, published by CI from `main` with the favicon and logos from `brand/`: its landing
  page, and the Markdown pages `site/docs.txt` lists (`./gradlew :cimiento-site:site`).
- Designs are written in `design/` before they are built, with a `Status:` line after the title (works, next,
  planned, idea); decisions, with why and what was turned down, in `design/decisions.md`. Only what works is written
  as instructions.
- Commits: one line with the general idea, no trailers, the GitHub no-reply email in this repository's git config.
- LF line endings.
