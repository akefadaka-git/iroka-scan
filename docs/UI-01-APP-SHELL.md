# UI-01 — App Shell and Design System

## Scope

UI-01 replaces the static launcher placeholder with the first navigable IROKA SCAN workspace. It establishes the shared Material 3 design system, adaptive navigation, global feedback surfaces, and first-pass destination screens.

## Design decisions

- Light and dark color schemes are defined centrally in `ui/theme/Theme.kt`.
- System, Light, and Dark theme choices are persisted in application SharedPreferences.
- Navigation destinations are modeled centrally in `ui/navigation/AppDestination.kt`.
- Phone layouts use bottom navigation; wider layouts use a navigation rail.
- The navigation drawer remains available as a secondary route switcher.
- The top app bar provides workspace identity, global search entry, notifications feedback, and profile information.
- A shared Snackbar host and dialog host provide consistent user feedback.
- Material icons provide consistent navigation and action affordances.

## Destinations

1. Home — workspace introduction, scan entry, document metrics placeholders, recent-document empty state, quick access, and offline-first product positioning.
2. Scan — scan workspace entry with an explicit statement that camera capture is not active in UI-01.
3. Documents — library introduction and empty state; import/indexing is not represented as functional before its milestone.
4. Tools — categorized entry points with clear milestone availability messages.
5. Vault — security placeholder that explicitly warns that vault storage, encryption, and authentication are not active.
6. Settings — persistent theme selector and truthful availability messaging for localization, AI, privacy, and app information.

## Capability honesty

UI-01 does not add camera, OCR, PDF, encryption, local document database, or remote AI execution. The UI must not imply those services are operational. Camera permission is not requested by this milestone. No remote document transmission is performed.

## Validation

- Instrumented launch test verifies the workspace replaces the former centered text placeholder.
- Instrumented navigation test opens the Scan destination from the Home floating action.
- Existing unit tests and the Android CI workflow remain in place.
- Build, lint, unit tests, instrumented tests, and APK packaging are required before physical-device acceptance.

## Known follow-on work

- UI-02: local document data, import, document library behavior, and dashboard-backed metrics.
- UI-03: camera permission flow and capture session.
- UI-04–UI-11: enhancement, OCR, PDF, storage, vault, tools, and hybrid AI capabilities.
- UI-12: wider-screen and accessibility validation beyond the adaptive navigation foundation.
