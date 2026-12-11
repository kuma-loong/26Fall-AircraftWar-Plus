#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
source scripts/env.sh

if [[ $# -ne 2 || ! "$1" =~ ^emulator-[0-9]+$ || ! "$2" =~ ^emulator-[0-9]+$ || "$1" == "$2" ]]; then
    echo '提供两台已启动的本机模拟器序列号，例如 emulator-5554 emulator-5556。' >&2
    exit 2
fi

export AIRCRAFTWAR_BIND=127.0.0.1
compose=(docker compose -p "aircraftwar-lab5-check-$$")
logs=$(mktemp -d)
cleanup() {
    "${compose[@]}" down --volumes
    rm -rf -- "$logs"
}
trap cleanup EXIT

bash scripts/build-server-image.sh
"${compose[@]}" up -d --wait --wait-timeout 30
python3 scripts/validation/check-network.py
bash scripts/android-build.sh assembleDebug assembleDebugAndroidTest -PaircraftwarHost=10.0.2.2

for serial in "$@"; do
    adb -s "$serial" install -r android/app/build/outputs/apk/debug/app-debug.apk
    adb -s "$serial" install -r android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
done

check_device() {
    local serial=$1 role=$2
    timeout 45 adb -s "$serial" shell am instrument -w -e mode "$role" \
        edu.hitsz.aircraftwarplus.test/edu.hitsz.aircraftwarplus.validation.Lab5Acceptance
}

check_device "$1" first >"$logs/first" &
first_pid=$!
check_device "$2" second >"$logs/second" &
second_pid=$!
wait "$first_pid" || true
wait "$second_pid" || true
cat "$logs/first" "$logs/second"
rg -q '^通过 first$' "$logs/first"
rg -q '^通过 second$' "$logs/second"

check_device "$1" upload | tee "$logs/upload"
rg -q '^通过 upload$' "$logs/upload"
check_device "$2" read | tee "$logs/read"
rg -q '^通过 read$' "$logs/read"

"${compose[@]}" up --force-recreate -d --wait --wait-timeout 30
check_device "$2" read | tee "$logs/restored"
rg -q '^通过 read$' "$logs/restored"

"${compose[@]}" stop
check_device "$1" local | tee "$logs/local"
rg -q '^通过 local$' "$logs/local"
check_device "$1" offline_upload | tee "$logs/offline_upload"
rg -q '^通过 offline_upload$' "$logs/offline_upload"
