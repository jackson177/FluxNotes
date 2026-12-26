<h1 align="center">Flux Notes</h1>
<p align="center">
  An offline Android notebook for text, checklists and voice recordings.<br>
  <strong>Android 8.0+</strong> · Current Android System WebView required
</p>
<p align="center">
  <a href="https://github.com/jackson177/FluxNotes/releases/download/Main/FluxNotes.apk"><strong>Download Flux Notes 1.4.1 for Android</strong></a> ·
  <a href="https://github.com/jackson177/FluxNotes/releases/latest">Latest release</a> ·
  <a href="https://github.com/jackson177/FluxNotes/issues">Report an issue</a>
</p>
<p align="center">
  <img src="docs/flux-notes.png" width="420" alt="Flux Notes preview with a pinned weekend plan and illustrated covers for Ideas and Books">
</p>

## Find a note by its cover

Give your weekend plans a green flower and your ideas a bright star. Flux Notes keeps the same artwork in the editor, grid, list and pinned carousel. Its rounded cards and geometric covers take inspiration from Material 3 Expressive.

1. Open a note and tap the palette, then **All 18**.
2. Choose a design. Tap a swatch to change the color without changing the paper.
3. Pin the note and swipe through your favorites at the top of the home screen.

Tap the banner to change the design later. **Remove cover** keeps the color and paper. Pinned notes without a custom cover get automatic artwork.

## Capture and organize

| What you want to do | How to do it |
| --- | --- |
| Start a list | Tap the arrow beside **New note** and choose a template. Use one line per item. Switching note types clears checkmarks. |
| Record a thought | Choose **Voice note** or tap the microphone in an open note. Allow microphone access, then stop and save before leaving the app. |
| Group notes | Create a notebook in **Books** and assign it in the editor. Long-press a card to select multiple notes. |
| Find an unfinished task | In **Search**, combine the unfinished lists filter with a tag or search term. Filters also cover recordings and pinned notes. |
| Write without distractions | Tap the editor sparkle and choose Focus mode. Tap **Done** or go back to show the controls again. |
| Change the layout | Tap the header layout button to switch between list and grid. The app remembers your choice. |

The editor saves as you type. Undo lasts for the current session. The sparkle menu also includes case-sensitive find and replace, text size, tags and version history.

**Recover an edit.** The first change to a saved title, body or checklist in a session captures the previous text and checkmarks. Flux Notes keeps up to five versions per note. Restoring a version leaves recordings, tags and colors intact.

## Privacy and backups

Flux Notes requests no network or broad storage permission. It stores notes as JSON in private app preferences and recordings as private M4A files. Sharing a note as text omits recordings. The profile photo stays on the device and is excluded from backups.

> [!IMPORTANT]
> Export a backup from **Menu** before uninstalling, clearing storage or switching to a differently signed build. Keep exports private. The ZIP is unencrypted and includes recordings, archived and trashed notes, and earlier versions that may contain deleted text.

Imports add missing notes and notebooks. Existing IDs are skipped even if the text has changed. Device preferences stay intact. Flux ZIP imports accept up to 32 MiB of JSON and 1 GiB of new recordings. Older JSON backups are supported. Permanently deleting a note removes its local history but leaves previously exported copies intact.

## Import from Google Keep

1. In [Google Takeout](https://takeout.google.com/), deselect everything except Keep. Request a one-time ZIP export.
2. In Flux Notes, open **Menu → Import Google Keep**. Choose the ZIP or a single Keep JSON note and review the count.
3. Repeat for each part of a split export. Keep the original files.

The first label becomes the notebook. Other labels remain searchable. Imports are local copies, so importing edited text again can create duplicates. Trashed items, attachments, reminders, collaborators and rich formatting do not transfer. The JSON limit is 16 MiB per ZIP or 8 MiB per individual file.

## Changelog

| Version | Highlights |
| --- | --- |
| **1.4.1** | Switch between grid and list without leaving the screen. The app saves the layout. |
| **1.4** | Choose from 18 covers, recolor artwork and hide the banner in Focus mode. |
| **1.3** | Swipe through illustrated pinned cards, tap the next preview or select a dot. |
| **1.2** | Focus mode, search filters, tags, find and replace, and five versions per note. |
| **1.1** | Voice notes, Google Keep imports, recording backups and profile customization. |

<details>
<summary><strong>Build from source</strong></summary>

Flux Notes uses a Java activity, a local WebView, custom SVG artwork and the Outfit variable font.

For development, open the project in Android Studio with JDK 17, Gradle 8.9 and Android SDK platform 35. Run `gradle assembleDebug` or generate a signed APK with your own keystore. Android cannot update an installed APK in place with a differently signed build.

The alternative Linux build uses `build.sh`, JDK 21, Eclipse compiler 3.38.0 at `sdk/ecj.jar`, Android build tools 34.0.0 at `sdk/android-14`, and platform 35 at `sdk/android-35`. Supply `signing.p12` and a single-line password file named `pass` locally. Keep both out of version control.

</details>

<details>
<summary><strong>Tests and motion preview</strong></summary>

Install Playwright for Python and set `executable_path` in `test.py` to your local Chromium executable. Run these commands from the project root.

```sh
python test.py
python more.py
python newtests.py
python decktest.py
python designs.py
python layout_test.py
```

For archive fixtures, place the org.json JAR (tested with 20240303) at `sdk/json.jar`, create `out/` and run `python archive_test.py`. The preview script requires FFmpeg and renders browser frames with example notes, excluding system UI.

Browser tests exercise fallback storage. Android integration still needs device testing, including keyboard and system bar behavior. Android 11 and later use transparent bars with inset backgrounds drawn by the activity. Earlier versions use direct bar colors.

</details>

## Appearance and credits

Tap the profile circle for **Profile & header** to customize the photo and lightbulb. Android 12 and later sample the wallpaper accent at launch. Select **Flux silver** for the reference palette. Adaptive icon theming depends on your launcher.

[Outfit font license](assets/OFL.txt) · The two bulb drawings and gradient were adapted from the `google_keep` artwork in Expressive Icons 32. Check redistribution permissions before reusing the artwork.
