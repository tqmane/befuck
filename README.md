# BeFuck

[English](README.md) · [简体中文](README.zh-CN.md) · [日本語](README.ja.md) · [한국어](README.ko.md)

An Xposed module for BeReal.  
Supports **LSPosed** and **NPatch**.  
Supported BeReal versions: **3.97.0 (3597523)** / **3.97.1 (3599414)** / **3.98.0 (3600852)** / **3.99.1 (3603560)** / **3.100.0 (3604882)** / **3.101.1 (3606462)** / **3.102.0 (3606719)** / **3.103.0 (3607763)** / **3.104.0 (3609504)** / **3.105.1 (3611068)** / **3.106.0 (3611214)** (`com.bereal.ft`).

## Screenshots

| Unblur & Download | Gallery Posting | Location Picker |
| :---: | :---: | :---: |
| <img src="artwork/screenshots/01_unblur_download.png" width="220" alt="Unblur and Download" /> | <img src="artwork/screenshots/02_gallery_post.png" width="220" alt="Gallery Posting" /> | <img src="artwork/screenshots/03_location_picker.png" width="220" alt="Select Location" /> |

| Saved Posts | Save RealMojis | Settings & Sync |
| :---: | :---: | :---: |
| <img src="artwork/screenshots/04_saved_posts.png" width="220" alt="Saved Posts" /> | <img src="artwork/screenshots/05_save_realmoji.png" width="220" alt="Save RealMojis" /> | <img src="artwork/screenshots/06_settings.png" width="220" alt="Settings and Sync" /> |

## Features

- **Unblur**: View blurred posts and timeline cards without restrictions.
- **Save Media**: Save photos, videos (BTS), and RealMojis directly to your device with original timestamps.
- **Gallery Posting**: Post photos or videos directly from your gallery (supports cropping, captions, location, and late posting).
- **Video Editing**: Crop and rotate in portrait 3:4, and trim clips up to 30 seconds with thumbnail timeline preview. Both clips are automatically aligned in duration.
- **Ad Blocker**: Hide sponsored posts and feed ads.
- **Post History**: Automatically fetches and indexes available friends' posts on open and during background sync so you can view and download them anytime without scrolling through every card.

## How to Use

1. Install and enable the module in LSPosed (or embed/patch with NPatch), selecting **BeReal (`com.bereal.ft`)** in the scope.
2. Open BeReal.
3. Tap the **+** button beside the Home feed title to access gallery posting, saved posts, and settings. You can also save directly from post menus.

> [!NOTE]
> **Login**:
> - **v0.3.0+**: Fixed to support phone number verification (SMS login).
> - **Workaround for v0.2.0 and earlier, or if login fails**:
>   - Phone number verification (SMS login) may fail if the module is hooked before logging in (email login works normally).
>   - If you want to log in via SMS, please complete the login first with the module disabled, then enable (hook) the module.
>   - In embedded environments like NPatch where login fails, please use **email login**.

Saved files location: `Pictures/BeFuck` or `Movies/BeFuck`.

After a BeReal or module update, symbol signatures are rebuilt automatically on the next launch. Saved posts, SQLite backups and feature settings are retained.

## Build

Requires JDK 17+ and Android SDK.

**Windows (PowerShell)**

```powershell
.\gradlew.bat :app:assembleDebug
```

**Linux / macOS**

```sh
chmod +x gradlew
./gradlew :app:assembleDebug
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`

## License

Copyright 2026 **tqmane**. [PolyForm Noncommercial 1.0.0](LICENSE).

## Saved-post backup and merge

Saved post URLs, author UID/name, posting/capture times, captions and available locations with their precision state are stored in relational SQLite columns. Open **Saved posts → Backup and merge** to export a `.sqlite` file or preview and merge a backup from another device using the same account. Duplicate post IDs are merged without deleting existing posts; full URL alternatives and per-field observation times are retained. Database schema 3 exports backup format 2 and also imports older schema-2 / format-1 backups. Old unassigned data requires explicit account association. Backups are unencrypted and contain signed URLs and saved locations, not photo/video files or login credentials. This is manual file transfer, not background synchronization. See [backup details and limits](docs/archive-backup.md).

## Saved media previews

Saved posts show small back/front previews. Tap a preview for a full-screen viewer; swipe between the two cameras of that post, pinch/double-tap photos to zoom, and save either from the card or inside the viewer. Videos show a poster and load playback only after Play. The black/white Material/Tabler UI, calendar and SQLite backup are retained. Preview downloads are temporary and not included in backups. [Behavior and verification](docs/saved-media-preview.md).

## Post locations and NPatch maps

In NPatch environments, post maps are replaced with MapLibre/OpenFreeMap (LSPosed environments retain the original map). In 3.98.0, the map uses the host app's display location and avatar. Because current-location coordinates are not passed to the replaced map in 3.98.0, centering on the current location is limited. See [NPatch map details](docs/npatch-post-map.md).

In **Saved posts**, choose a calendar day and **Show this day on map**. All saved locations for that day and author filter are plotted, including posts beyond the timeline page limit. Photo pins identify accounts when tapped; stacked posts can be cycled. The screen reports missing locations. Capture uses exact own-post locations and normal-feed locations for authors in the host's validated complete Friends graph. Additional map observations require an author known in the current account; exact capture also requires that author to be self or a current verified friend. Existing posts are not automatically backfilled, and coverage depends on the account, friendship and post data actually observed.

JPEG, PNG and WebP downloads include GPS metadata when an exact saved coordinate is available, even without a posting timestamp. Approximate display centers remain approximate on the saved map and are excluded from GPS metadata. The saved map needs no device-location permission. [Location sources and limits](docs/saved-post-locations.md).

## Background feed sync

Enable **Settings → Background synchronization** to proactively fetch available friends' posts and add their metadata and media URLs to Saved posts. Choose 1, 2, 3, 6, 12 or 24 hours; the default is 3 hours. Disabled by default. Photo/video files are not downloaded automatically. Android may delay execution to save battery.
