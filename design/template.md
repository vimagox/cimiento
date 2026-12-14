# The template

Status: works.

`templates/app/` is a Java 17+ app on OpenJFX (21 on Java 17 to 22, 25 on 23 and later), with the libraries at
versions released on Maven Central, never sources beside it.

- **Ladrillo.** Its components, which follow the app's theme. `Messages.shareWithLadrillo()` sets Ladrillo's `Words` to
  the app's language and gives them the app's bundle first, so a key of Ladrillo's in `messages.properties` beats its
  own. The settings page chooses the theme with Ladrillo's segmented control.
- **Themes.** `themes/light.css` (Modena as it is) and `themes/dark.css` set Modena's looked-up colours and nothing
  else, so the app's components and Ladrillo's follow. The theme is a setting, shown at once in every window, the
  splash screen included. Ladrillo ships no themes of its own; its `ladrillo.css` is its brand's palette, which an app
  does not take.
- **Huella.** `Recording` puts the recording bar on Shortcut+Shift+R and opens the control for local tools
  (`huella-control`), each behind a setting that is off until the person turns it on, from the settings page. Nothing
  leaves the machine; a recording is saved where the person chooses. `RecordingTest` plays a `.huella` script in the
  main window.
- **Abanico.** `components/` holds the app's own components (`EmptyState`, which the main window uses, is the example)
  and the themes' stylesheets. `workbench/` shows each in its variants and in each theme (`Abanico.theme`), and
  `WorkbenchChecksTest` checks every variant without pictures: a person looks at them in the workbench. Ladrillo's
  variants (`ladrillo-variants`) show after the app's own, unchecked. `:workbench:run` passes `-Papprover` on as the
  name an acceptance records.
- `Settings`: one `settings.properties` in the system's place for an app's settings (`~/Library/Application Support/<name>`,
  `%APPDATA%\<name>`, `$XDG_CONFIG_HOME/<name-in-lowercase>`), or `app.home`. Written to a new file, then moved over the
  old one. The main window's place and size, the language, the theme, the splash screen and Huella's two switches.
- `Messages`: the app's words in `messages*.properties`, English as the base bundle with no fallback to the system's
  language. Ladrillo's `Words` read these first.
- `Splash`: a JavaFX `Preloader`, set with the `javafx.preloader` property by `Main` unless the settings turn it off.
  `App.init` reports progress; no minimum time, so an app that starts fast shows it only briefly.
- `brand/icon.png` is the only icon file: a neutral placeholder (a window on slate), never Cimiento's brand.
- Tests are headless (Monocle): the words in every language, Ladrillo's words in the app's language, the settings, the
  themes, the main window remembering its place, the splash screen's progress and its end.

`templates/try.sh` copies the template as a new app gets it (agent files under their own names) and builds the copy.
