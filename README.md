# MyOnlyNotes

Android text notes application with categories, clickable links and file export. It is built in a Docker image based on the **Android 16 (API 36)** SDK.

## Features

- **Strictly textual notes**: title, content, category.
- Free categories, created automatically when a note is entered. A management screen allows renaming or deleting a category (the notes are then kept in "Sans catégorie" / Uncategorized).
- Instant search in titles, contents and categories.
- Category filter, sort by last modification.
- The `http://` and `https://` URLs found in a note are underlined and clickable. They open in the **external browser** chosen by the user (default browser or Android selector), never in an embedded WebView.
- Export through the Android file selector (Storage Access Framework):
  - all notes in a single **Markdown** `.md` file;
  - a complete **JSON** backup (lossless);
  - a **ZIP** archive containing one `.md` file per note, sorted by category, with a global index.
- Export or share a single note from the detail screen.
- Material 3 theme, dynamic color on Android 12+, dark mode.

## Prerequisites

- Docker (tested with Docker 29).
- An Android 8.0+ (API 26) device to install the APK, or an emulator.
- `adb` for installation (optional).

No Android SDK or Gradle is required on the host machine: everything is contained in the Docker image.

## Build

```bash
./build.sh
```

The script:

1. builds the `myonlynotes-android-builder:api36` image from `docker/Dockerfile` (Android SDK 36, build-tools 36.0.0, JDK 21, Gradle 8.11.1);
2. generates the Gradle wrapper on first launch;
3. runs `assembleDebug` and the unit tests.

The first build requires an Internet connection to download Gradle and Maven dependencies; subsequent builds use the local cache.

The APK is produced here:

```
app/build/outputs/apk/debug/app-debug.apk
```

This debug APK is signed with the debug keystore kept in the Docker cache; it installs directly. A `assembleRelease` variant is produced unsigned: you must apply your own signing configuration before distribution.

Installation on a connected device:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Other Gradle tasks:

```bash
./build.sh assembleRelease
./build.sh lintDebug
./build.sh testDebugUnitTest
```

The Gradle caches and the debug keystore are kept on the host in `${XDG_CACHE_HOME:-~/.cache}/myonlynotes-android`, so that successive builds are fast and debug APK updates remain installable. They can be moved with `MYONLYNOTES_CACHE_DIR`.

## Exports

Exports go through the Android file selector: the user chooses the location (Downloads, Drive, etc.). The proposed file names contain a timestamp, for example `mes-notes-20261124-1530.md`.

- **Global Markdown**: readable in any text editor.
- **JSON**: fields `id`, `title`, `body`, `category`, `createdAt`, `updatedAt`, dates in milliseconds since the Unix epoch.
- **ZIP**: `index.md` at the root, then `Category/Note title.md`. Names are sanitized and duplicates are suffixed.

## Import

The application supports importing previously exported backups, so notes can be recovered from an older installation.

The user chooses the file through the Android file selector (Storage Access Framework), as for exports. The following formats are accepted:

- **Markdown** (`.md`): a global export (`# Mes notes` header with one `---`-separated note per block) or a single-note export (`# Note title` header).
- **JSON**: complete backup as produced by the app (fields `id`, `title`, `body`, `category`, `createdAt`, `updatedAt`).
- **ZIP**: archive as produced by the app (`index.md` plus `Category/Note title.md` entries).

On import, the current content of the local database is replaced by the restored notes (title, body, category and creation / last-modification dates are recovered; the previous database row IDs are not preserved, so restored notes are assigned new local identifiers).

## Architecture

```
app/src/main/java/fr/myonlynotes/
├── MainActivity.kt
├── data/                 Room: Note, DAO, base, repository
├── ui/
│   ├── MainViewModel.kt  state (search, category, CRUD)
│   ├── MyOnlyNotesApp.kt     navigation Compose
│   ├── categories/       category management
│   ├── components/       reusable components (links, badges…)
│   ├── detail/           reading a note
│   ├── editor/           creation / modification
│   ├── notes/            list, search, filters, exports
│   └── theme/            Material 3 theme
└── util/                 dates, export, link opening, files
```

Technical choices:

- Kotlin 2.1.21, Jetpack Compose (BOM 2025.05.01), Material 3.
- Room 2.7.1 + KSP for local persistence.
- Navigation Compose.
- `minSdk 26`, `compileSdk`/`targetSdk 36` (Android 16).
- AGP 8.10.1, Gradle 8.11.1, JDK 21.

The categories are derived from the `category` column of the notes: an empty string means "Sans catégorie" / Uncategorized. There is therefore no empty category and no inconsistency between notes and categories. The notes are stored locally in a Room database (`notes.db`) included in the Android backup.

## Links and privacy

The application does not declare the `INTERNET` permission and does not embed any WebView or tracker. Opening a link is delegated to the system via `Intent.ACTION_VIEW` with the `http` or `https` scheme only. The choice of the browser (and the "open with" behavior) therefore remains Android's.

## Tests

The JVM unit tests verify the Markdown, JSON and ZIP serialization, including JSON escaping, empty notes and file name sanitization:

```bash
./build.sh testDebugUnitTest
```

## Current Limitations

- No attachments, images, online synchronization or online account: the notes remain textual and local, as per the project requirements.
- Notes restored from an import are stored with new local identifiers: only the content (title, body, category, creation and last-modification timestamps) is recovered, not the previous database row IDs.
