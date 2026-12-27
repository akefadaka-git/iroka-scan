# iroka-scan

IROKA SCAN is an offline-first Android document scanning application featuring multilingual OCR, intelligent document processing, PDF generation, image enhancement, document organization, and secure local storage, with optional integration into the IROKA AI ecosystem.

## Product principles

- **Offline first:** capture, enhancement, OCR, organization, and PDF export work locally.
- **Privacy by default:** documents remain on-device unless the user explicitly exports or shares them.
- **Independent product:** this repository owns the Android app; IROKA ecosystem integration is optional and isolated.
- **Non-destructive editing:** preserve original captures and represent enhancements as reproducible operations.
- **Multilingual:** Amharic and English are priority OCR languages; support is not considered complete until validated against a test corpus.

## Android technology direction

Kotlin, Gradle Kotlin DSL, AndroidX, Jetpack Compose, Material 3, CameraX, Room, DataStore, WorkManager, Coroutines/Flow, and dependency injection. OCR and image-processing engines will be replaceable adapters. Exact dependency versions and SDK levels will be pinned after compatibility validation.

## Target project structure

```text
app/                         Application shell and composition root
core/{common,database,datastore,designsystem,security,testing}/
domain/{model,repository,usecase}/
data/                        Repository implementations and data sources
feature/{onboarding,scanner,editor,library,viewer,export,settings}/
camera/                      CameraX adapter
image-processing/            Enhancement and document geometry
ocr/{api,engine}/             OCR contracts and on-device adapters
pdf/                         PDF generation and export
integration/iroka-api/       Optional IROKA integration boundary
docs/{architecture,roadmap}.md
```

Modules will be introduced incrementally; this is the target structure, not a claim that all modules already exist.

## Current status

Architecture and roadmap are committed. The initial Kotlin/Jetpack Compose Android application shell, Gradle project configuration, unit-test scaffold, and Android CI workflow have been added. Build and CI validation are still pending; no APK or release has been accepted.

- [Architecture](docs/architecture.md)
- [Implementation roadmap](docs/roadmap.md)
