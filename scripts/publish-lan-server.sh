#!/usr/bin/env bash
set -euo pipefail
curl --noproxy '*' --retry 10 --retry-delay 1 --retry-connrefused --max-time 2 \
    --fail --silent --show-error http://127.0.0.1:8080/health >/dev/null
exec avahi-publish-service --no-fail "${AIRCRAFTWAR_SERVICE_NAME:-AircraftWar Plus}" _aw26-kuma._tcp 8888
