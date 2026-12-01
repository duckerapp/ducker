#!/usr/bin/env bash
# Collect on a disposable phone AVD. The test clears the target app's data.
set -euo pipefail

cd "$(dirname "$0")/.."

serial=${1:-}
mode=${2:-}
if [[ ! $serial =~ ^emulator-[0-9]+$ || ( -n $mode && $mode != --dry-run && $mode != --collect-only ) || $# -gt 2 ]]; then
    echo "Usage: baselineprofile/generate.sh emulator-5556 [--dry-run | --collect-only]" >&2
    exit 2
fi

test_package=com.github.kr328.clash.baselineprofile
media=/sdcard/Android/media/$test_package
profiles=baselineprofile/build/intermediates/baselineprofiles/meta/nonMinifiedRelease
log=baselineprofile/build/air-profile-instrumentation.log
skip=(-x :baselineprofile:connectedMetaNonMinifiedReleaseAndroidTest
      -x :baselineprofile:collectMetaNonMinifiedReleaseBaselineProfile)

emu() { adb -s "$serial" "$@"; }

test "$(emu shell getprop sys.boot_completed | tr -d '\r')" = 1
abi=$(emu shell getprop ro.product.cpu.abi | tr -d '\r')
if [[ -z $mode ]]; then
    task_plan=$(./gradlew -Pabi="$abi" :app:generateMetaReleaseBaselineProfile "${skip[@]}" --dry-run)
    if grep -qiE '^:[^ ]*(connected|install|collect)' <<< "$task_plan"; then
        echo "The Gradle task graph still contains tasks that access devices." >&2
        exit 1
    fi
fi

./gradlew -Pabi="$abi" :app:assembleMetaNonMinifiedRelease :baselineprofile:assembleMetaNonMinifiedRelease

app_dir=app/build/outputs/apk/meta/nonMinifiedRelease
app_apk=$(python3 - "$app_dir" "$abi" <<'PY'
import json
import sys
from pathlib import Path

directory = Path(sys.argv[1])
abi = sys.argv[2]
metadata = json.loads((directory / "output-metadata.json").read_text())
apk, = (
    element["outputFile"]
    for element in metadata["elements"]
    if any(item["filterType"] == "ABI" and item["value"] == abi for item in element["filters"])
)
print(directory / apk)
PY
)
emu install -r "$app_apk"
emu install -r baselineprofile/build/outputs/apk/meta/nonMinifiedRelease/baselineprofile-meta-nonMinifiedRelease.apk
mkdir -p "$(dirname "$profiles")"
incoming=$(mktemp -d "$profiles.XXXXXX")
trap 'rm -rf "$incoming"; emu uninstall "$test_package" >/dev/null' EXIT
emu shell rm -rf "$media"

instrument_args=()
if [[ $mode == --dry-run ]]; then
    instrument_args=(-e androidx.benchmark.dryRunMode.enable true)
fi

emu shell am instrument -w -e class "$test_package.AirProfiles#collectProfiles" \
    -e androidx.benchmark.enabledRules baselineprofile "${instrument_args[@]}" \
    "$test_package/androidx.test.runner.AndroidJUnitRunner" | tee "$log"
grep -q '^OK (' "$log"

for profile in welcome-startup-prof subscribed-startup-prof air-tour-baseline-prof; do
    emu pull "$media/$profile.txt" "$incoming/$profile.txt"
    test -s "$incoming/$profile.txt"
done
rm -rf "$profiles"
mv "$incoming" "$profiles"

if [[ -z $mode ]]; then
    ./gradlew -Pabi="$abi" :app:generateMetaReleaseBaselineProfile "${skip[@]}"
else
    echo "Collected rules: $profiles"
fi
