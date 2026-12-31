# Suwayomi Desktop (Serverless Native Windows Edition)

A **100% native, serverless desktop manga reader** for Windows that combines **[Suwayomi-Server](https://github.com/Suwayomi/Suwayomi-Server)**'s Kotlin/JVM extension engine directly in-process (0 HTTP servers, 0 localhost ports, no browser required) with a **[Komikku](https://github.com/komikku-app/komikku)**-inspired **Compose Multiplatform Desktop** UI.

> **Portable & Lightweight:** Ships as a self-contained portable Windows folder with a stripped minimal JRE (~314 MB extracted / ~201.5 MB compressed portable `.zip` in Releases). Extract and run `SuwayomiDesktop.exe` — no Java installation required.

![Suwayomi Desktop — Library & Update Report](screenshots/suwayomi-desktop-1.png)

---

## ⚡ Suwayomi-Server vs. Suwayomi Desktop

| Feature | Suwayomi-Server (Default) | Suwayomi Desktop (This Fork) |
| :--- | :--- | :--- |
| **Architecture** | Background HTTP/GraphQL server + Web UI in browser | **100% Serverless Native App** (1 JVM process, 0 HTTP servers, 0 localhost ports) |
| **UI Style** | Web browser (`localhost:4567`) | **Komikku-inspired** native Compose Multiplatform Desktop UI |
| **Portability** | Requires server + browser | **Portable Windows `.zip`** with stripped minimal JRE (~201.5 MB download) |
| **Mass Migration** | Basic / client-dependent | **Komikku-style Migrate All** with source priority ordering (`↑`/`↓`) & Manual Search |
| **Desktop Reader** | Web-based reader | Gapless Webtoon, Double Page (+1 cover shift), Crop Borders, Full-Chapter Preload, Incognito |
| **Extension Updates** | Manual check | **Auto-check on startup** + notification banner + **Update All** |

---

## ✨ Features

### 📚 Library & Updates
* **Komikku-style Library:** Category tabs & manager, quick filters (`All`, `Unread`, `Downloaded`, `Ongoing`, `Completed`, `Started`), sorting (`Title`, `Unread`, `Chapter Count`, `Date Added`, Asc/Desc), grid density & compact/comfortable/list modes, and **Quick Play** button on covers.
* **Full Library Update & Smart Update:** Live progress bar with completed/error counters, persistent **Update Result Summary** across tabs, Komikku-style **Error Log Dialog** (`Error` & `Completed` tabs), one-click **Open `.txt` Error Log**, **Retry Failed Only**, and **Smart Update** options (skip Completed / Unread / Not Started).
* **Updates & History:** Unlimited recent updates organized into horizontal **Day Tabs** (*Today*, *Yesterday*, by date, *All*) with collapsible per-manga dropdowns, plus full Reading History.

### 🧭 Browse, Extensions & Mass Migration
* **Android `.apk` Extension Support:** Add Mihon/Komikku-compatible extension repositories (`index.min.json`), browse with extension icons, install/uninstall/update, **Auto-check extension updates on startup** with notification banner & badge, and **Update All Extensions** in one click.
* **Per-Extension Settings & Filters:** Supports all 5 Android preference types (`Switch`, `CheckBox`, `EditText`, `List`, `MultiSelectList`) and full per-source `FilterList` search.
* **Global Search:** Search across all installed sources simultaneously.
* **Mass Migration (Migrate All) ala Komikku:** Select target sources, **reorder source priority (`↑`/`↓`)**, choose auto-selection criteria (`Highest Chapter Number`, `Most Chapters`, `Latest Update`, `First Match`), preview latest/highest chapters before migrating, switch candidates, or use **Manual Search** with custom/alternate titles.

### 📖 Desktop Reader
* **Reading Modes:** Webtoon (**Seamless 0dp** gapless mode + **Auto-Scroll** 1x/2x/3x), Single Page (`LTR` / `RTL`), and Double Page Spread (`2H LTR` / `2H RTL` + **Shift +1 Cover Offset**).
* **Crop Borders (ON/OFF):** Automatic white/black margin cropping with safety guards, toggleable in both Reader quick settings and Settings → Reader.
* **Configurable Preload:** Preload `3`, `5`, `10`, `20` pages ahead, or **All Chapter Pages** in the background with live preload progress.
* **Visual & Comfort Controls:** `Ctrl + Mouse Wheel` smooth zoom (`50%–250%`), Brightness dimmer, Warm/Sepia tint, Fullscreen (`F11`), Save Page (original PNG/WebP/JPG/GIF quality), and **Incognito Mode**.

### 🔗 Tracking, Backup & Network
* **Tracker Sync (HP ↔ PC):** Built-in support for **AniList**, **MyAnimeList**, **Kitsu**, **MangaUpdates**, **Shikimori**, **Bangumi**, etc. (OAuth & credential login in *Settings → Tracking*, bind/sync/update directly from Manga Detail).
* **Scanlator Filter:** Filter chapters by scanlation group on Manga Detail pages.
* **`.tachibk` Backup & Restore:** Full export & import compatible with Mihon / Komikku / Tachiyomi backups, plus scheduled Auto-Backup.
* **Network & WebView:** Embedded **Chromium (JCEF) WebView** with automatic cookie sync, **DNS over HTTPS (DoH)** (`Cloudflare`, `Google`, `AdGuard`, `Quad9`), **Custom User-Agent** presets, **Clear Cookies**, SOCKS5 Proxy, and FlareSolverr support.
* **Multi-Language UI & Source Filters:** 7 UI languages (**English (Default)**, Bahasa Indonesia, 日本語, Español, Português, 한국어, 简体中文) + Source/Extension language filter.
* **Komikku Themes:** 7 color presets (*Komikku Blue*, *Midnight Dusk*, *Strawberry Daiquiri*, *Tako*, *Teal & Turquoise*, *Lavender*, *Monochrome*) × 3 modes (*Dark*, *Pure Black AMOLED*, *Light*).

---

## ⌨️ Reader Keyboard Shortcuts

| Key | Action |
| :--- | :--- |
| `←` / `→` or `Space` | Previous / Next page (or scroll in Webtoon mode) |
| `↑` / `↓` / `PageUp` / `PageDown` | Scroll / navigate pages |
| `[` / `]` | Previous / Next chapter |
| `Ctrl + Scroll` / `+` / `-` / `0` | Zoom In / Out / Reset 100% |
| `F11` | Toggle Fullscreen |
| `H` | Hide / Show Reader toolbar |
| `Esc` | Close Reader |

---

## 🚀 Quick Start (Portable Windows Release)

1. Go to the **[Releases](../../releases)** page and download `SuwayomiDesktop-v1.0.0-windows-x64-portable.zip`.
2. Extract the `.zip` archive anywhere on your PC.
3. Run **`SuwayomiDesktop.exe`**.
4. Open **Browse → Extensions** to add an extension repository (`index.min.json` — see [Wotaku.wiki](https://wotaku.wiki/) for community repositories), or import your existing `.tachibk` backup in **Settings → Data & Backup**.

---

## 🛠️ Building from Source

### Requirements
* **JDK 21** (e.g. Eclipse Temurin 21)
* Windows x64 (for Windows portable bundle)

### Commands
```powershell
# Run in development mode
.\gradlew.bat :desktop:run

# Build self-contained portable Windows distribution (minimal JRE)
.\gradlew.bat :desktop:createDistributable
```
The portable output is generated at:
`desktop/build/compose/binaries/main/app/SuwayomiDesktop/SuwayomiDesktop.exe`

---

## ❓ Frequently Asked Questions (FAQ)

### Is there a native Windows desktop app for Suwayomi without running a browser or local server?
Yes. **Suwayomi Desktop** embeds Suwayomi-Server's Kotlin/JVM core directly inside a single native Compose Multiplatform Desktop application — there is no background HTTP server, no `localhost` port, and no browser tab required.

### Can I import my Mihon, Komikku, or Tachiyomi backup on Windows PC?
Yes. Export a `.tachibk` backup from Mihon or Komikku on Android, then open **Settings → Data & Backup → Import Backup (`.tachibk`)** in Suwayomi Desktop to restore your library, categories, read progress, and history.

### Do I need to install Java (JDK/JRE) to run Suwayomi Desktop?
No. The portable Windows `.zip` release bundles a stripped minimal Java 21 runtime (~80 MB), so you only need to extract the archive and run `SuwayomiDesktop.exe`.

### How do I add manga sources and extensions?
Open **Browse → Extensions** and paste any Mihon/Komikku-compatible extension repository URL (`index.min.json`). See [Wotaku.wiki](https://wotaku.wiki/) for community-maintained repositories and [Mihon FAQ](https://mihon.app/docs/faq/) for extension troubleshooting.

### Can I sync my reading progress between Android (Komikku/Mihon) and Windows PC?
Yes. Go to **Settings → Tracking** to connect **AniList**, **MyAnimeList**, **Kitsu**, or **MangaUpdates**, then link individual manga from their detail page.

---

## 📚 Credits, Upstream Sources & Documentation

This project builds upon the work of the open-source manga reader community:

* **[Suwayomi-Server](https://github.com/Suwayomi/Suwayomi-Server)** — Core Kotlin/JVM engine, Android compatibility layer (`AndroidCompat`), extension loader, H2 database, updater, downloader, backup, and tracker implementations.
* **[Komikku](https://github.com/komikku-app/komikku)** — UI/UX design inspiration, theme presets, Mass Migration workflow, Library & Updates layout, and settings structure.
* **[Mihon](https://mihon.app/)** & **[Mihon FAQ / Docs](https://mihon.app/docs/faq/)** — Upstream Android manga reader ecosystem, `.tachibk` backup format, Smart Update behavior, and troubleshooting documentation.
* **[Wotaku.wiki](https://wotaku.wiki/)** — Community directory and guides for Mihon/Suwayomi extension repositories.
* **[Compose Multiplatform](https://github.com/JetBrains/compose-multiplatform)** & **[KCEF / JCEF](https://github.com/DatL4g/KCEF)** — Native desktop UI framework and embedded Chromium WebView.

---

## 📄 License

Licensed under the **Mozilla Public License 2.0 (MPL-2.0)**, following upstream [Suwayomi-Server](https://github.com/Suwayomi/Suwayomi-Server/blob/master/LICENSE).
