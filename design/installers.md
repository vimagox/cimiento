# Installers

Status: works. Not signed: signing is documented, for a person to do.

`./gradlew :app:package` builds the installers for the system it runs on, from the JDK of `-Pjdk`; CI builds them on
Windows, macOS and Linux and keeps them. No plugin: two `Exec` tasks in `buildSrc/app-installer`.

- **Runtime.** `jlink` links the modules in `app.modules` (`javafx.controls` by default) from OpenJFX's Maven jars, plus
  `jdk.localedata` for the app's languages only (from its `messages_<tag>.properties`). About 56 MB on macOS.
- **JavaFX's native libraries** are copied from the jars into the runtime's `lib/` (`bin/` on Windows), where JavaFX
  looks first. Otherwise it unpacks them into `~/.openjfx/cache` on first start: unsigned files outside the app, which
  notarization cannot cover.
- **The app** stays on the class path (`--input`: its jar and the jars it needs, without JavaFX's), so libraries without a
  `module-info` (Abanico, Ladrillo and Huella are Java 8) need nothing special. JavaFX is a named module in the runtime,
  so there is no "unsupported configuration" warning; `run` does the same with `--module-path`.
- **Version**: one to three numbers, the first not 0 (macOS's rule); a `-SNAPSHOT` qualifier is left out. A new app
  starts at 1.0.0.
- **Windows upgrades**: the upgrade UUID is made from `app.id`, so it stays the same across versions and differs between
  apps without a property to keep. An `.msi` needs WiX 3 with Java 21 (`windows-2022` in CI).
- **By default**, the system's own: `.dmg`, `.msi`, `.deb` and `.rpm` (`rpmbuild` needed); `-Pinstaller.types=` for others.
- **Icons**: `appIcons` makes the window icons (16 to 256 px) and the installers' (`.icns`, `.ico`, a 512 px `.png`) from
  `brand/icon.png`, with no tool but Java's.
- **Signing** is a person's: `docs/signing.md` in the template says how, and nothing in the build reads a key.
