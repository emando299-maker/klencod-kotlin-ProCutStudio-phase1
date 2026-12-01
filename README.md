# ProCut Studio — Phase 1

Local-only Android video editor (no AI, no server, no watermark). Phase 1 delivers the project
foundation: multi-module Gradle build, data model, project storage, home screen, media import, settings.

## Build
1. Open the folder in Android Studio (Koala or newer, JDK 17). Let it sync; it will generate `gradle/wrapper/gradle-wrapper.jar`
   and download Gradle 8.14 (or run `gradle wrapper --gradle-version 8.14` if you have Gradle installed).
2. `./gradlew :core:test` — unit tests (JSON model round trip, validation).
3. `./gradlew :app:assembleDebug` — APK at `app/build/outputs/apk/debug/`.

## Modules
- `core` — serializable data models (Project scene, tracks, clips, media refs, export settings).
- `project-storage` — Room database + `ProjectRepository` (create, rename, duplicate, delete, backup/export/import).
- `app` — Compose UI (Home, Project media, Settings), media importer (SAF, persistable URI permissions).
More modules (`media-engine`, `timeline`, `audio-engine`, ...) are added when their phase starts, so none are empty.

## Versions (declared in gradle/libs.versions.toml; NOT yet verified by a build)
AGP 8.5.2, Kotlin 2.0.20, KSP 2.0.20-1.0.25, Compose BOM 2024.09.00, Room 2.6.1, Navigation 2.8.0,
Lifecycle 2.8.5, Activity 1.9.2, AppCompat 1.7.0, kotlinx-serialization 1.7.2, coroutines 1.8.1.

## Implemented in Phase 1
New project (aspect, fps), template presets (real presets that create a configured project), recent list,
drafts filter, rename / duplicate / delete, backup to app storage, export & import project file (JSON),
media import (video/image/audio) with real metadata and persistable permissions, remove media,
language switch (system/English/Arabic with RTL), cache size + clear, dark theme.

## Not implemented yet
Everything from Phase 2 on: preview, timeline, editing tools, audio, text, effects, transitions, keyframes, export.
Also pending: auto-save/recovery hooks (arrive with the editor), proxy/thumbnail caches, privacy policy page, font/sticker management.

## Test status
Nothing has been built or run: the authoring environment had no Android SDK/Gradle/network or device.
Manual test checklist for Phase 1: create project; kill app and reopen; import 1 and several videos, an image, an audio file;
import a non-media file (must be counted as failed); rename/duplicate/delete; export file then import it;
switch to Arabic and verify RTL; clear cache.
