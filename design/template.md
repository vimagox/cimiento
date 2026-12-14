# The template, before the libraries

Status: works.

`templates/app/` is a Java 17+ app on OpenJFX (21 on Java 17 to 22, 25 on 23 and later). It does not use Abanico,
Ladrillo or Huella yet: they come in when they are on Maven Central, so the template never depends on sources beside it.
Until then it holds what does not need them.

- `app/` only. `components/` (on Ladrillo) and `workbench/` (Abanico) come with the libraries.
- `Settings`: one `settings.properties` in the system's place for an app's settings (`~/Library/Application Support/<name>`,
  `%APPDATA%\<name>`, `$XDG_CONFIG_HOME/<name-in-lowercase>`), or `app.home`. Written to a new file, then moved over the
  old one. The main window's place and size, the language and the splash screen.
- `Messages`: the app's words in `messages*.properties`, English as the base bundle with no fallback to the system's
  language. When Ladrillo's `Words` arrive, they read these first.
- `Splash`: a JavaFX `Preloader`, set with the `javafx.preloader` property by `Main` unless the settings turn it off.
  `App.init` reports progress; no minimum time, so an app that starts fast shows it only briefly.
- The look is Modena with the template's `app.css`: neutral, and replaced by the themes (phase 1) with Ladrillo.
- `brand/icon.png` is the only icon file: a neutral placeholder (a window on slate), never Cimiento's brand.
- Tests are headless (Monocle): the words in every language, the settings, the main window remembering its place, the
  splash screen's progress and its end.

`templates/try.sh` copies the template as a new app gets it (agent files under their own names) and builds the copy.
