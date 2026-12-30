#!/usr/bin/env bash
set -euo pipefail

DEVICE="$ANDROID_SERIAL"
if [[ -z "$DEVICE" ]]; then DEVICE="emulator-5554"; fi
LOG_DIR="ci-artifacts"
mkdir -p "$LOG_DIR"

adb -s "$DEVICE" wait-for-device

capture_diagnostics() {
  local label="$1"
  echo "::group::Emulator diagnostics: $label"
  adb -s "$DEVICE" shell getprop sys.boot_completed 2>&1 || true
  adb -s "$DEVICE" shell getprop init.svc.bootanim 2>&1 || true
  adb -s "$DEVICE" shell pidof system_server 2>&1 || true
  adb -s "$DEVICE" shell service list 2>&1 || true
  adb -s "$DEVICE" logcat -b crash -d -t 300 2>&1 || true
  adb -s "$DEVICE" logcat -b system -d -t 700 2>&1 \
    | grep -Ei 'system_server|Watchdog|low.?memory|lmkd|FATAL EXCEPTION|PackageManager|PackageManagerService|ActivityManager' \
    | tail -n 160 || true
  echo "::endgroup::"
}

wait_for_boot() {
  local boot_completed=""
  for attempt in $(seq 1 180); do
    boot_completed="$(adb -s "$DEVICE" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
    if [[ "$boot_completed" == "1" ]]; then
      echo "Android boot property is complete."
      return 0
    fi
    sleep 5
  done
  echo "::error::Emulator did not report sys.boot_completed=1 within 15 minutes."
  capture_diagnostics "boot timeout"
  return 1
}

wait_for_android_services() {
  local stable=0
  local package_service="" settings_service="" system_server=""
  for attempt in $(seq 1 90); do
    package_service="$(adb -s "$DEVICE" shell service check package 2>&1 || true)"
    settings_service="$(adb -s "$DEVICE" shell service check settings 2>&1 || true)"
    system_server="$(adb -s "$DEVICE" shell pidof system_server 2>&1 || true)"
    if [[ "$package_service" == *"found"* \
      && "$settings_service" == *"found"* \
      && -n "$system_server" ]] \
      && adb -s "$DEVICE" shell cmd package list packages >/dev/null 2>&1; then
      stable=$((stable + 1))
      if [[ "$stable" -ge 3 ]]; then
        echo "Android package/settings services and system_server are stable."
        return 0
      fi
    else
      stable=0
    fi
    sleep 5
  done
  echo "::error::Android package services did not remain healthy for three consecutive checks."
  printf 'package service: %s\nsettings service: %s\nsystem_server: %s\n' \
    "$package_service" "$settings_service" "$system_server"
  capture_diagnostics "package service readiness failure"
  return 1
}

wait_for_boot
wait_for_android_services

run_instrumentation() {
  local attempt="$1"
  local logfile="$LOG_DIR/instrumentation-attempt-$attempt.log"
  echo "Starting connected instrumentation attempt $attempt (20-minute limit)."
  if timeout --signal=TERM --kill-after=60s 20m ./gradlew --console=plain :app:connectedDebugAndroidTest 2>&1 | tee "$logfile"; then
    # Gradle can exit successfully even when the emulator's PackageManager
    # disappears before APK installation. Treat zero/partial JUnit output as
    # an attempt failure so the controlled recovery branch can run.
    local test_count
    test_count="$(python3 - <<'PY'
import glob
import xml.etree.ElementTree as ET
count = 0
for path in glob.glob("app/build/outputs/androidTest-results/connected/**/*.xml", recursive=True):
    if "/TEST-" not in path:
        continue
    root = ET.parse(path).getroot()
    count += int(root.attrib.get("tests", "0"))
print(count)
PY
)"
    if [[ "$test_count" -ne 5 ]]; then
      echo "::error::Instrumentation attempt $attempt produced $test_count tests; expected exactly 5."
      return 1
    fi
    return 0
  else
    local status=$?
    if [[ "$status" -eq 124 ]]; then
      echo "::error::Instrumentation attempt $attempt exceeded its 20-minute limit." | tee -a "$logfile"
    fi
    return "$status"
  fi
}

if run_instrumentation 1; then
  instrumentation_status=0
else
  instrumentation_status=$?
fi

if [[ "$instrumentation_status" -ne 0 ]] \
  && grep -Eqi "Can't find service: package|Failure calling service package|Broken pipe \\(32\\)|Instrumentation run failed due to failed to attach|failed to attach|exceeded its 20-minute limit" \
    "$LOG_DIR/instrumentation-attempt-1.log"; then
  echo "::warning::Emulator instrumentation could not attach to the test process or exceeded its bounded attempt. Capturing diagnostics and performing one controlled emulator recovery."
  capture_diagnostics "package service lost or instrumentation attempt timed out"
  
  adb -s "$DEVICE" reboot || true
  adb -s "$DEVICE" wait-for-device
  wait_for_boot
  wait_for_android_services

  # Do not let an empty/partial first attempt contaminate the final JUnit gate.
  rm -rf app/build/outputs/androidTest-results/connected app/build/reports/androidTests/connected
  if run_instrumentation 2; then
    instrumentation_status=0
  else
    instrumentation_status=$?
  fi
fi

python3 - <<'PY'
import glob
import sys
import xml.etree.ElementTree as ET

paths = sorted(glob.glob("app/build/outputs/androidTest-results/connected/**/*.xml", recursive=True))
paths = [path for path in paths if "/TEST-" in path]
if not paths:
    print("::error::No instrumentation JUnit XML was generated.")
    sys.exit(1)

totals = {"tests": 0, "failures": 0, "errors": 0, "skipped": 0}
names = []
for path in paths:
    root = ET.parse(path).getroot()
    for key in totals:
        totals[key] += int(root.attrib.get(key, "0"))
    for case in root.iter("testcase"):
        names.append(f"{case.attrib.get('classname', '')}.{case.attrib.get('name', '')}")

print("Instrumentation JUnit totals:", totals)
print("Executed test cases:", *names, sep="\n  ")
if totals["tests"] != 5:
    print(f"::error::Expected exactly 5 instrumentation tests; executed {totals['tests']}.")
    sys.exit(1)
if totals["failures"] or totals["errors"] or totals["skipped"]:
    print("::error::Instrumentation tests did not all pass without skips.")
    sys.exit(1)
PY

if [[ "$instrumentation_status" -ne 0 ]]; then
  exit "$instrumentation_status"
fi
