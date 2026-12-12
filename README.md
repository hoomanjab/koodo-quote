# Koodo Reader for Android — independent build

An Android reader project using the Koodo Reader **Kookit** rendering engine. The app keeps its library and reading data locally and has no 20-book or Pro subscription gate.

## Current implementation

- Local library import, search, sorting, collections and metadata editing
- Kookit-based reader integration for the formats supported by the pinned engine
- Reading position, nested contents, in-book search, highlights, notes and bookmarks
- Reading themes, font size, line spacing, margins, horizontal/vertical text layout and single/double/scroll modes
- User-imported TTF/OTF fonts
- System text-to-speech
- Configurable OpenAI-compatible translation, dictionary and reading assistant
- OPDS catalog browsing and downloads
- WebDAV backup upload and restore
- Markdown, CSV, HTML and plain-text export for notes and highlights
- Optional PIN lock for the local library
- Optional scanned-PDF OCR using a vision-capable model
- Local ZIP backup and restore, including books and imported fonts
- Integrated quote-card creator

Some Koodo features are still under development; this repository is not yet feature-complete with the official application.

## Build

GitHub Actions builds the Kookit bundle and Android APK. Open the Actions tab and select the latest **Build full Android reader APK** run. The APK is uploaded as the `Koodo-Android-Reader` artifact.

The build pins Kookit to commit `c0159d0235e40b263dd8bd8c9e70362518ba09ab`, downloads PDF.js `4.10.38`, and builds with JDK 17 / Gradle 8.5.

## Licensing

This project is distributed under **GNU AGPL v3 or later**. Kookit is also licensed under AGPL-3.0-or-later; its corresponding source is available at:

https://github.com/koodo-reader/kookit/tree/c0159d0235e40b263dd8bd8c9e70362518ba09ab

The workflow contains the reproducible build-time changes applied to Kookit's Rollup output path and PDF.js asset path. PDF.js is distributed under Apache-2.0; its license is included in the generated APK assets.
