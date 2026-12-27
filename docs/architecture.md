# IROKA SCAN — Android Architecture Baseline

**Status:** Architecture baseline; implementation not yet started  
**Repository:** `akefadaka-git/iroka-scan` (public, independent repository)  
**Product direction:** Offline-first, privacy-first Android document scanner

## 1. Architectural goals

1. Capture documents reliably on supported Android devices, including low-connectivity environments.
2. Keep capture, image enhancement, OCR, organization, viewing, and PDF export usable without a network connection.
3. Preserve original captures; edits and enhancement operations must be non-destructive and reproducible.
4. Make OCR and image-processing engines replaceable behind stable interfaces.
5. Keep personal documents local by default and make every export, share, backup, or remote integration explicit.
6. Keep IROKA ecosystem integration optional and isolated from the core scanning workflow.
7. Support accessible, responsive UI and Amharic/English localization from the first implementation stage.

## 2. Technology direction

- **Language/build:** Kotlin, Gradle Kotlin DSL, version catalog, reproducible dependency resolution.
- **UI:** Jetpack Compose, Material 3, Navigation Compose, lifecycle-aware state collection.
- **Camera:** CameraX with lifecycle-bound use cases and runtime permission handling.
- **Concurrency:** Coroutines and Flow; structured concurrency and explicit dispatcher boundaries.
- **Persistence:** Room for document metadata and relationships; app-private files for image/PDF assets; DataStore for preferences.
- **Background work:** WorkManager for durable, deferrable jobs such as OCR queues, thumbnail generation, and export retries.
- **Dependency injection:** Hilt or another AndroidX-compatible DI approach, selected and pinned during project bootstrap.
- **Testing:** JUnit, coroutine test utilities, AndroidX test, Compose UI tests, and instrumentation tests.
- **Quality:** Android Lint, Kotlin formatting/static analysis, dependency verification, and CI build/test checks.

Exact Android Gradle Plugin, Kotlin, Compose BOM, compileSdk, targetSdk, minSdk, CameraX, Room, and OCR engine versions are intentionally not asserted here. Select a mutually compatible, currently supported set at bootstrap and record it in the version catalog and build documentation.

## 3. Logical architecture

Use a feature-oriented, layered architecture with unidirectional data flow:

```
Compose UI (screens, navigation, design system)
                 |
       ViewModels / UI state
                 |
        Domain use cases
                 |
      Domain repository APIs
                 |
       Data implementations
       /       |       \
    Room   File store  WorkManager
                 |
       Platform / engine adapters
   CameraX | OCR | image processing | PDF
                 |
       Optional integration boundary
              IROKA
```

- UI renders immutable state and emits user intents.
- ViewModels coordinate screen-level state and call domain use cases.
- Domain owns business rules, entities, repository contracts, and use cases; it must not depend on Android UI or concrete storage engines.
- Data implements repository contracts and coordinates metadata, files, and background work.
- Platform adapters isolate Android APIs and third-party engines.
- Optional integrations must not be required to compile or use the offline scanning core.

## 4. Proposed module boundaries

Start with a small buildable foundation. Split modules only when boundaries are stable and the split provides real isolation or build benefits.

| Module | Responsibility |
|---|---|
| `:app` | Application class, DI composition root, top-level navigation, app configuration |
| `:core:common` | Result/error types, dispatchers, shared primitives |
| `:core:designsystem` | Theme, typography, reusable Compose components |
| `:core:database` | Room database, entities, DAOs, migrations |
| `:core:datastore` | User preferences and settings persistence |
| `:core:security` | Local security policy, sensitive-data handling, export safeguards |
| `:domain` | Document models, repository contracts, use cases |
| `:data` | Repository implementations, file/metadata coordination |
| `:feature:onboarding` | First-run guidance and permission education |
| `:feature:library` | Document list, folders/tags, search, sorting |
| `:feature:scanner` | Camera preview, capture flow, page detection |
| `:feature:editor` | Crop, rotate, reorder, filters, page operations |
| `:feature:viewer` | Document and page viewing |
| `:feature:export` | PDF creation, export destinations, share intents |
| `:feature:settings` | Language, storage, privacy, accessibility, diagnostics |
| `:camera` | CameraX adapter and capture abstractions |
| `:image-processing` | Geometry, perspective correction, enhancement pipeline |
| `:ocr:api` | OCR interfaces, language/result models |
| `:ocr:engine` | On-device OCR engine adapters and model management |
| `:pdf` | PDF generation and validation |
| `:integration:iroka-api` | Optional, consent-gated IROKA integration contracts/adapters |
| `:core:testing` | Shared test fixtures and fakes |

The initial bootstrap may consolidate some boundaries into fewer Gradle modules. Preserve package/API boundaries so later extraction does not require redesign.

## 5. Core document and file model

- A **Document** is a logical collection with a stable ID, title, timestamps, and organization metadata.
- A **Page** references an immutable original capture plus zero or more derived render versions.
- A **ProcessingRecipe** records ordered operations and parameters (for example crop coordinates, rotation, and enhancement preset).
- An **OcrResult** records text, language, confidence where available, engine/model version, and page association.
- An **ExportArtifact** records generated output metadata and destination only where appropriate; do not retain external destination credentials.
- Metadata belongs in Room. Large image, thumbnail, OCR auxiliary, and PDF assets belong in app-private file storage, with database references and integrity checks.
- Use atomic writes, temporary files, and recoverable state transitions for multi-step operations. Never overwrite the only original capture during editing.

## 6. Primary workflows

### Capture
Permission education → CameraX preview → capture → validate image → write original to app-private storage → persist page/document metadata → show review state.

### Enhancement and editing
Load original → apply deterministic recipe → render derived image → validate output → persist derived asset and recipe → allow undo/reprocessing without losing original.

### OCR
Queue page → check local engine/model availability → process on-device → persist text and engine metadata → expose search/select/copy. Network download of optional models must be explicit and never block baseline offline operation.

### PDF export
Select document/pages → configure page size and quality → render from selected page versions → generate temporary PDF → validate page count/readability → atomically publish through Android Storage Access Framework or user-selected share target.

### Organization and search
Persist folders/tags/title metadata locally. Search OCR text and document metadata locally. Define indexing and deletion behavior so removed documents do not leave orphaned files or stale search records.

## 7. Offline, privacy, and security requirements

- Core scanning, editing, library, OCR (when local model is installed), and PDF export must not require account sign-in or network access.
- No document image, OCR text, or PDF is uploaded by default.
- Request only necessary runtime permissions; prefer Storage Access Framework and scoped storage over broad storage permissions.
- Keep document assets in app-private storage unless the user explicitly exports them.
- Use Android Keystore-backed encryption only where the threat model and lifecycle are clearly defined; do not invent custom cryptography.
- Exclude document contents, OCR text, and file paths from analytics, crash logs, and diagnostic reports.
- Remote IROKA calls require a clear user action, consent, data disclosure, and a reviewable payload. The integration must be independently disableable.
- Deletion must remove database records and associated managed assets, with safe handling for in-progress jobs and exported copies outside app control.

## 8. OCR and language strategy

- Define an engine-neutral OCR API before selecting a concrete engine.
- Prioritize Amharic (Ethiopic script) and English; evaluate mixed-language pages, punctuation, numerals, low-resolution images, skew, and varied lighting.
- Maintain a versioned, consent-cleared test corpus with ground-truth text. Measure character error rate and word error rate separately by language and capture condition.
- Do not advertise language support as complete based only on engine availability; require measured corpus results on representative Android hardware.
- Keep model licensing, redistribution rights, APK size, download size, and offline availability as explicit selection criteria.

## 9. Quality and testing strategy

- **Unit:** domain rules, recipes, OCR mapping, file naming, export planning, error handling.
- **Repository/integration:** Room migrations, file/database consistency, recovery after interrupted writes, deletion cleanup.
- **UI:** navigation, permission-denied states, accessibility semantics, empty/error/loading states.
- **Device:** camera lifecycle, rotation, low storage, background/foreground transitions, large multipage documents, process death.
- **OCR evaluation:** per-language corpus metrics and regression thresholds.
- **Security/privacy:** verify no implicit network transfer, sensitive-log leakage, or broad storage permission.
- **Release gate:** clean reproducible build, lint, unit/instrumentation tests, dependency/license review, and manual device acceptance.

## 10. Architectural decisions and open validation

| Decision | Baseline |
|---|---|
| Repository boundary | Separate public `iroka-scan` repository |
| Primary platform | Native Android |
| UI | Kotlin + Jetpack Compose + Material 3 |
| Runtime model | Offline-first; no mandatory account |
| Originals | Immutable, app-private by default |
| Metadata | Room |
| Preferences | DataStore |
| Durable jobs | WorkManager |
| Camera | CameraX |
| OCR | Engine-neutral API; Amharic + English priority |
| PDF | Local generation; user-controlled export |
| IROKA integration | Optional, consent-gated adapter |
| Version selection | Validate compatibility at bootstrap; pin exact versions |

Open validation before release: minimum supported Android version, target/compile SDK, device performance envelope, OCR engine and model licenses, encryption threat model, PDF library suitability, and accessibility/localization review.

## 11. Non-goals for the first foundation

- No cloud account or mandatory synchronization.
- No automatic upload or remote OCR.
- No dependency on IROKA availability.
- No destructive image editing.
- No claim of production-grade OCR accuracy before corpus evaluation.
- No premature microservice/backend architecture.

## 12. Bootstrap acceptance criteria

The architecture bootstrap is complete only when the repository contains a reproducible Android Studio/Gradle project that:
1. Syncs and builds from a clean checkout.
2. Launches a minimal Compose app on the selected minimum/target SDK configuration.
3. Has documented module ownership and dependency direction.
4. Includes baseline unit/UI test tasks and CI checks.
5. Contains no secrets and requests no unnecessary permissions.
6. Leaves camera, OCR, storage, and IROKA integrations behind testable interfaces.
