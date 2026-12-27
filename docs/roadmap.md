# IROKA SCAN — Implementation Roadmap

**Status:** Planning baseline; implementation not started  
**Approach:** Small, verifiable increments. No release or deployment is implied by this roadmap.

## Delivery principles

- Keep the public `iroka-scan` repository independent from `iroka`.
- Preserve offline-first behavior and local document ownership.
- Establish a buildable foundation before adding feature complexity.
- Add one vertical slice at a time, with tests and device evidence.
- Pin dependency and SDK versions only after compatibility validation.
- Do not merge unreviewed work or claim feature completion without evidence.

## Phase 0 — Repository and architecture baseline

**Deliverables**
- Public repository and product README.
- Android architecture and implementation roadmap.
- Android-focused ignore rules.
- Agreed product boundaries, privacy principles, and initial module map.

**Acceptance**
- Documentation links resolve with exact path casing.
- Public repository visibility is intentional.
- Existing IROKA repository remains unchanged.

## Phase 1 — Android build foundation

**Deliverables**
- Gradle wrapper and Kotlin DSL build.
- Version catalog with pinned, mutually compatible plugin/dependency versions.
- Minimal Android application module and Compose Material 3 shell.
- Package/application identity, app label, launcher icon placeholder, and theme.
- Baseline unit and Compose UI test setup.
- Android Lint and CI build/test workflow.
- Build and local setup instructions.

**Acceptance**
- Clean checkout syncs and builds reproducibly.
- App installs and launches on a selected physical/emulator configuration.
- Unit and UI smoke tests pass.
- No secrets, unnecessary permissions, or implicit network behavior.
- CI evidence records commit SHA, workflow run, test results, and artifacts.

## Phase 2 — Core persistence and document library

**Deliverables**
- Domain document/page models and repository contracts.
- Room schema, DAO, and migration test baseline.
- App-private file store with atomic writes and integrity checks.
- DataStore settings.
- Library screen with empty state, document listing, sorting, and deletion.
- Recovery/cleanup behavior for orphaned assets and interrupted operations.

**Acceptance**
- Create, read, rename, and delete document metadata correctly.
- File/database consistency tests pass.
- Process restart preserves valid documents.
- Deletion removes app-managed assets without deleting unrelated files.

## Phase 3 — Camera capture

**Deliverables**
- CameraX adapter and lifecycle-aware preview.
- Permission education, grant/deny/permanent-denial handling.
- Capture, review, retake, and save flows.
- Rotation/orientation handling and original-image preservation.
- Basic device capability and low-storage error handling.

**Acceptance**
- Capture works across supported orientations.
- Camera lifecycle survives background/foreground transitions.
- Original capture is stored without destructive processing.
- Permission denial does not crash or trap the user.
- Device acceptance includes representative lighting and focus conditions.

## Phase 4 — Image editing and enhancement

**Deliverables**
- Crop and perspective correction.
- Rotate, reorder, and remove page operations.
- Grayscale, contrast, and document enhancement presets.
- Reproducible processing recipes and derived-image storage.
- Before/after preview and undo/reset.

**Acceptance**
- Original image remains recoverable after every edit.
- Recipe replay produces equivalent output within defined tolerance.
- Large image processing does not block the UI thread.
- Memory and storage limits are measured on target hardware.

## Phase 5 — OCR and search

**Deliverables**
- Engine-neutral OCR API and local adapter.
- Amharic and English model evaluation and packaging/download decision.
- Background OCR queue, progress, cancellation, and retry.
- Persisted OCR text and metadata.
- Local full-text search across document pages.

**Acceptance**
- OCR works without network after the required local model is available.
- Amharic, English, and mixed-language test corpus is evaluated.
- Character error rate and word error rate are reported by language.
- Model licenses, size, redistribution, and offline behavior are documented.
- Missing model and unsupported-language states are explicit.

## Phase 6 — PDF viewing and export

**Deliverables**
- Multipage PDF generation from selected page versions.
- Page size/orientation/quality settings.
- PDF preview and page-count validation.
- Android Storage Access Framework export and share intents.
- Export progress, cancellation, and recoverable failures.

**Acceptance**
- Exported PDF opens in independent PDF viewers.
- Page count, order, orientation, and readability are validated.
- Export does not modify originals.
- User explicitly selects export destination or share target.

## Phase 7 — Product completeness and accessibility

**Deliverables**
- Onboarding and contextual help.
- Amharic/English UI localization and typography review.
- Accessibility semantics, scalable text, contrast, and screen-reader checks.
- Settings for storage, language, privacy, and diagnostics.
- Performance, battery, storage, and large-document hardening.

**Acceptance**
- Main workflows are usable with TalkBack and large text.
- Localization is reviewed on-device, including Ethiopic-script rendering.
- Stress tests cover multipage documents, low storage, and process recreation.
- Privacy review confirms no sensitive content leaks into logs.

## Phase 8 — Optional IROKA ecosystem integration

**Deliverables**
- Isolated integration adapter and explicit enable/disable setting.
- Consent and disclosure UX for each remote processing action.
- User-reviewed payload and result handling.
- Clear offline fallback and error states.

**Acceptance**
- Core scanner builds and works when integration is absent or disabled.
- No document leaves the device without an explicit user action and consent.
- Integration failures cannot corrupt local documents.
- No credentials or tokens are committed to the repository.

## Phase 9 — Release readiness

**Deliverables**
- Release signing and secret-management procedure outside source control.
- Dependency/license/security review.
- Supported-device and Android-version matrix.
- Release notes, privacy disclosures, backup/deletion guidance, and support documentation.
- Signed release candidate and reproducible validation evidence.

**Acceptance**
- Clean release build, lint, unit, UI, instrumentation, and device checks pass.
- OCR language claims match measured results.
- Privacy and data safety disclosures match actual runtime behavior.
- No open blocker rated release-critical.
- Release is explicitly authorized; roadmap completion alone does not authorize publication.

## Cross-phase quality gates

Every phase must include:
- A scoped change set and clear acceptance criteria.
- Unit tests for domain behavior and regression tests for fixes.
- Static analysis and dependency/license review appropriate to the change.
- Exact commit SHA and CI run evidence.
- Device testing when camera, storage, lifecycle, performance, or UI behavior changes.
- Documented known limitations and a rollback/recovery approach for data-affecting work.

## Current progress

| Phase | State |
|---|---|
| 0 — Repository and architecture baseline | In progress; docs committed |
| 1 — Android build foundation | Not started |
| 2 — Core persistence/library | Not started |
| 3 — Camera capture | Not started |
| 4 — Image editing | Not started |
| 5 — OCR/search | Not started |
| 6 — PDF/export | Not started |
| 7 — Accessibility/completeness | Not started |
| 8 — IROKA integration | Not started |
| 9 — Release readiness | Not started |

**Next action:** Begin Phase 1 only after reviewing the architecture baseline and selecting the supported Android SDK/device compatibility envelope. No Android project files or workflows are created by this roadmap commit.
