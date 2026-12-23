# Pocket Paint (Android)

A classic Paint-inspired Android drawing app starter project for phones and tablets.

## Included
- Pencil and eraser
- Straight line, rectangle, and oval tools
- Brush size control and quick-select colors
- Undo, redo, and clear canvas
- Save artwork as PNG to `Pictures/PocketPaint`
- Responsive layout for phones and tablets
- No layers

## Build an APK without Android Studio (GitHub Actions)

1. Create a new **public or private** repository on GitHub.
2. Extract this ZIP on your PC.
3. Upload the *contents* of this folder to the repository root (so `app`, `build.gradle.kts`, `settings.gradle.kts`, and `.github` are at the top level).
4. On GitHub, open the repository's **Actions** tab. If prompted, enable GitHub Actions.
5. Select **Build Pocket Paint APK** in the left sidebar and click **Run workflow**. (A push to the `main` branch also triggers a build.)
6. Wait for the run to finish, open the completed run, and find **Artifacts** near the bottom.
7. Download `PocketPaint-debug-apk`, extract the downloaded artifact ZIP, and find `app-debug.apk`.

The workflow uses Java 17, Gradle 8.9, and Android SDK 35. No Android Studio installation or local Android SDK is needed.

## Install on your Android phone

Transfer `app-debug.apk` to your phone, open it, and approve installation from that source if Android asks. Only install APKs you built yourself or otherwise trust.

## Current MVP limitations

This is an initial starter app, not a full Microsoft Paint replacement yet. It currently supports pencil, eraser, line, rectangle, oval, quick colors, brush size, undo/redo, clear, and PNG export. Open/import, fill bucket, text, and selection tools are planned next.
