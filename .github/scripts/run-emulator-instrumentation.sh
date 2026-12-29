#!/usr/bin/env bash
set -euo pipefail

adb wait-for-device

boot_ready=0
for attempt in $(seq 1 180); do
  boot_completed="$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
  if [[ "$boot_completed" == "1" ]]; then
    boot_ready=1
    break
  fi
  sleep 5
done

if [[ "$boot_ready" != "1" ]]; then
  echo "::error::Emulator did not report sys.boot_completed=1 within 15 minutes."
  adb shell getprop || true
  adb shell service list || true
  adb logcat -d -t 500 || true
  exit 1
fi

services_ready=0
for attempt in $(seq 1 60); do
  package_service="$(adb shell service check package 2>&1 || true)"
  settings_service="$(adb shell service check settings 2>&1 || true)"
  if [[ "$package_service" == *"found"* && "$settings_service" == *"found"* ]]; then
    services_ready=1
    break
  fi
  sleep 2
done

if [[ "$services_ready" != "1" ]]; then
  echo "::error::Android booted but package/settings services did not become ready."
  printf 'package service: %s\nsettings service: %s\n' "$package_service" "$settings_service"
  adb shell service list || true
  adb logcat -d -t 500 || true
  exit 1
fi

echo "Android boot and package/settings services are ready."
./gradlew --no-daemon :app:connectedDebugAndroidTest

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
if totals["tests"] != 3:
    print(f"::error::Expected exactly 3 instrumentation tests; executed {totals['tests']}.")
    sys.exit(1)
if totals["failures"] or totals["errors"] or totals["skipped"]:
    print("::error::Instrumentation tests did not all pass without skips.")
    sys.exit(1)
PY
