# Vic Note

> Dragon Ball inspired **all-in-one multimodal block-note** Android app (**Kotlin + Jetpack Compose + Material 3**), combining the best ideas of **Obsidian**, **Notion**, and **Flomo** with universal local & web file capsules.

## Highlights (`v1.2.0`)

### XMind-Class Mobile MindMap Engine (`v1.2.0` New!)
- **4 Professional XMind Structures**: One-tap switch between **Right Logic Chart** (mobile portrait default), **Balanced Mind Map** (left-right radiation), **Top-Down Org Chart** (orthogonal tree), and **Left Logic Chart**, paired with **4 curated themes** (`Classic Rainbow / Paper Ink / Business Blue / Warm Amber`).
- **3-Tier XMind Visual Hierarchy**: Bold central topic pill, primary branch cards with tapered organic curves, and ultra-clean **XMind Underline-Style** sub-nodes with automatic multi-line CJK/English wrapping — maximizing clarity on 6-inch mobile screens.
- **Phone-First Dual Mode (`Map ⇄ Outline`) & Thumb Dock**: Toggle between interactive canvas and rapid mobile outline editor in one tap; auto Fit-to-Screen framing, padded finger hit targets, interactive collapse count badges, `+ Sibling`, reorder, and XMind markers (`🔥 ⭐ ✅ ⚠️ 💡 ① ② ③`).
- **2.4x Ultra-HD PNG Export & Upgraded Vector PDF**: Share crisp high-resolution MindMap images independently of phone screen size, with unified XMind rendering inside exported note PDFs.

### DeepSeek-Flash Multimodal AI Copilot (`v1.1.0`)
- **Native Text + Image + Hand-Drawing Vision (`deepseek-flash`)**: Default upgraded to `deepseek-flash` (V4.1-Flash, 1M context) with native `image_url` multimodal support — automatically compresses local images and renders hand-drawn sketches into JPEG Base64 (up to 6 visuals per request) with a 1-tap toggle pill, plus auto-routing when images are attached.
- **Private Local DeepSeek API Configuration**: Configure your own DeepSeek API Key (`deepseek-flash` / `deepseek-chat` / `deepseek-reasoner` / custom model & Base URL) inside **Workshop → DeepSeek AI** or directly in the editor sheet, stored strictly in Android private sandbox (never uploaded or bundled into backup ZIPs) with live latency **Test Connection**.
- **In-Editor AI Copilot (`✨`)**: 7 one-tap actions (`Summarize / OCR & Analyze Images / Polish / Continue Writing / Generate MindMap / Extract Checklist / Translate EN`) + free-form Q&A grounded in your note's text & images, with collapsible R1 reasoning chain and 1-tap insertion as **Text**, **Callout**, **Interactive MindMap**, or **Checklist** blocks.

### Minimalist Fine-Paper UI Redesign (`v0.9.0`)
- **Craft / Apple Notes / Flomo Inspired Fine-Paper System**: Warm ivory paper canvas (`#FAF8F4`) & deep obsidian dark canvas (`#111317`), whisper-thin `0.7dp` hairline borders, soft elevation, Morandi pastel note papers, and restrained typography hierarchy.
- **Immersive Edge-to-Edge & Floating Pill Dock**: True transparent edge-to-edge status/navigation bars adapting to Light/Dark mode, floating capsule bottom dock, minimalist `+` button, and smooth `AnimatedContent` transitions across tabs & editor.
- **Distraction-Free Paper Editor**: Replaced heavy dark header bar with a seamless paper-matched top bar; plain text blocks shed outer chrome for calm long-form writing; ambient wallpaper softly veiled top/bottom (with 1-tap Pure Paper toggle).

### Security, Reliability & Full Data Sovereignty (`v0.8.1`)
- **Full-Vault Backup & Smart Restore (`.zip`)**: One-tap archive of every note, category, and offline attachment into a portable ZIP file, with timestamp-aware smart merge & automatic cross-device attachment path relocation on restore.
- **Recycle Bin (Soft Delete & Restore)**: Deleted notes move safely into the Trash Bin (cancelling active alarms automatically) with one-tap restore or permanent wipe.
- **Zero-Leak Privacy Shield + Change PIN**: PIN-locked notes are shielded from leaking body text, tags, or media thumbnails across Radar Search, Media Vault, Random Review, and Long-Press Export/Delete; added full Change-PIN workflow.
- **Persistent Preferences & Reboot-Safe Alarms**: Dark mode & sort order now persist across restarts; added `BootReminderReceiver` to restore scheduled alarms after phone reboot plus crisp monochrome vector notification icon.
- **Concurrency-Safe Debounced Persistence & Polish**: Per-note Mutex atomic writes + 450ms debounced autosave, orphan attachment cleanup on block deletion, Redo + clear confirmation on Drawing Pad + SVG vector sketches in HTML export, fixed fullscreen ExoPlayer double-audio bug, live word/block counter, and one-tap note duplication.

### 0. Easy Notes Experience + Dragon Ball Universe
- **2-Column Masonry Grid ⇄ List View**: One-tap toggle between Pinterest-style colorful sticky cards (with image cover previews) and clean list view.
- **Custom Category Notebook Bar**: Filter or create custom categories (`Work / Life / Study / Ideas / + Custom`) right at the top of Home.
- **8 Pastel Dragon Ball Paper Colors**: Give each note its own eye-friendly sticky paper color while keeping full-screen HD character backdrops.
- **Native Drawing & Sketch Pad (13th Block Type)**: Multi-color brush, stroke widths, undo/clear, and direct vector rendering inside exported PDFs.
- **4-Digit PIN Note Lock**: SHA-256 hashed local privacy lock that hides locked note previews until unlocked.
- **Interactive Dragon Ball Monthly Calendar & Alarm Reminders**: Flip months, tap any date marked with a Dragon Ball dot to view notes for that day, and set timed system notification alarms.

### 1. Explicit Save, 5-Format Export (PDF/MD/HTML/TXT/ZIP), Native MindMap & Storage/RAM Control
- **Explicit Save Button**: Live `Save / Saved ✓` pill in the editor top bar backed by automatic atomic disk persistence.
- **5-Format Offline Export Center**: Save directly to any folder on phone or share via system chooser in **PDF** (multi-page A4 with embedded photos & vector MindMaps), **Markdown (`.md`)**, **Standalone HTML**, **Plain Text (`.txt`)**, or **Full Capsule Archive (`.zip` with attachments)**.
- **Native Interactive MindMap Engine (12th Block Type)**: Zoom/pan Dragon-Ball colored Bezier mind maps, tap any node to add/edit/recolor/collapse/delete branches, bidirectional Markdown outline conversion, and one-tap **Panoramic MindMap** auto-generated from any note.
- **Storage & Memory Control Center**: Local-first unlimited storage bounded only by phone disk space, live space radar, optional capacity limit alerts (`Unlimited / 1GB / 5GB / 20GB`), 3-tier RAM image cache profiles (`64MB / 128MB / 256MB`), and one-tap temporary cache cleaner.

### 1. Clean 4-Tab Dragon Ball Architecture & Hoi-Poi Capsule Launcher
- **4 Dedicated Tabs (Each Paired with Its Own HD Dragon Ball Character Backdrop)**:
  - **Capsules (Home)**: Ultra-clean reading feed with Scouter Power Level header, 3 quick pills, long-press actions, and breathing room for HD character wallpapers.
  - **Radar (Discovery)**: Dragon Radar search + 7-Star Importance Matrix + **Universal Media File Vault** (browse all images, audio, video, text files, attachments, and links across every note) + Tag Cloud.
  - **Training (Review)**: Scouter Power Level (`OVER 9000!` easter egg), 28-day activity heatmap, Daily Training Journal, Random Memory Review, and Template Library.
  - **Shenron (Workshop)**: Full HD 7-character wallpaper gallery, custom gallery importer, opacity slider, light/dark themes, and local storage stats.
- **4-Star Dragon Ball `+` Launcher Sheet**: One tap opens Flomo-style instant flash capture plus Blank / Daily / File / URL / Pro Template shortcuts.
- **Goku HD App Icon & 7-Tier Dragon Ball Importance Ranking**: Standard HD anime Goku icon + 1-Star to 7-Star importance levels with multi-hop `[[WikiLink]]` back-stack navigation.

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
