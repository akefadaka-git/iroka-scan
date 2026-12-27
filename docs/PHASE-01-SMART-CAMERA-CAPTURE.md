# IROKA SCAN — Phase 1: Smart Camera Capture and Document Pipeline

**Status:** Engineering milestone specification  
**Baseline:** `197e9dee902a253e215ef11e7b6833b2d5974011` (`ui/ui-01-app-shell`)  
**Implementation branch:** `feat/phase-01-smart-camera-capture`  
**Scope:** Camera capture, document boundary detection, capture review, and forward-compatible contracts for paper sizing and image processing.

## Product direction

IROKA SCAN is a local-first, modular document workspace. It should combine the strongest practical capabilities of dedicated mobile scanner apps and desktop/web document suites without copying their limitations: fast capture, reliable geometry correction, rich editing, searchable content, multiple export formats, adaptive workspaces, and optional AI assistance with explicit user control.

The product must remain useful without a network connection. Camera capture, detection, basic correction, local file handling, and core exports must not depend on a remote AI service.

## Phase 1 outcomes

1. Camera preview and capture using a lifecycle-aware Android camera implementation.
2. Runtime camera permission UX, denial handling, no-camera fallback, and privacy disclosure.
3. Live document boundary detection with a confidence score and stable-corner tracking.
4. Automatic capture only when enabled by the user and the frame is stable; manual shutter always available.
5. Multi-page capture session with page ordering, retake, delete, rotate, and review.
6. A capture result represented independently of any fixed paper size or editor implementation.
7. Capture quality checks for blur, glare, low light, clipping, skew, and incomplete page boundaries.
8. A clean handoff into the Phase 2 page-setup contract and Phase 3 non-destructive image-edit pipeline.

## Architecture boundaries

Keep capture, geometry, page specification, image processing, document persistence, OCR, AI assistance, and export as separate replaceable modules. UI screens must depend on domain interfaces/use cases rather than concrete camera or image libraries.

Suggested package boundaries (adapt to the repository's existing package conventions):

- `feature/capture`: camera screen, capture controls, capture session state, permission UX.
- `core/camera`: camera provider and lifecycle adapter.
- `core/document`: document/page identifiers and immutable metadata.
- `core/geometry`: normalized quadrilateral, orientation, perspective transform contracts.
- `core/pagespec`: physical page dimensions and output canvas contract (Phase 2).
- `core/imaging`: non-destructive edit operations and render pipeline (Phase 3).
- `core/ai`: capability registry, local inference interface, consent and provenance.
- `core/export`: format-specific exporters and export validation (later milestone).

Use dependency injection or constructor-injected interfaces so implementations can be replaced without changing UI or document domain types.

## Core domain contracts

### CapturedPage

A captured page must preserve:

- stable page ID and capture-session ID;
- original image URI/reference (immutable source);
- capture timestamp and source dimensions;
- detected document quadrilateral in normalized source-image coordinates;
- detection confidence and quality warnings;
- camera metadata needed for diagnostics, excluding unnecessary personal data;
- current page specification reference (nullable until Phase 2 selection);
- ordered edit-operation list (initially empty);
- provenance for automatic, manual, and AI-assisted operations.

Never overwrite the original capture when applying crop, dewarp, enhancement, or AI edits.

### DocumentQuadrilateral

Represent four ordered corners in normalized coordinates `[0,1]` relative to the original image, with a documented winding order and top-left origin. Validate finite values, bounds, non-self-intersection, minimum area, and stable corner ordering. Include confidence and detector version separately from geometry.

The geometry contract must support perspective correction now and later local dewarping meshes for curved or wrinkled paper.

### PageSpecification (Phase 2 contract)

Represent width and height as integer micrometres or another exact physical unit; do not store floating-point centimetres as the canonical value. Provide conversion helpers for centimetres and PDF points. Include orientation, source preset/custom identity, and validation limits.

Initial preset requirements: A4 default, A3, A5, A6, Letter, Legal, portrait/landscape, and independently editable custom width/height in centimetres. The page specification controls output canvas and PDF physical dimensions; it must not distort the detected source crop.

### EditOperation (Phase 3 contract)

Use an ordered, versioned, non-destructive operation model. Initial operation types: crop, rotate, perspective transform, dewarp, exposure, contrast, white balance, grayscale, black-and-white threshold, denoise, sharpen, background cleanup, shadow reduction, and redaction. Store parameters, operation version, source/output dimensions, and provenance. Allow preview, reorder where valid, undo/redo, reset, and re-render from the immutable source.

## Capture experience and dynamic UI

Build the capture workspace as modular panels, not one fixed screen:

- top app bar: back, session title, help, settings;
- live camera viewport with detected-edge overlay and confidence/stability state;
- capture controls: shutter, auto-capture toggle, flash, camera switch, zoom, gallery import entry point;
- quick capture settings: document mode, color mode, timer, resolution/quality;
- page tray: thumbnails, selected-page state, reorder, retake, delete, add page;
- quality guidance: blur, glare, shadow, clipping, low light, boundary uncertainty;
- responsive adaptive layout: compact bottom controls, medium side panel, expanded inspector/filmstrip;
- accessible labels, keyboard/switch navigation where applicable, touch targets, and screen-reader status announcements.

Do not display controls as active unless their underlying capability is implemented. Disabled/future capabilities must be clearly labelled and must not fake success.

## Detection and correction behaviour

- Detect a page boundary in preview and on the captured high-resolution image; refine corners on the final image.
- Prefer stable geometry across frames to avoid flickering overlays.
- Provide a manual four-corner adjustment fallback whenever confidence is low.
- Automatically crop and perspective-correct only after confirmation or when the user's auto-correction preference permits it.
- Keep original and corrected previews available for comparison.
- Handle rotated, trapezoidal, off-centre, low-contrast, and partially shadowed pages.
- For wrinkled or curved pages, provide a later dewarp stage using local surface geometry rather than only a four-corner homography.

**Physical limitation:** A single photograph cannot reliably reconstruct text or paper detail hidden by deep folds, occlusion, motion blur, glare, or missing pixels. AI may estimate and smooth mild wrinkles, but must label generative reconstruction, preserve the original, and require preview/approval. It must not silently invent missing document content. For high-fidelity archival/legal documents, default to geometry correction and conservative enhancement, not generative replacement.

## Image quality and AI policy

Provide deterministic local controls first. AI features must be capability-gated and distinguish:

- deterministic enhancement (deskew, perspective, levels, denoise);
- local model assistance (page segmentation, dewarp estimation, cleanup);
- optional remote AI (disabled by default, explicit opt-in per operation, clear disclosure of data sent).

AI actions must be reversible, previewable, attributable, and never modify the original. Preserve an audit trail for redaction and generative operations. Redaction must be destructive in exported output, not merely a visual overlay.

## Future export contract

A common export pipeline must consume a document plus page specifications and edit-operation graph. Format adapters can be added independently:

- PDF: multipage, correct physical MediaBox/CropBox dimensions, orientation, metadata, compression, selectable OCR text layer where available.
- DOCX/Word: editable OCR text with layout-aware paragraphs/tables where feasible, plus optional embedded page images; disclose that complex layouts may not round-trip perfectly.
- Images: JPEG, PNG, and optionally TIFF/WebP; page-by-page or batch export, explicit resolution and color profile.
- Later: searchable PDF, plain text, and structured extraction formats.

Every exporter must validate output readability, page count, dimensions, and content consistency. Never claim that image-to-Word conversion is fully editable when OCR/layout reconstruction is uncertain.

## Acceptance criteria for Phase 1

1. Permission is requested only when the user enters camera capture.
2. Permission denial and permanent denial have clear recovery paths; no crash or dead-end.
3. Camera preview starts/stops with lifecycle and releases resources.
4. Live edge overlay is stable enough for practical framing and reports uncertainty.
5. Manual capture works regardless of automatic-capture state.
6. Auto-capture requires stable detection and quality thresholds; user can disable it.
7. Captured high-resolution image is retained as immutable source.
8. User can review, retake, rotate, delete, reorder, and add pages in a session.
9. Geometry output uses normalized ordered coordinates and has unit tests for validation.
10. Capture result can be passed to a page-spec provider and edit pipeline without changing the capture module.
11. Tests cover permission state, lifecycle, no detection, unstable detection, poor quality, rotation, multi-page ordering, and persistence handoff.
12. Physical-device tests cover camera startup, focus/exposure, low light, glare, motion, multiple page sizes, and sustained multi-page capture.

## Performance, privacy, and reliability requirements

- Avoid retaining full-resolution bitmaps in memory; use URI/file-backed intermediates and bounded processing.
- Do not upload captured documents by default.
- Use app-private temporary storage and clean abandoned capture sessions safely.
- Handle process death and interrupted sessions without corrupting originals.
- Provide configurable quality/resolution with sensible device-aware defaults.
- Benchmark on representative mid-range Android hardware before setting performance targets.
- Record diagnostics without logging document pixels, OCR text, or sensitive filenames.

## Explicit non-goals for Phase 1

Phase 1 does not claim to deliver final paper-size selection, full image editing, OCR, Word/PDF export, Vault, or AI dewarping. It must establish the stable interfaces those milestones will consume. Those features remain separate milestones with their own acceptance tests.

## Delivery gates

- Unit tests for geometry and capture-session state.
- Instrumented tests for camera permission and lifecycle.
- Build, lint, unit tests, and instrumented tests on GitHub Actions.
- APK artifact tied to the exact tested commit SHA.
- Physical-device acceptance before the milestone is marked complete.
- No merge or release based solely on a successful debug build.
