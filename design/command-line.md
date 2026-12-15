# The command line

Status: works. `new library`, `add component` and `add theme` are not in 0.1.0; they come in a later version.

`cimiento` is one jar, Java 8 bytecode, with no dependency. It is installed from `cimiento-0.1.0.zip` on
[the GitHub Release](https://github.com/vimagox/cimiento/releases/tag/v0.1.0); from this repository,
`./gradlew :cimiento:installDist` makes `cimiento/build/install/cimiento/bin/cimiento`.

- **The template is inside the jar.** The `template` task copies `templates/app/` into the resources with `index.txt`
  listing its files, so `new app` makes exactly what CI builds and tests. It is plain file code, and a name that
  starts with a dot is stored with `_` before it: Gradle's default excludes leave `.gitignore` and `.gitattributes`
  out of every copy, and changing them in the settings leaks into every build the shared daemon runs afterwards.
- **`new app <name>`** fills in the template's names: `My App` (the name), `my-app` (the folder and the Gradle
  project), `com.example.app` (the id and the package, folders included) and the vendor. In `.properties` files the
  name is escaped (`é`): Gradle reads `gradle.properties` as ISO 8859-1. Without `--id` the id is
  `com.example.<name>`, which `doctor` points out. Names that would break a file name or a Java string are refused.
- **Run twice, nothing changes.** Each file is compared with what would be written: the same is `unchanged`, missing is
  `create`, different is `conflict`. One conflict and nothing is written, so a folder is never left half made.
- **`doctor`** only reads. JAVA_HOME (Gradle needs 17+, the installers need `jpackage`), the tools for this system's
  installers (WiX 3, `dpkg-deb` and `fakeroot`, `rpmbuild`), and in an app: its names, version, Java, icon, and every
  translation key by key, against `Messages.LANGUAGES`. A problem is exit code 1; a warning is not.
- **`add language <tag>`** writes `messages_<tag>.properties` with every English key under a `# to translate` comment,
  in English's order, and adds the tag to `Messages.LANGUAGES` (the one line of Java it edits, found by its pattern).
  English words, not empty ones: the app still builds and runs, and `doctor` warns with the count. Run on a language
  that is there, it appends the keys English has gained. Tags are `ll` or `ll-RR`: the bundle suffix is then plain
  (`pt_BR`), and the installers' runtime keeps the language's formats from the file names.
- **`package`** runs the app's own `gradlew :app:package`, so the build stays the one place that knows how; it stops
  first on doctor's problems in the app's names, version and icon. Gradle's output goes to stdout, or to stderr with
  `--json`. The installers are listed from `app/build/installer/<type>/`.
- **`guide`** is `guide.md` from the jar: the same text for people and, with `--json`, for agents.
- **`mcp`** is the commands as the tools of an MCP server: a JSON-RPC message a line on stdin and stdout, as
  Abanico's. Each tool (`guide`, `new_app`, `add_language`, `doctor`, `package`) runs the command of the same name with
  `--json` in the same process, its stdout and stderr caught, so stdout carries nothing but the protocol. A tool's
  arguments are the command's options (`dry_run` for `--dry-run`); one it does not take is refused. A command that
  fails is the tool's error with the end of what it said (Gradle's last lines for `package`); a `doctor` that finds
  problems is not. The guide is also the resource `cimiento://guide`. A new app's `.mcp.json` names the server as
  `cimiento mcp`, so it needs `cimiento` on the PATH. There is no tool to sign, and none to publish.
- **Exit codes**: 0 done, 1 a problem found, 2 a wrong command line, 3 a failure. `--json` on every command writes one
  object with `command` and `ok`.
