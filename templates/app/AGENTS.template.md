# AGENTS.md

Guidance for AI agents (and people) working on this app.

## Layout

```
app/          the app. Main (starts it, with the splash screen or not), App (init, start, stop), MainWindow,
              SettingsPage, Settings (settings.properties), Messages (the words), Themes (themes/*.css),
              Recording (Huella), Splash, Icons, AppInfo.
components/   the app's own components (EmptyState is the example), and themes/light.css, themes/dark.css.
workbench/    each component's variants (EmptyStateVariants, listed in META-INF/services), shown and checked with
              Abanico: Workbench (its main), WorkbenchChecksTest.
brand/        icon.png: the one source of the app's icons; the build makes the rest.
buildSrc/     app-java: Java (-Pjdk, 17 or later) and OpenJFX, headless tests (Monocle).
              app-installer: appIcons, appRuntime (jlink), appImage and package (jpackage).
docs/         signing.md.
```

## Build and test

```sh
./gradlew build                 # compile and test, headless
./gradlew :app:run              # the app
./gradlew :app:package          # the installer for this system
./gradlew :workbench:run        # the components in their variants and themes
./gradlew :workbench:abanicoCheck   # every variant builds and keeps the accessibility rules
```

## Cimiento

The app was made with Cimiento. `cimiento guide` says how to work on it; `cimiento doctor` checks it, and
`cimiento add language <tag>` adds a language. The same commands are the tools of Cimiento's MCP server
(`.mcp.json`), with the guide as a resource.

## Rules

- **Words go in the bundles**, never in code: a key in `messages.properties` and the same key in every other language
  (`MessagesTest` fails otherwise). Code reads them with `Messages.get(key, args...)`. A new language comes from
  `cimiento add language <tag>`; a key marked `# to translate` still has the English words.
- **Settings go through `Settings`**, one key per setting, named in the class that owns it. Read them once at start;
  save on change and when the app stops.
- **Slow work at start goes in `App.init`**, off the JavaFX thread, reporting its progress with
  `notifyPreloader(new ProgressNotification(...))`; never in `start`.
- **Looks go in `app.css`**, with JavaFX's looked-up colours (`-fx-base`, `-fx-accent`, `-fx-mid-text-color`), never a
  colour in code. A theme (`themes/light.css`, `themes/dark.css`) sets those colours and nothing else; a new one is a
  file there and a name in `Themes.THEMES`, with its words (`settings.theme.<name>`).
- **A component of the app's own goes in `components/`**, with its variants in `workbench/` beside
  `EmptyStateVariants` (and a line in `META-INF/services`), before any window uses it. `./gradlew :workbench:abanicoGuide`
  says how to build one with Abanico. Ladrillo's components show in the workbench too, after the app's own.
- **Accepting a component is a person's**, in the workbench. It records the name in `-Papprover`, else the computer's
  user name: never set one for a person.
- **Components come from [Ladrillo](https://vimagox.dev/ladrillo/)** before a control of the app's own: fields with a
  typed value and checks, search, overlays, notices. They follow the theme. Their few words (a check's message, a
  prompt) come from Ladrillo in the app's language; a key of Ladrillo's in `messages.properties` beats its own.
- **Huella records what the person does**, on this machine only. Its recording bar (Shortcut+Shift+R) and its control
  for local tools are each behind a setting, off until the person turns them on: never turn them on in code. Give a
  control the person uses an id (`setId("save")`), so a recorded step names it in a way that survives new words and
  layouts. Tests can play a `.huella` script in the main window (`RecordingTest`).
- **Icons come from `brand/icon.png`**: never add an icon file of another size or format by hand.
- **Releasing is a person's.** Never create, read or move a signing key, a certificate or a store account; signing is
  described in `docs/signing.md`, not automated.
- Tests are headless (Monocle): no test may need a screen.
- LF line endings.
