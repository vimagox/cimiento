# Distribution

Status: next. The installers work today; getting them to people is a design to review.

An app is done for its users when they can install it, open it without a warning that scares them off, and hear about
the next version. Cimiento already builds the installers. This page is about the rest: where they go, in which forms,
for which computers, and what a person does to release one. Cimiento keeps its rule throughout: it never holds a
signing key, a certificate or a store account.

## What works today

- `./gradlew :app:package` and `cimiento package` make this system's installers: `.dmg`, `.msi`, `.deb` and `.rpm`,
  each with a Java runtime trimmed to the app (about 40 MB).
- The app's CI builds the three systems' installers and keeps them as the run's artifacts.
- `docs/signing.md` in the app says how a person signs and notarizes them.

## How open-source JavaFX apps reach people

What apps like JabRef, Cryptomator and Scene Builder do:

- **GitHub Releases** with an installer for each system, and often a portable zip. This is where nearly all of them
  start, and where the other channels point.
- **Linux** users expect an AppImage or a Flatpak more and more, beside `.deb` and `.rpm`.
- **Package managers** take a small file that points at the release: a Homebrew cask, a winget manifest, a Scoop
  bucket entry, an AUR package.
- **No updates from jpackage.** An app that updates itself uses a library (update4j) or a commercial packager that is
  free for open source (Conveyor, install4j).

## What signing changes

An installer that is not signed still works, but each system warns, and the warnings are getting harder to get past:

- **macOS** blocks an app that is not notarized. Since macOS 15 the person can no longer Control-click to open it, and
  has to allow it in System Settings, Privacy & Security. Notarizing needs Apple's developer account ($99 a year).
- **Homebrew** has deprecated casks that fail macOS's Gatekeeper checks, and set September 2026 to disable them: an
  app that is not notarized cannot be in Homebrew's main list of casks.
- **Windows** shows SmartScreen's warning for an installer that is not signed, or is signed but not yet known. The
  SignPath Foundation signs open-source projects for free. Its certificate names the Foundation as the publisher, the
  build must run in CI from the public repository, and every maintainer must use two-factor sign-in.
- **Linux** installs packages that are not signed when a person opens the file. Signing matters for a package
  repository, not for a download.

So an app that wants Mac users needs a person with an Apple developer account, and an app that wants Windows users to
trust it needs a signature. Cimiento makes both as easy to do by hand as it can, and does neither itself.

## What a new app gets

### A release on a tag

A person releases by pushing a tag that matches the version in `gradle.properties` (`v1.2.0` for `version=1.2.0`).
The app's `release` workflow then:

1. Checks the tag against the version, and stops when they differ.
2. Builds the installers on each system, and the portable forms below.
3. Writes `SHA256SUMS`, the checksum of each file.
4. Makes a **draft** GitHub Release with every file attached and the commits since the last tag as its notes.

The person reads the draft, signs what they sign (below), replaces those files, and publishes it. Nothing reaches users
until a person presses Publish.

### More than installers

- **A portable zip** for each system: the app and its runtime in a folder, run without installing. jpackage makes the
  folder already (the app image); the build zips it.
- **An AppImage** for Linux: the same app image, wrapped by `appimagetool` into one file that runs on most
  distributions.
- **For Intel Macs**, a second `.dmg`. The `.dmg` built today is for Apple silicon only, because jpackage builds for
  the computer it runs on. GitHub's `macos-15-intel` runner builds the Intel one, for as long as GitHub offers it.

### Package managers, written down

`docs/releasing.md` in the app, beside `docs/signing.md`, says how a person lists the app in each, with the file to
fill in: a winget manifest (a pull request to `microsoft/winget-pkgs`), a Scoop bucket of the app's own (the
portable zip), and a Homebrew cask, once the app is notarized. None of it is automated: each listing is in the
person's name.

### Signing, step by step

`docs/signing.md` grows a page for each way to sign, each done by a person: Apple's notarizing on a Mac with
the person's own account, and SignPath for Windows.

## What Cimiento's commands do with it

- `cimiento doctor` warns when the version ends in `-SNAPSHOT`, and when the last tag does not match the version.
- `cimiento package --type zip` and `--type appimage` make the portable forms on a person's computer, as the workflow
  does.

## Not part of it

App stores (Mac App Store, Microsoft Store, Snap Store), updates, and installing Cimiento's own command line, which
comes as a zip on its GitHub Release ([the plan](../PLAN.md#decided)); Homebrew, JBang and a Gradle plugin are not
available yet.

## Open questions

- **SignPath in CI.** SignPath signs in the project's CI with a key it holds, after a person approves each request in
  its web page. The project never holds the key, and a person still decides. Does that keep "releasing is a person's",
  so the template's workflow can have the step, off until a person sets it up? *Leaning:* yes, off by default and
  documented.
- **Build provenance.** GitHub can attest that each file was built by the workflow from a commit
  (`actions/attest-build-provenance`), with no key the project holds. Worth adding to every release? *Leaning:* yes.
- **Updates.** jpackage has none. The least would be a check on start that a newer release exists, with a link. That
  means asking GitHub over the network, which an app should do only with the person's say-so. *Leaning:* off by
  default, a setting, and a notice rather than an updater.
- **Flatpak.** Flathub builds each app from source in its own builder, which means listing every file Gradle
  downloads. Worth it, or AppImage alone for Linux?
- **Linux and Windows on ARM.** GitHub has ARM runners for Linux and Windows. Build for them now, or when someone asks?
