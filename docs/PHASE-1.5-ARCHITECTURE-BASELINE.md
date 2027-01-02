# IROKA SCAN — Phase 1.5 Architecture Baseline

**Approved baseline:** 2026-12-29 · **Repository:** `akefadaka-git/iroka-scan` · **PR:** #2 (draft, unmerged)  
**Branch:** `feat/phase-01-smart-camera-capture`  
**Release rule:** no merge, release or deployment until all four stages, exact-SHA CI and physical-device acceptance pass.

## Product architecture

IROKA SCAN is a local-first document workspace built from distinct capture, document, editing and output workspaces over shared domain and infrastructure layers. Capture, review, editing and local export must work offline. Original source images are immutable; edits are non-destructive derivatives.

1. **App shell:** navigation, theme, permissions, accessibility, settings and diagnostics.
2. **Capture workspace:** Camera, live edge detection, capture quality, lighting and camera controls.
3. **Document workspace:** document sessions, Page List, Page Preview, document review and library.
4. **Editing workspace:** crop, perspective correction, rotation, image enhancement and edit history.
5. **Output workspace:** PDF/JPEG export, validation, local save and Android sharing.
6. **Shared document engine:** domain models, imaging, detection, processing, persistence, OCR and export interfaces.
7. **Local-first storage/security:** immutable originals, edit recipes, rendered derivatives, thumbnails, metadata and database.

Feature UI depends on domain contracts/use cases rather than concrete camera, database or imaging implementations.

## Screen inventory

### Capture workspace
- **Camera:** full live preview, four-corner overlay, detection guidance, permanently visible manual Scan, auto-capture toggle, capability-aware flash/torch, lighting profiles, import and Page List access.
- **Capture assistance:** initializing, searching, partial edges, detected, unstable, low light, blur warning, auto-ready and auto-timeout.
- **Capture settings:** resolution, quality, sensitivity, delay, alignment grid, haptics/sound and defaults.

Manual capture remains available when auto-capture is disabled, times out, detection is uncertain or no boundary exists. Quality signals distinguish hard blockers from advisory warnings. A warning does not automatically disable auto capture if the frame remains usable. Flash/torch is active only when supported.

### Document workspace
- **Page List:** separate route with thumbnails, page numbers, selection, reorder, retake, rotate, delete, Add Page and Finish/Review.
- **Page Preview:** separate full-page review view, original/processed distinction, retake/edit/delete/rotate actions. It is not the Editor and must remain accessible as its own route.
- **Document Review:** page order/count, missing or low-quality warnings, title/type/page-size metadata and continue-to-edit/export.

### Editing workspace — full editor, not a preview-only screen
The Editor is a distinct, functional editing workspace. Page Preview remains a separate read/review route; it must never be substituted for, removed in favor of, or relabeled as the Editor.

- **Live canvas:** large, continuously updated page preview; every adjustment is reflected immediately. Provide fit-to-page / fit-to-width, zoom and before/after comparison.
- **Crop and geometry:** freeform crop with draggable edges/corners, crop presets and aspect ratios, auto-crop, perspective correction, straighten, rotate in 90° and fine increments, horizontal/vertical flip, and reset/restore.
- **Resize and output geometry:** resize by pixels, percentage or physical dimensions; selectable output resolution/DPI; preserve aspect ratio by default and show resulting dimensions.
- **Color and image tuning:** Original, Color, Grayscale, Black & White, Document and Whiteboard modes; brightness/exposure, contrast, saturation, highlights, shadows, sharpness and denoise controls; values must be adjustable and reflected in the live preview.
- **Paper and page setup:** A0, A1, A2, A3, A4, A5, A6, Letter, Legal, Executive and Custom; portrait/landscape; show page dimensions and fit/crop behavior in the preview.
- **Advanced workflow:** undo, redo, reset, compare with original, per-page edit state, and versioned edit recipes. Multi-page batch application can be added after single-page operations are reliable.
- **Non-destructive invariant:** the captured original remains immutable. Editor changes are stored as an edit recipe and rendered preview/derivative; never overwrite the source JPEG.
- **Usability:** editing controls are grouped into discoverable tool sections (Crop, Adjust, Color, Resize, Paper, More), remain reachable without hiding the live canvas, and support compact phone layouts and accessibility labels.

### Output and management
- **Export:** PDF/JPEG, paper size/orientation, resolution/compression, color mode, local save, Android share sheet, progress and recoverable errors.
- **Documents Library:** recent, folders, search, sort/filter, grid/list, rename, move, merge/split, bulk delete and restore.
- **Import:** Android Photo Picker/system picker, multiple images, PDF import, optional auto-crop and review.
- **Settings/Diagnostics:** capture, processing, storage, privacy/permissions, theme, accessibility, diagnostics, About and tutorials.

## Camera interaction contract
- Scan remains visible without scrolling; the preview occupies remaining viewport height.
- Flash/torch is capability-aware and reports unsupported hardware.
- Lighting profiles (Auto, Daylight, Night, Indoor, Outdoor, Document Desk) adjust supported controls and provide guidance; they do not promise physical scene correction.
- Adaptive assessment considers brightness, contrast, glare, noise, edge confidence and device capability.
- Analysis uses latest-frame-only backpressure; avoid full-resolution bitmap retention, decode sampled thumbnails and release camera resources with lifecycle.
- One-shot latch/cooldown prevents duplicate automatic captures.

## Stage 1 implementation notes (current branch baseline)

- Camera, Page List and Page Preview are distinct in-feature routes; Add Page opens Camera directly and approval returns to Page List. These destinations must remain intact when transient app chrome auto-hides.
- Camera controls are hosted in a fixed preview overlay; the camera root does not use a vertical scroll container, and the preview takes the remaining viewport height.
- Header and navigation are transient app chrome: auto-hide/reveal them on inactivity and user interaction without removing, bypassing, or merging the Camera, Page Preview, Page List or Editor destinations.
- Automatic capture eligibility is distinct from the presence of advisory quality warnings. Current initial thresholds are sharpness ≥ 0.022, glare ratio ≤ 0.12, mean exposure 0.10–0.96 and boundary confidence ≥ 0.48. These are heuristics requiring physical-device calibration, not universal image-quality guarantees.
- Severe blur, glare, exposure and unreliable boundary remain automatic-capture blockers. Manual capture remains independently available when the camera is ready.
- Regression tests cover advisory-warning tolerance and severe-quality rejection.

## Capture eligibility model
Keep document presence, boundary completeness/confidence, frame stability/jitter, sharpness/blur, exposure/glare, motion, capture eligibility, cooldown/latch and failure recovery independent. Mild quality warnings are advisory; severe blur, glare, exposure and unreliable boundaries remain auto-capture blockers. Manual capture is never gated by automatic eligibility and may save a full frame without a detected boundary, with an explicit warning.

## Navigation graph
```text
Home → New Scan → Camera → Pending Capture Preview → Approve → Page List
Page List → Add Page → Camera
Page List → Select Page → Page Preview → Editor → Page Preview
Page List → Document Review → Export → Saved Document
Camera → Retake → Pending Capture Preview
```
Add Page opens Camera directly. Approval adds exactly one page and returns to Page List. Page Preview and Editor are separate routes. Back returns to the previous logical screen. Stage 2 makes sessions durable across process death/app restart. Pending captures must be recoverable or safely discarded without damaging approved pages.

## Domain model contracts
- **Document:** ID, title, created/updated timestamps, status and page count.
- **Page:** ID, document ID, ordered index, rotation and source asset ID.
- **ImageAsset:** ID, immutable original path/URI, dimensions, MIME and checksum.
- **EditRecipe:** crop, rotation, perspective, filters, adjustments and revision.
- **CaptureMetadata:** lighting profile, exposure, camera and capture time.
- **QualityReport:** sharpness, glare, exposure, boundary confidence and warnings.
- **ExportJob:** format, settings, progress, result and failure details.
- **DocumentFolder:** ID, name and parent.
- **OcrResult:** page ID, language, recognized text and confidence.

Never overwrite original JPEG. Keep source, recipe, preview derivative, rendered final and export separate.

## Package direction
```text
com.iroka.scan/
├── app/ (navigation, shell, permissions)
├── core/ (camera, imaging, detection, processing, storage, database, export, accessibility)
├── feature/ (home, capture, page-list, page-preview, document-review, editor, library, import, export, settings, diagnostics)
└── domain/ (model, repository, usecase)
```

## Controlled delivery stages

### Stage 1 — Camera and navigation
Camera-first layout, fixed manual Scan, boundary overlay, lighting/flash capability handling, separate Camera/Page List/Page Preview/Editor routes, capture → preview → approve → Page List and Add Page → Camera. Test auto-capture recovery, manual capture with/without detection, route transitions, ordering and duplicate approval. Camera controls never require scrolling.

### Stage 2 — Durable document sessions
Database/repository-backed Document/Page/ImageAsset records, immutable originals, thumbnails, metadata, ordering, pending-capture recovery and process-death restoration. Verify checksums, no duplicate/orphaned assets and restoration after app restart.

### Stage 3 — Non-destructive editor
Crop/perspective/rotation and enhancement as versioned recipes. Preview, undo/redo/reset, source preservation, geometry/output validation and memory/performance checks.

### Stage 4 — Export
PDF/JPEG adapters, physical page size/orientation, compression/color settings, local save and Android sharing. Validate page count, dimensions, readability, checksums and failure recovery.

## Quality and privacy properties
Reliability (no page loss), responsiveness (fixed camera controls), bounded memory, lifecycle safety, offline operation, local privacy by default, TalkBack/accessibility, adaptable phone/tablet layouts, Amharic/Ethiopic-script readiness for OCR/naming, and diagnostics that never log document pixels, OCR text or sensitive filenames.

## Release gates
1. Exact-SHA CI: build, lint, unit/JUnit evidence, APK integrity and emulator instrumentation.
2. Physical acceptance on Samsung Galaxy A16 4G (SM-A165F, Android 17/API 37): bright/indoor/low-light capture, flash capability, manual capture with/without detection, repeated auto capture, retake/approve/Add Page, background/foreground and Stage 2 session restoration.
3. Inspect exact-SHA logs, test reports, artifacts and APK SHA-256.
4. Record physical-device acceptance separately from emulator results.
5. Keep PR #2 draft and unmerged until all four stages and all acceptance gates are explicitly accepted. No release/deployment without separate authorization.
