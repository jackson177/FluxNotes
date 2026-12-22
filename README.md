# Flux Notes 1.4.1

This offline Android app uses a local WebView, a Java activity, Outfit variable type, and custom SVG. It requires Android 8 or later and a current Android System WebView. No network or broad storage permission is requested.

## Running and rebuilding

Open the project with Android Studio, JDK 17, Gradle 8.9 and Android SDK platform 35. Run Gradle's assembleDebug or generate a signed APK with your own keystore. This Gradle configuration is for development. The delivered package was built directly with build.sh on Linux using JDK 21, Eclipse compiler 3.38.0 at sdk/ecj.jar, Android build tools 34.0.0 at sdk/android-14 and platform 35 at sdk/android-35. Supply a private signing.p12 and its single-line password file pass locally for that script. No private signing files are in this archive. A differently signed build cannot update the supplied APK in place. Export notes before switching builds.

For browser tests install Python Playwright, set the executable_path in test.py to a local Chromium executable and run python test.py from the project root. Tests exercise the browser storage fallback. Device integration requires Android testing.

## Using the app

Tap New note or its arrow for templates. Press and hold a card to select multiple notes. Tap F for colors, backups, or removing examples. Pin notes to populate the illustrated shelf. Create notebooks under Books and assign them in the editor. Swipe the shelf sideways. The editor saves changes as you type. A checklist uses one line per item. Switching types clears checkmarks. Undo history lasts for the current edit session.

## Data

Notes are stored as JSON in private app preferences. Export a backup through Menu before uninstalling or clearing storage. Exports contain plain text, including archived and trashed notes. Keep them private. Import adds missing IDs and notebooks, skips existing IDs even if edited, and leaves device preferences alone. Flux ZIP imports support up to 32 MiB of JSON and 1 GiB of new recordings. Older JSON backups are accepted. Designed for personal text collections, not large binary attachments. Android wallpaper accent is sampled at launch on Android 12 and higher. Select Flux silver for the reference palette.

Outfit license is in assets/OFL.txt.

## Changes in 1.1

Choose the arrow next to New note for Voice note, or use the microphone in an existing note. Grant microphone access when prompted. Stop and save before leaving the app. Recordings are private M4A files. Backups include them in an unencrypted ZIP. Text sharing omits recordings. The profile image stays local and is outside the backup. Tap the profile circle and go to Profile & header to customize the image and the header lightbulb. The launcher controls adaptive icon theming.

To migrate from Keep, visit https://takeout.google.com and deselect all products except Keep. Select a one-time ZIP export and download it. In Menu choose Import Google Keep, choose the ZIP or an individual Keep JSON note and review the count. Repeat for each ZIP if the export is split. Up to 16 MiB of JSON per ZIP or 8 MiB per single JSON file is supported. The first label sets the notebook. Other labels are searchable. Imported notes are local copies. Reimporting changed text can create a new copy. Trashed items, attachment files, reminders, collaborators and rich formatting are not transferred. Keep the original export.

The two bulb drawings and gradient were adapted from google_keep in the user-supplied Expressive Icons 32 APK. Check permissions before redistributing. To test the extra browser functionality run python more.py. For the archive fixture test use an org.json jar at sdk/json.jar (tested with 20240303), create out/ and run python archive_test.py. Android hardware tests remain outstanding.

## Changes in 1.2

Tap the sparkle in the editor to enter focus mode, find or replace case-sensitive text in the body, change text size, manage tags, edit a checklist or restore earlier versions. Tap Done in focus mode or use Back to reveal the controls. The Search tab has filters for unfinished lists, recordings, pinned notes and tags. Combine a tag with a filter or a query.

The first change to a saved note's title, body or checklist per editing session captures its previous text and checked items. Up to five versions per note are stored with the library, including in backup exports. These may contain text you removed. Permanent deletion of the note also removes its history from the active library. Separate exported copies remain. Restoring text leaves recordings, tags and color intact.

The bottom indicator uses the Android emphasized timing path, 40% to 100% horizontal expansion, constant height and a short opacity change. On Android 11 and later the activity draws its own inset backgrounds behind transparent bars. Some keyboards and device overlays can supply their own colors. Earlier releases of Android use direct bar colors. Device validation is outstanding.

Run python newtests.py after configuring the browser path in test.py. The motion preview is rendered from browser animation frames with example notes. It excludes system UI.

## Changes in 1.3

The header bulb has no background in either mode. The launcher artwork is unchanged. Pinned note covers now use the note color with geometric patterns. Drag the shelf, tap the narrow preview or select a dot. The shelf clips fixed-size artwork, uses release velocity and accepts a new gesture while settling. Opening and closing share the title and card bounds. The motion preview uses the browser UI and example notes. Device frame rates may differ.

Run python decktest.py to exercise multiple pins, swipe reversal, interrupted settling, card return and background transparency. The preview script additionally requires FFmpeg.

## Changes in 1.4

Open a note and tap the palette, then All 18. Selecting a cover applies its suggested color to the note and shows the same artwork in the editor, grid, list and pinned carousel. Tap the editor banner to reopen the designs. The color swatches recolor the active design without changing the paper. Remove cover keeps the color and paper. Pinned notes without a custom cover retain their automatic artwork. Focus mode hides the editor banner. Existing backups without cover choices remain compatible. The designs.py browser test covers selection, undo, recoloring, paper, pinning, reload, backup restore and removal.

## 1.4.1

The header layout button switches between list and grid in place and saves the preference. Run python layout_test.py with the Chromium path configured in test.py.
