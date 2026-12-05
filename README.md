# Koodo Quote

**Koodo Quote** is a cross-platform Persian RTL quote card generator built to work directly with **Koodo Reader**. Designed and co-built with **Gemini**, it lets you turn highlighted book passages into clean, publication-grade square quote cards with your book's title, author, and publisher automatically placed in the footer.

## Features

- **Direct Koodo Reader Integration (Desktop)**
  - Automatically detects the currently open book by checking Koodo Reader window titles, active process file descriptors (`/proc/<pid>/fd` on Linux), `recentBooks` in `config.json`/`sync.json`, `books.db`, and `notes.db`.
  - Automatically fills **Book Title**, **Author**, and **Publisher/Translator** in the card footer.
  - Grabs selected text directly via X11 `PRIMARY` selection (no `Ctrl+C` needed) or `CLIPBOARD` on Linux, and clipboard / latest Koodo highlight on Windows.
- **Native Android 7.0+ Integration**
  - Registers for `ACTION_PROCESS_TEXT` and `ACTION_SEND`, appearing directly in Android's text-selection popup menu and Share sheet inside Koodo Reader.
  - Works 100% offline; saves cards to `Pictures/FidiboQuotes` or shares directly.
- **Persian RTL Typography & Auto-Fit Sizing**
  - True Persian RTL justification (`PangoCairo` on Linux, Qt6 `QTextDocument` on Windows, `StaticLayout` on Android) with proper shaping and ZWNJ support.
  - Defaults to **1:1 Square** (`1080×1080`) and supports `4:5`, `9:16`, and auto-height cards.
  - Automatically scales font size and expands canvas dimensions (with no upper size limit) so long quotes always fit cleanly without clipping.
- **28 Solid Matte Literary Themes**
  - Curated, high-contrast solid palettes including Deep Crimson, Mallard Green, Lapis Navy, Espresso, Dark Olive, Charcoal, Sepia Paper, Ivory, Velvet Maroon, Persian Indigo, Prussian Blue, Petrol Blue, Deep Jade, Terracotta, and more.

---

## Installation & Usage

### Linux (Debian / Ubuntu / Linux Mint)
```bash
sudo apt install ./koodo-quote_1.0.0_all.deb
