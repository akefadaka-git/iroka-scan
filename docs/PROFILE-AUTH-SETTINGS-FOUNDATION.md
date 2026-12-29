# IROKA SCAN — Profile, Local Authentication and Settings Foundation

## Scope

This increment adds a device-local account experience and expands the existing UI-01 theme system without changing the camera capture pipeline.

## Local account model

- Registration creates one local profile on the current installation.
- Login verifies the local email/passphrase pair while offline.
- Profile display name and email can be edited after authentication.
- The user can change the passphrase after confirming the current passphrase, and can sign out.
- The credential record is encrypted with AES-256-GCM using an Android Keystore key.
- The passphrase verifier is derived with PBKDF2-HMAC-SHA-256, a per-account random salt, and 120,000 iterations. The raw passphrase is never written to preferences.
- Account state is stored in app-private SharedPreferences. Android backup is disabled in the manifest.

## Explicit account boundaries

This is a local-device account, not a cloud identity. It does not provide email verification, cross-device sync, server sessions, remote password reset, account deletion, or recovery after app-data loss. The sign-in help screen explains that remote recovery is not configured. Do not describe the local profile as a verified online identity.

The local vault remains a separate security milestone and is not activated by this account feature.

## Visual system

- Twelve theme presets: System, Light, Dark, Neon, Futuristic, Aurora, Warm, sRGB Studio, Midnight, Ocean, Forest and Graphite.
- Theme choice persists locally and is applied through the central Material 3 theme.
- Outlined, Solid/Filled and Rounded navigation icon packs are selectable and persisted.
- The app uses Material Icons Extended as its vector catalogue.
- The settings hub uses native Compose gradients and geometric shapes for abstract theme previews; no external image service or remote image download is required.

## Modular settings domains

- Scanning and capture: current camera/page-review status and future OCR/quality preferences.
- Documents and files: future import, library, organization and export controls.
- Privacy and security: local account status, Keystore credential storage and vault boundary.
- Language and accessibility: current language and planned Amharic/contrast/motion work.
- Icons, illustrations and backgrounds: current vector/abstract foundations and the remaining pack/asset integration.

Settings content labels distinguish implemented behavior from planned modules. A visible category does not imply that its underlying scanner, OCR, file, vault or remote service is already operational.

## Validation

- Unit coverage verifies each primary destination exposes all three selectable icon variants.
- Android instrumentation exercises registration, encrypted local persistence, logout/login, profile editing and passphrase change.
- The emulator instrumentation gate expects four tests after adding the account lifecycle test.
- Build, lint, unit tests, instrumentation, APK integrity and physical-device acceptance are required before merge/release.

## Next implementation stages

1. Complete and validate durable document sessions and recovery after process death.
2. Add the non-destructive editor and export pipeline.
3. Build the actual document library, file operations, import/export and thumbnail pipeline.
4. Integrate multilingual OCR and configurable scanner preferences.
5. Add remote identity only behind an explicitly approved provider, consent model and backend security review.
6. Expand the icon and illustration catalogues into independently selectable, bundled packs.
