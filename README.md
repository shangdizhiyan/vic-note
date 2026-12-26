# Vic Note

> Dragon Ball inspired **all-in-one multimodal block-note** Android app (**Kotlin + Jetpack Compose + Material 3**), combining the best ideas of **Obsidian**, **Notion**, and **Flomo** with universal local & web file capsules.

## Highlights (`v0.3.0`)

### 0. Goku Launcher Icon, Dynamic Character Backdrops & 7-Tier Dragon Ball Importance
- **Goku Vector Adaptive Icon**: Procedural martial-arts warrior launcher icon with spiky hair, orange/blue gi, four-star emblem, and golden ki aura.
- **Dynamic Character Backdrop Engine**: Smooth crossfade transitions swap Dragon Ball inspired fighters (**Goku, Vegeta, Piccolo, Gohan, Bulma Capsule Tech, Trunks, Shenron**) on every screen change, with an in-app **Backdrop Studio** to adjust opacity, lock a fighter, or import your own local gallery wallpaper pack (stored privately on device).
- **7-Tier Dragon Ball Importance Ranking**: From **1-Star (Daily Flash)** up to **7-Star (Shenron Ultimate)**, with one-tap importance sorting (7→1) and star filtering.

### 1. Universal Multimodal File Capsules
Freely mix **11 block types** inside any single note:
- **Structured Blocks (Notion-inspired)**: Text, **Interactive Checklist** (with progress bar), **Toggle Drawer**, **Highlight Callout**, **Syntax Code Block** (one-tap copy), plus **One-Tap Note Templates** (Daily Log, Deep Study, Project War Room).
- **Local Arbitrary Files**: Inline expandable reader for `.txt`/`.md`/`.json`/`.py`/`.kt`/`.csv`/`.log`, plus images, audio, video, and any document attachment (PDF/Office/ZIP/APK).
- **Web Resources & Offline Caching**: Paste any URL to auto-detect direct images, audio/video streams (MP3/MP4/M3U8), or web pages; one tap downloads and caches files offline into the capsule.

### 2. Knowledge Graph & Local Ownership (Obsidian-inspired)
- **`[[WikiLinks]]` & Backlinks Panel**: Type `[[Note Title]]` anywhere to generate clickable jump chips (auto-creates missing target notes) and inspect incoming backlinks at the bottom of every note.
- **One-Tap Markdown Export**: Export any multimodal capsule as standard Obsidian-compatible `.md` with YAML frontmatter.
- **Daily Training Log**: One tap from the top bar opens or creates today's daily journal.

### 3. Zero-Friction Mobile Capture (Flomo-inspired)
- **Home Quick-Capture Bar**: Fire off instant thoughts with automatic `#tag` parsing or paste URLs right from the home screen.
- **Android Global Share Target**: Share text, links, images, audio, video, or any file from WeChat, browsers, or file managers directly into **Vic Note**.
- **28-Day Energy Heatmap & Random Review**: Track daily momentum and revisit past capsules at random.

### 4. Dragon Ball Inspired Original UI
- Procedural vector 1–7 Star Dragon Ball rating badges, Dragon Radar search bar, manga-panel cards, and Light/Dark dual themes.

## Cloud Build (GitHub Actions)

Every push to `main` runs JVM unit tests and packages an installable APK automatically via `.github/workflows/android-build.yml`. Tagged releases (`v*`) publish the APK under **GitHub Releases**.
