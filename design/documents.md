# Documents

Status: next. A design to review: nothing here is built yet.

Most desktop apps open and save something: a drawing, a set of notes, a project. Each one needs the same plumbing, and
most get part of it wrong: an unsaved change lost on Quit, a file half written when the disk fills, a double-click on
a file that starts a second copy of the app. A new app should start with that plumbing working and tested, so it only
has to say what its documents hold.

A **document** is what the app opens and saves: one file, or a folder that the app treats as one (a project). The
app's own words can call it what they like; the code and this page call it a document.

## What a person gets

- **File menu:** New, Open…, Open Recent (the last ten, and Clear Menu), Close, Save, Save As…, Revert to Saved. The
  usual shortcuts on each system.
- **The title** is the document's name and the app's: `Trip.notes — Field Notes`. An unsaved change shows as
  `Edited` after the name on macOS and as a `*` before it on Windows and Linux, as each system does.
- **Unsaved changes are never lost without a question.** Closing the window, quitting, or opening another document
  in its place asks: Save, Don't Save, Cancel. Quitting with several edited documents asks for each.
- **Saving is safe.** The new file is written beside the old one, then moved over it in one step, so a failed save
  leaves the old file as it was. A folder document is written the same way, file by file.
- **Recovery.** While a document has unsaved changes, a copy is written every 30 seconds to the app's recovery folder,
  beside its settings. After a crash, the next start offers to bring each one back. Saving or discarding deletes it.
- **Open from the system.** Double-clicking a document opens it in the app, which is started if it is not running.
  The installers register the app's file type, with its icon, on each system.
- **One app at a time.** Opening a document while the app runs sends it to the running app instead of starting a
  second one.

## What the app writes

The app describes its documents and how to read and write one; the template does the rest.

```java
final class NotesType implements DocumentType<Notes> {
    public boolean isFolder() { return false; }
    public Notes create() { return new Notes(); }
    public Notes read(Path file) throws IOException { ... }
    // file is always a new file beside the old one, never the old one
    public void write(Notes notes, Path file) throws IOException { ... }
}
```

`gradle.properties` names the extension and the icon, in one place: the build puts the extension in `app.properties`
for the app, as it does the name and id, and in the installers' file types.

```properties
app.document.extension=notes
app.document.icon=brand/document.png
```

The type's name (`Field Notes document`) is a key in the app's words, `document.type`, so the Open and Save dialogs
show it in the person's language. The installers register it in English, the base bundle's words: a file type has one
name on each system.

Editing marks the document as changed through its `Edits`: a list of undoable changes. Undo and Redo in the Edit menu
come with it, and "unsaved" means the list is not where it was at the last save, so undoing back to the saved state
clears the mark.

## How it works on each system

- **File types.** The build writes a `jpackage --file-associations` file from `gradle.properties`: the extension, a
  MIME type (`application/x-<app-id>`), the type's name and its icon. jpackage registers it in the `.msi`, the `.dmg`'s
  app and the `.deb` and `.rpm`.
- **macOS** sends a double-clicked file to the running app as an event, not as an argument. The app sets
  `Desktop.setOpenFileHandler` in `Main`, before JavaFX starts, and holds the files until the window is ready.
  `java.desktop` is in the runtime already, because JavaFX needs it. AWT and JavaFX share the main thread on macOS,
  so this is the first part to prove on a real Mac.
- **Windows and Linux** start the app with the file's path as an argument. If the app is already running, the new
  process passes its paths on and exits.
- **One app at a time** (Windows and Linux; macOS does it itself): the first process listens on a loopback port
  and writes the port and a random key to a file in the app's settings folder that only the user can read. A second
  process sends its paths with the key, and the first one checks the key before it opens anything.

## Tests

All headless, like the rest of the template's:

- New, edit, Save, reopen: the same document. Save As to a new name, and Revert.
- A save that fails part way (a `write` that throws) leaves the old file unchanged.
- Close, Quit and Open with an edited document ask, and each answer does what it says.
- Undo back to the saved state clears the mark.
- A recovery copy appears after a change, comes back after a simulated crash, and goes away on save.
- Open Recent keeps ten, newest first, and leaves out files that are gone.
- A second process's paths reach the first, and paths without the key are refused.
- The installers' file-association file holds the extension, type name and icon.

## What Cimiento's commands do with it

- `cimiento doctor` warns while the extension is the template's own, and when the document icon is missing.
- `new app --extension <ext>` sets the extension from the start.

## Not part of it

Sync between computers, two people editing one document, version history, and file locking. An app that needs them
builds them on top.

## Open questions

- **Does every app get documents?** Some apps open nothing: a converter, a monitor. Either the template always has
  documents and such an app deletes a few classes, or `new app --no-documents` leaves them out. The second means the
  template holds both versions and CI builds both. *Leaning:* documents in every app for now, and the choice comes
  with the window shapes, which decide it anyway.
- **One window per document, or one window?** One per document is what macOS apps do, and makes New open a window.
  One window that switches documents is simpler, and is what many Windows and Linux apps do. *Leaning:* one per
  document, and the workspace shape, when it comes, puts documents in tabs of one window.
- **What the template's own document is.** Something must show it working. *Leaning:* a text document in the main
  window, the least an app replaces.
- **The recovery interval.** 30 seconds, or a setting.
- **Folder documents on macOS** can be packages (a folder Finder shows as one file). jpackage does not declare them;
  the build would need to add to the app's `Info.plist`. Worth it in the first version, or later?
