#!/usr/bin/env bash
set -euo pipefail

DEVICE="${ANDROID_SERIAL:-emulator-5554}"
EXPECTED_API_LEVEL="${EXPECTED_ANDROID_API_LEVEL:-34}"
LOG_DIR="ci-artifacts"
mkdir -p "$LOG_DIR"

adb -s "$DEVICE" wait-for-device

capture_diagnostics() {
  local label="$1"
  echo "::group::Emulator diagnostics: $label"
  echo "ADB state:"
  adb devices -l || true
  timeout 12s adb -s "$DEVICE" shell getprop ro.build.version.sdk 2>&1 || true
  timeout 12s adb -s "$DEVICE" shell getprop ro.build.version.release 2>&1 || true
  timeout 12s adb -s "$DEVICE" shell getprop sys.boot_completed 2>&1 || true
  timeout 12s adb -s "$DEVICE" shell getprop ro.product.cpu.abi 2>&1 || true
  timeout 12s adb -s "$DEVICE" shell pidof system_server 2>&1 || true
  timeout 12s adb -s "$DEVICE" shell service check package 2>&1 || true
  timeout 12s adb -s "$DEVICE" shell service check settings 2>&1 || true
  timeout 20s adb -s "$DEVICE" shell dumpsys meminfo 2>&1 | head -n 80 || true
  timeout 20s adb -s "$DEVICE" shell dumpsys activity processes 2>&1 | head -n 100 || true
  timeout 20s adb -s "$DEVICE" logcat -b crash -d -t 300 2>&1 || true
  timeout 20s adb -s "$DEVICE" logcat -b system -d -t 900 2>&1 \
    | grep -Ei 'system_server|Watchdog|low.?memory|lmkd|FATAL EXCEPTION|PackageManager|PackageManagerService|ActivityManager|Slow dispatch|Slow delivery' \
    | tail -n 220 || true
  echo "::endgroup::"
}

wait_for_boot() {
  local boot_completed=""
  for attempt in $(seq 1 300); do
    boot_completed="$(timeout 12s adb -s "$DEVICE" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
    if [[ "$boot_completed" == "1" ]]; then
      echo "Android boot property is complete."
      return 0
    fi
    sleep 5
  done
  echo "::error::Emulator did not report sys.boot_completed=1 within 25 minutes."
  capture_diagnostics "boot timeout"
  return 1
}

device_health_probe() {
  local state boot sdk package_service settings_service system_server packages
  state="$(timeout 12s adb -s "$DEVICE" get-state 2>/dev/null | tr -d '\r' || true)"
  [[ "$state" == "device" ]] || return 1

  boot="$(timeout 12s adb -s "$DEVICE" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
  sdk="$(timeout 12s adb -s "$DEVICE" shell getprop ro.build.version.sdk 2>/dev/null | tr -d '\r' || true)"
  [[ "$boot" == "1" && "$sdk" == "$EXPECTED_API_LEVEL" ]] || {
    echo "Health probe mismatch: boot_completed='$boot', api_level='$sdk', expected='$EXPECTED_API_LEVEL'."
    return 1
  }

  package_service="$(timeout 12s adb -s "$DEVICE" shell service check package 2>&1 || true)"
  settings_service="$(timeout 12s adb -s "$DEVICE" shell service check settings 2>&1 || true)"
  system_server="$(timeout 12s adb -s "$DEVICE" shell pidof system_server 2>/dev/null || true)"
  packages="$(timeout 20s adb -s "$DEVICE" shell cmd package list packages 2>/dev/null || true)"
  [[ "$package_service" == *"found"*     && "$settings_service" == *"found"*     && -n "$system_server"     && "$packages" == *"package:"* ]]
}

wait_for_android_services() {
  local stable=0
  for attempt in $(seq 1 60); do
    if device_health_probe; then
      stable=$((stable + 1))
      echo "Android device health probe $stable/3 passed (API $EXPECTED_API_LEVEL; ADB shell, package/settings services, package listing, and system_server responsive)."
      if [[ "$stable" -ge 3 ]]; then
        echo "Android emulator is healthy across three consecutive full probes."
        return 0
      fi
    else
      stable=0
      echo "Android emulator health probe failed; waiting for ADB/API/package services to recover."
    fi
    sleep 5
  done
  echo "::error::Emulator failed three consecutive full health probes for API $EXPECTED_API_LEVEL."
  capture_diagnostics "API/ADB/package service readiness failure"
  return 1
}

# Returns 0 for a clean seven-test pass, 10 for a genuine application test
# failure with all seven test cases executed, and 20 for incomplete or
# unavailable instrumentation (emulator/Gradle infrastructure failure).
analyze_junit() {
  python3 - <<'PY'
import glob
import sys
import xml.etree.ElementTree as ET

paths = sorted(p for p in glob.glob("app/build/outputs/androidTest-results/connected/**/*.xml", recursive=True)
               if "/TEST-" in p)
if not paths:
    print("::error::INFRASTRUCTURE_FAILURE: no instrumentation JUnit XML was generated.")
    sys.exit(20)

totals = {"tests": 0, "failures": 0, "errors": 0, "skipped": 0}
names = []
for path in paths:
    try:
        root = ET.parse(path).getroot()
    except (ET.ParseError, OSError) as exc:
        print(f"::error::INFRASTRUCTURE_FAILURE: unreadable JUnit XML {path}: {exc}")
        sys.exit(20)
    for key in totals:
        totals[key] += int(root.attrib.get(key, "0"))
    for case in root.iter("testcase"):
        names.append(f"{case.attrib.get('classname', '')}.{case.attrib.get('name', '')}")

print("Instrumentation JUnit totals:", totals)
print("Executed test cases:", *names, sep="\n  ")
if totals["tests"] != 7:
    print(f"::error::INFRASTRUCTURE_FAILURE: expected 7 application instrumentation tests, observed {totals['tests']}; this is not classified as an application assertion failure.")
    sys.exit(20)
if totals["failures"] or totals["errors"] or totals["skipped"]:
    print("::error::APPLICATION_TEST_FAILURE: all seven tests were discovered, but at least one assertion/test failed or was skipped.")
    sys.exit(10)
sys.exit(0)
PY
}

run_instrumentation() {
  local attempt="$1"
  local logfile="$LOG_DIR/instrumentation-attempt-$attempt.log"
  local gradle_status junit_status
  echo "Starting connected instrumentation attempt $attempt (20-minute limit)."
  set +e
  timeout --signal=TERM --kill-after=60s 20m ./gradlew --console=plain :app:connectedDebugAndroidTest 2>&1 | tee "$logfile"
  gradle_status=${PIPESTATUS[0]}
  set -e

  set +e
  analyze_junit
  junit_status=$?
  set -e

  if [[ "$junit_status" -eq 0 && "$gradle_status" -eq 0 ]]; then
    return 0
  fi
  if [[ "$junit_status" -eq 10 ]]; then
    return 10
  fi

  if [[ "$gradle_status" -eq 124 ]]; then
    echo "::error::INFRASTRUCTURE_FAILURE: instrumentation attempt $attempt exceeded its 20-minute limit."
  elif [[ "$gradle_status" -ne 0 ]]; then
    echo "::error::INFRASTRUCTURE_FAILURE: Gradle connected instrumentation exited $gradle_status without a complete seven-test JUnit result."
  fi
  return 20
}

mark_infrastructure_failure() {
  local reason="$1"
  printf '%s\n' "$reason" > "$LOG_DIR/INFRASTRUCTURE_FAILURE.txt"
  echo "::error::INFRASTRUCTURE_FAILURE: $reason"
}

wait_for_boot
wait_for_android_services

if run_instrumentation 1; then
  exit 0
else
  instrumentation_status=$?
fi

if [[ "$instrumentation_status" -eq 10 ]]; then
  echo "::error::Application instrumentation assertions failed; emulator infrastructure was not substituted for this result."
  exit 10
fi

echo "::warning::Instrumentation did not produce a complete seven-test result. Recovering the host ADB transport without rebooting the runner-managed AVD."
capture_diagnostics "first instrumentation attempt infrastructure failure"

# The prior runner-managed AVD reboot left ddmlib unable to read its API level.
# Restart only the host ADB server, reconnect to the same AVD, and fully verify
# API level plus shell/package responsiveness before allowing a retry.
adb kill-server || true
adb start-server
timeout 90s adb -s "$DEVICE" wait-for-device
if ! wait_for_boot || ! wait_for_android_services; then
  mark_infrastructure_failure "ADB/API/package-manager health checks failed after host-side ADB transport recovery; Gradle retry was correctly withheld."
  exit 20
fi

rm -rf app/build/outputs/androidTest-results/connected app/build/reports/androidTests/connected
if run_instrumentation 2; then
  exit 0
else
  instrumentation_status=$?
fi

if [[ "$instrumentation_status" -eq 10 ]]; then
  echo "::error::Application instrumentation assertions failed on the recovered, API-verified emulator."
  exit 10
fi

capture_diagnostics "second instrumentation attempt infrastructure failure"
mark_infrastructure_failure "Instrumentation could not complete all seven tests after one ADB-only recovery. See both attempt logs and emulator diagnostics; this is an infrastructure failure, not an application assertion result."
exit 20
