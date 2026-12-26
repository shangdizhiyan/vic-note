# Vic Note

> Dragon Ball inspired universal multimodal block-note app for Android (**Kotlin + Jetpack Compose + Material 3**), built via GitHub Actions cloud CI.

## Core Features (`v0.1.0`)

- **Universal Multimodal Capsule Blocks**: Freely mix unlimited blocks inside a single note:
  - Plain text / Markdown writing blocks
  - **Local arbitrary text & code files** (`.txt`, `.md`, `.json`, `.py`, `.kt`, `.csv`, `.log`, etc.) with inline expandable preview
  - **Local & remote images** (Coil rendering + pinch-to-zoom fullscreen viewer)
  - **Local & remote audio** (inline Media3 ExoPlayer with seek bar & duration)
  - **Local & remote video** (inline Media3 ExoPlayer + fullscreen playback)
  - **Any local file attachments** (PDF, Office, ZIP, APK, etc.) via Android SAF
  - **Web links & remote files** (auto type/title sniffing + one-tap offline download into capsule)
- **Zero-Blocker Storage Ownership**:
  - Defaults to Android SAF persistable URI references (zero duplicate storage for large videos/audio)
  - One-tap **"Save into Capsule"** copies local files or downloads remote files into private offline storage
- **Dragon Ball Inspired Original UI**:
  - Procedural vector 1–7 Star Dragon Ball rating badges & Dragon Radar search bar
  - Light ("Manga Warm Paper") & Dark ("Saiyan Space Radar") dual themes
  - Crisp comic-panel cards & Hoi-Poi capsule pills

## Cloud Build (GitHub Actions)

Every push to `main` runs unit tests and builds an installable Android APK automatically via `.github/workflows/android-build.yml`. Tagged releases (`v*`) automatically publish the APK under **GitHub Releases**.
