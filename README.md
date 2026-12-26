<h1 align="center">Flux Notes</h1>
<p align="center">
  A native Jetpack Compose notebook for text, checklists and voice recordings.<br>
  <strong>Android 8.0+</strong> · Offline · Flux Notes 2.1 development build
</p>
<p align="center">
  <a href="https://github.com/jackson177/FluxNotes/releases/download/Main/FluxNotes.apk"><strong>Previous APK · 1.4.1 (WebView)</strong></a> ·
  <a href="https://github.com/jackson177/FluxNotes/releases/latest">Latest release</a> ·
  <a href="https://github.com/jackson177/FluxNotes/issues">Report an issue</a>
</p>
<p align="center">
  <img src="docs/flux-notes.png" width="420" alt="Flux Notes 1.4.1 preview with a pinned weekend plan and illustrated covers for Ideas and Books">
</p>

## Try the Compose build

Open [GitHub Actions](https://github.com/jackson177/FluxNotes/actions/workflows/build.yml), choose a successful **main** run for the Compose migration or later, and download the **FluxNotes** artifact while signed in. Extract the ZIP to find the APK. The poster above shows version 1.4.1. The native version uses the original vector designs in Compose, without a browser interface.

**Before updating**, use **Menu → Export backup** and keep the ZIP private. The Compose build uses the same application ID, private preferences and M4A directory. Only an APK signed with the same key can update your installation in place. A preview signed with a temporary key is for a separate test device. Uninstalling clears local notes and recordings.

## Find a note by its cover

Give your weekend plans a green flower and your ideas a bright star. Flux Notes keeps the same artwork in the editor, grid, list and pinned carousel. Its rounded cards and geometric covers take inspiration from Material 3 Expressive.

1. Open a note and tap the palette, then **All 18**.
2. Choose a design. Tap a swatch to change the color without changing the paper.
3. Pin the note and swipe through your favorites at the top of the home screen.

Tap the banner to change the design later. **Remove cover** keeps the color and paper. Pinned notes without a custom cover get automatic artwork.

## Capture and organize

| What you want to do | How to do it |
| --- | --- |
| Start a list | Tap the arrow next to **New note** and choose a template. Use one line per item. Switching note types clears checkmarks. |
| Record a thought | Choose **Voice note** or tap the microphone in an open note. Allow microphone access, then stop and save before leaving the app. |
| Group notes | Create a notebook in **Books** and assign it in the editor. Long-press a card to start selecting notes. |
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
| **2.1** | Restored all 18 original covers, eight paper previews, a sliding pinned shelf, filled tab icons, connected filters and a floating editor toolbar. |
| **2.0** | Native Compose screens, swipeable tabs, a sliding tab indicator and animated note rearrangement. |
| **1.4.1** | Switch between grid and list without leaving the screen. The app saves the layout. |
| **1.4** | Choose from 18 covers, recolor artwork and hide the banner in Focus mode. |
| **1.3** | Swipe through illustrated pinned cards, tap the next preview or select a dot. |
| **1.2** | Focus mode, search filters, tags, find and replace, and five versions per note. |
| **1.1** | Voice notes, Google Keep imports, recording backups and profile customization. |

<details>
<summary><strong>Build from source</strong></summary>

Install JDK 21, Gradle 8.9 and Android SDK platform 35. Point ANDROID_HOME at the SDK. From the project root run the following commands.

```sh
gradle testDebugUnitTest assembleDebug
# Or run the same unsigned release build as CI
bash build.sh
```

The Gradle project uses Kotlin, Jetpack Compose, Material 3 and a Java Android activity base for audio and file operations. The GitHub Actions workflow signs the release build with configured repository keys on main and uses a temporary key for previews.

</details>

<details>
<summary><strong>Compatibility tests and device checks</strong></summary>

The JVM tests cover 1.4.1 JSON, revisions, duplicate imports, Keep checklists and recording IDs. Before distributing a build, test a same-key upgrade on a spare device with a backup. Verify that pinned covers, checkmarks, books and recordings survive restart and backup restore. Try switching tabs mid-swipe, editing with the keyboard visible, denying microphone access and rotating the device.

</details>

## Appearance and credits

Tap the profile circle to change the picture or header bulb. Choose **Menu → Palette → Wallpaper** on Android 12 or later for a system accent.

[Outfit font license](assets/OFL.txt) · The original bulb artwork was adapted from Expressive Icons 32. Check redistribution permissions before reusing the artwork.
