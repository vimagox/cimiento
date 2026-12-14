# Agents

Status: next. `--json` and `cimiento mcp` work today; the rest is a design to review.

An agent that makes an app with Cimiento spends two things: time, mostly waiting for Gradle, and tokens, mostly
reading. It goes quickest when it decides once, reads only what it needs, and learns from each answer what to do next
without opening more files. This page is about getting it there.

## What works today

- Every command takes `--json` and writes one object with `command` and `ok`.
- `cimiento mcp` offers the commands as the tools of an MCP server: `guide`, `new_app`, `add_language`, `doctor`,
  `package`. The guide is also the resource `cimiento://guide`.
- A new app has `AGENTS.md` (its layout, how to build, its rules) and `.mcp.json`, which starts Cimiento's server.
- Every command can run twice, and `dry_run` says what would change, so an agent can retry without checking first.

## What it costs today

Measured on a new app, in bytes (about four to a token):

| Answer | Bytes | What is in it |
|---|---|---|
| `tools/list` | 3,300 | The five tools' descriptions and arguments: paid in every session |
| `guide` | 4,500 | The whole guide, whatever the question |
| `new_app` | 2,900 | All 60 files, each with its action |
| `doctor` | 600 | Every check, the ones that pass included |
| `add_language` | 450 | The two files it changed |

Building is about two seconds when Gradle is warm, so time goes mostly to the first build of an app (Gradle, the JDK and
JavaFX downloaded) and to round trips. The output of a failed build is short (about 1,700 bytes), but the part that
matters is missing: a failed test says `ComparisonFailure at MessagesTest.java:35`, without what was expected and what
came, and points at an HTML report. An agent then opens report files to find out.

## Smaller answers

- **`new_app` answers with counts**: `{"created": 60}`, and the conflicts by name when there are any. The list of
  files only when asked (`files: true`). A person's text output stays as it is.
- **`doctor` answers with what is not ok**, and the number that are. Every problem and warning carries a `fix`: the
  command to run, or the file and line to change (such as `add "fr" to LANGUAGES in Messages.java:18`).
- **The guide by topic.** `guide` with no topic gives a short table of contents; `guide topic: "languages"` gives one
  section. Each section is also a resource (`cimiento://guide/languages`). People keep `cimiento guide` and get the
  whole text, from the same file.
- **A budget, tested.** A test in the command line fails when `tools/list` passes 3,000 bytes or a tool's usual
  answer passes 1,000, so answers do not grow back unnoticed.

## Decide once

`new_app` takes everything an agent knows at the start: name, id, vendor, languages (`["fr", "pt-BR"]`) and, when
they come, the document extension and the window shape. One call makes the app as asked, rather than one call for the
app and one for each language.

## Check without reading Gradle

A `check` command and tool runs the app's build and tests, then answers with the failures alone, read from the
compiler's messages and the test reports. For example:

```json
{"command": "check", "ok": false, "seconds": 4,
 "failures": [{"kind": "test", "test": "MessagesTest.everyKeyIsInEveryLanguage",
   "file": "app/src/test/java/com/acme/notes/MessagesTest.java", "line": 35,
   "message": "fr is missing menu.file.recent", "expected": "...", "actual": "..."}]}
```

A compile error is `kind: "compile"` with its file, line and message. Gradle's own output goes to stderr for a
person, or into the answer only when Gradle itself fails (a download, a broken build file). Gradle's daemon stays warm
between calls.

## See the window

An agent that changes the UI cannot see it today. A `look` tool shows the app's main window, or one of its pages or
dialogs, as a picture, made headless as the tests are (Monocle), at a size, in a language:

- `look` with no arguments: the main window at its starting size, in English.
- `look page: "settings", language: "es", width: 800`.

The picture comes back as an image in the tool's answer. The app's build has a `look` task that does it, so a person
gets the same with `./gradlew :app:look`. Seeing a language beside English shows a label cut short, before the test
for it exists.

## Generators for the usual additions

Each of these writes what the template shows for it, in every place it goes, with its test:

- `add setting <key>`: the key in `Settings`, a control on the settings page, its words in every language.
- `add page <name>`: a page reached from the main window, its words, and a test that opens it.
- `add dialog <name>`: a dialog with OK and Cancel, its words, and a test.
- `add menu item <menu> <name>`: the item, its shortcut, its words, and the action's stub.

Writing these by hand takes an agent several files and several tries; a generator takes one call. The template holds
one example of each, so what a generator writes is what CI builds.

## A map in AGENTS.md

A new app's `AGENTS.md` gets a short table, "to add this, change that", so an agent goes to the right file instead of
searching:

| To add | Change |
|---|---|
| A word | `messages.properties` and every language beside it, or `cimiento add …` |
| A setting | `cimiento add setting`, or `Settings` and `SettingsPage` |
| Slow work at start | `App.init` |
| A colour | `app.css`, with JavaFX's looked-up colours |

## Measuring it

Phase 7's end-to-end test grows into a measure: an agent gets one request ("an app called Field Notes, in French and
Spanish, with a setting for the font size") and starts from an empty folder. The test counts the calls, the bytes
read and the minutes, and keeps them, so each change on this page shows what it saved.

## Open questions

- **Which first?** *Leaning:* `check` and smaller answers first (small, and every session gains), then `look`, then the
  generators, which wait for the template to show an example of each.
- **Does `look` start the whole app?** Starting it runs `App.init` and the splash screen, which is real but slow.
  Building the window alone is quicker, but skips what `init` sets up.
- **Pictures in answers.** MCP's image content is read by Claude Code and most agents, but not all. Should `look` also
  write the file and give its path?
- **`check` for people too?** A short summary of failures helps a person as much as an agent. Or does a person keep
  `./gradlew build` and its report?
- **Which generators.** Setting, page, dialog and menu item are the usual ones. Is one missing, or one not worth it?
