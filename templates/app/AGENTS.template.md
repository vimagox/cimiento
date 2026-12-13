# AGENTS.md

Guidance for AI agents (and people) working on this app.

## Layout

```
app/          the app. Main (starts it, with the splash screen or not), App (init, start, stop), MainWindow,
              SettingsPage, Settings (settings.properties), Messages (the words), Splash, Icons, AppInfo.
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
  colour in code.
- **Icons come from `brand/icon.png`**: never add an icon file of another size or format by hand.
- **Releasing is a person's.** Never create, read or move a signing key, a certificate or a store account; signing is
  described in `docs/signing.md`, not automated.
- Tests are headless (Monocle): no test may need a screen.
- LF line endings.
