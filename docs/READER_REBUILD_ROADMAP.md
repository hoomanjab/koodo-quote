# Reader rebuild roadmap

## Product direction

The EPUB reading canvas is the product's primary screen. The library, settings, and AI tools must support reading rather than compete with it. The reading surface should occupy nearly the entire display; controls appear on demand and disappear when the reader is idle.

Working brand: **Epilune**. This is a project codename, not a trademark clearance or final store listing decision.

Visual direction: ink black `#101014`, oxblood `#5B1424`, warm paper `#F2E5C9`, and brass `#C58A3A`. These colors belong to the app chrome and brand. They must never be forced onto book content; reading themes remain user-controlled.

## Implementation status

The existing branch contains an initial reader UI pass: tap zones and swipe navigation, auto-hiding chrome, contextual selection actions, and basic reading appearance controls. A GitHub Actions APK build for commit `991d8d3` completed successfully. This confirms that the project builds; it is not device-level validation.

The work below is planned and is **not yet implemented** unless explicitly marked above.

## Priority 1 — Reading surface

- Make the EPUB page the dominant full-screen surface.
- Support paginated and continuous-scroll modes.
- Implement reliable left/right/center tap zones and swipe gestures, with configurable actions.
- Hide reader chrome after a short idle period; keep it visible during interaction.
- Add a restrained page-turn transition and landscape two-page mode.
- Preserve the exact reading position when closing and reopening a book.

## Priority 2 — Typography and page appearance

- Per-book and global typography presets.
- Font family, imported fonts, size, weight, line height, paragraph spacing, indentation, letter spacing, margins, and text alignment.
- Paper, sepia, dark, and true-black themes plus custom foreground/background colors.
- Separate book CSS from user overrides; preserve emphasis, headings, links, and embedded styles.
- Correct RTL/LTR handling based on document language, with a user override.

## Priority 3 — Selection and annotations

- Native-feeling text selection handles and a contextual action menu.
- Highlights anchored to stable EPUB CFI/ranges, restored after reopening.
- Multiple highlight colors, attached notes, editing and deletion.
- A dedicated annotation browser with chapter and color filters.
- Export annotations and quotes to Markdown or another portable format.

## Priority 4 — Navigation and discovery inside a book

- Table of contents and chapter navigation.
- In-book search with next/previous result navigation.
- Bookmarks, reading-position scrubber, and navigation history.
- Footnotes, endnotes, internal links, and a page/section overview.

## Priority 5 — Library and file handling

- Android Storage Access Framework import and configurable folder scanning.
- Metadata and cover extraction, collections, tags, series, favorites, and duplicate handling.
- Continue-reading and recently-opened views.
- Keep library management visually secondary to the reader.

## Priority 6 — Speech, accessibility, and optional AI

- Android text-to-speech with playback controls, speed, voice, and sleep timer.
- Accessibility support and comfortable large-text behavior.
- Optional dictionary, translation, and AI actions from selected text; no persistent AI overlay.

## Priority 7 — Reliability and validation

- Test EPUB 2/3 structure, embedded fonts, images, SVG, tables, footnotes, links, RTL text, and malformed files.
- Verify annotation and reading-position persistence across app restarts.
- Test on real Android devices at different screen sizes and memory levels.
- Treat fixed-layout EPUB and scripted/multimedia EPUB support as explicit compatibility targets, not assumed features.

## Delivery order

1. Rebuild the reading surface and interaction model.
2. Finish typography and themes.
3. Make selection and annotation persistence reliable.
4. Add TOC, search, bookmarks, and in-book navigation.
5. Improve library and import workflows.
6. Add TTS, accessibility, and optional AI.
7. Run device-level regression and EPUB compatibility tests.
