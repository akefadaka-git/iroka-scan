# IROKA SCAN — Physical-device acceptance evidence

**Target:** Samsung Galaxy A16 4G · SM-A165F · Android 17 / API 37  
**Build under test:** record exact Git commit SHA, APK SHA-256, CI run URL, install timestamp and app version before testing.  
**Rule:** emulator results are not physical-device acceptance. Mark each row PASS only with the stated device evidence; otherwise use FAIL or NOT RUN.

## Capture environment record

- Device model / product: ____________________
- Android release / API level: ____________________
- Build fingerprint: ____________________
- App package / version: com.iroka.scan / ____________________
- Candidate commit SHA: ____________________
- APK SHA-256: ____________________
- CI run URL and artifact ID: ____________________
- Tester / date / local time: ____________________
- Camera permission state before test: ____________________
- Available flash unit (CameraInfo.hasFlashUnit): yes / no
- Available free storage: ____________________

## Required test matrix

For every test attach: screen recording or timestamped screenshots, relevant adb logcat excerpt, test action/result, and exact build SHA. Never include captured document contents in logs or evidence.

| ID | Test and steps | Expected result | Evidence to retain | Result |
|---|---|---|---|---|
| PD-01 | Install candidate; record adb shell getprop ro.product.model, ro.build.version.release, ro.build.version.sdk, and ro.build.fingerprint. | Device is SM-A165F, Android 17/API 37; package is com.iroka.scan. | Command output, APK SHA and install log. | NOT RUN |
| PD-02 | Clear app data only before initial permission test; launch Home, then enter New Scan. | Camera permission is requested on entering capture, not at unrelated app launch. | Screen recording and permission prompt screenshot. | NOT RUN |
| PD-03 | Grant permission; open Camera and hold still for 30 seconds. | Preview starts, remains stable, no crash or frozen surface. | Recording; logcat CameraX/provider errors filtered by timestamp. | NOT RUN |
| PD-04 | Frame a flat page in bright light and move it slowly. | Edge overlay follows page without excessive flicker; confidence/status updates. | Recording showing page and overlay. | NOT RUN |
| PD-05 | Test Auto capture enabled, then disabled; manually tap Scan in both modes. | Automatic capture requires stability; manual Scan remains available regardless of auto mode or edge detection. | Two recordings and capture count. | NOT RUN |
| PD-06 | Capture a page and inspect review. | Pending preview displays; Retake and Approve controls are visible and usable. | Screenshot/recording. | NOT RUN |
| PD-07 | Enable torch if supported; leave Camera for pending review and Page List. | Torch is switched off on leaving Camera; unsupported devices do not show a false active torch state. | Before/after recording and capability output. | NOT RUN |
| PD-08 | Approve a captured page. | Exactly one page is added and navigation returns to Page List. | Recording; page count before/after. | NOT RUN |
| PD-09 | From Page List choose Add Page. | Camera opens directly. | Recording. | NOT RUN |
| PD-10 | Add two pages; retake the first; approve replacement. | Original first-page ID/order is retained; second approved page remains; only target source is replaced. | Before/after Page List screenshots and file inventory. | NOT RUN |
| PD-11 | Open Editor; rotate 90° twice, then Reset. | Display returns to original orientation; immutable source image checksum remains unchanged. | Recording, before/after source SHA-256. | NOT RUN |
| PD-12 | With at least one approved page and one pending capture, force-stop the app (adb shell am force-stop com.iroka.scan) and relaunch. | Pending review is shown first; approved pages remain recoverable; pending retake target is preserved. | Before/after recording, logcat, persisted session evidence. | NOT RUN |
| PD-13 | Repeat force-stop/relaunch with approved pages and no pending capture. | App opens Page List with same order, page IDs, rotation and original file paths. | Before/after Page List and source checksums. | NOT RUN |
| PD-14 | Repeat PD-12/PD-13 after device reboot. | Session state and files survive reboot; no duplicate/orphaned page appears. | Reboot timestamps, recording and file inventory. | NOT RUN |
| PD-15 | Repeat capture/review/approval for 10 consecutive pages; background/foreground during preview. | No page loss, duplicate approval, camera resource leak or navigation dead-end. | Recording, page count, filtered logs. | NOT RUN |
| PD-16 | Repeat capture in indoor, low-light, glare and off-angle conditions. | Manual capture remains possible; warnings accurately reflect quality; no silent document-content reconstruction. | Original sample hashes, recordings and quality state. | NOT RUN |

## Evidence collection commands

Run from a workstation with Android platform-tools and the device authorized:

\`\`\`bash
adb devices -l
adb shell getprop ro.product.model
adb shell getprop ro.build.version.release
adb shell getprop ro.build.version.sdk
adb shell getprop ro.build.fingerprint
adb install -r app-debug.apk
adb logcat -c
# Perform one test case, then:
adb logcat -d -v threadtime > physical-acceptance-logcat.txt
adb shell am force-stop com.iroka.scan
adb shell monkey -p com.iroka.scan 1
\`\`\`

For each source image, calculate SHA-256 before and after editing/rotation to confirm the original remains immutable. Redact personal data and do not upload document images unless explicitly authorized.

## Acceptance decision

- Passed: ____ / 16
- Failed: ____ / 16
- Not run: ____ / 16
- Open defects with reproduction steps: ____________________
- Reviewer / date: ____________________
- Decision: ACCEPT / REJECT / INCOMPLETE

A successful emulator workflow cannot change any NOT RUN physical test to PASS.
