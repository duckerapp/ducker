#!/usr/bin/env bash
# Run the Go core wrapper unit tests with the race detector and Android DNS stub overlay (F-204).
# Usage:
#   ./scripts/test-core-go.sh               # prepares patched Go sources, then runs the suite
#   ./scripts/test-core-go.sh --no-prepare  # reuse existing core/build/intermediates/patched-go
set -euo pipefail

root=$(cd "$(dirname "$0")/.." && pwd)
prepare=1
while [ $# -gt 0 ]; do
  case "$1" in
    --no-prepare) prepare=0; shift ;;
    -h|--help)
      sed -n '2,5p' "$0"
      exit 0
      ;;
    *)
      echo "test-core-go.sh: unknown option: $1" >&2
      exit 2
      ;;
  esac
done

if [ "$prepare" -eq 1 ]; then
  "$root/gradlew" --no-daemon :core:preparePatchedGo
fi

patched="$root/core/build/intermediates/patched-go"
if [ ! -f "$patched/mihomo-overlay.json" ] || [ ! -f "$patched/foss.mod" ]; then
  echo "test-core-go.sh: missing prepared Go files in $patched; run without --no-prepare" >&2
  exit 1
fi

go_bin=${GO:-"$root/core/toolchain/go.sh"}
tmp=$(mktemp -d "${RUNNER_TEMP:-${TMPDIR:-/tmp}}/ducker-core-go.XXXXXX")
trap 'rm -rf "$tmp"' EXIT

python3 - "$root" "$patched" "$tmp" <<'PY'
import json
import sys
from pathlib import Path

root = Path(sys.argv[1])
patched = Path(sys.argv[2])
temporary = Path(sys.argv[3])

stub = temporary / "dns_stub.go"
stub.write_text("package app\n\nfunc NotifyDnsChanged(string) {}\n")

overlay = json.loads((patched / "mihomo-overlay.json").read_text())
app_dns = root / "core/src/main/golang/native/app/dns.go"
overlay["Replace"][str(app_dns)] = str(stub)
(temporary / "overlay.json").write_text(json.dumps(overlay))
PY

cd "$root/core/src/foss/golang"
export CGO_ENABLED=1

flags=(
  -count=1
  -overlay "$tmp/overlay.json"
  -modfile "$patched/foss.mod"
  -tags foss,with_gvisor,cmfa
)

"$go_bin" test "${flags[@]}" -race \
  cfa/native/app cfa/native/config cfa/native/convert cfa/native/delegate cfa/native/panicguard \
  cfa/native/platform cfa/native/proxy cfa/native/tun cfa/native/tunnel cfa/native/tunrecovery

wire_cmd=(
  "$go_bin" test "${flags[@]}"
  -run 'TestFakeIPClassificationFollowsAppliedDNS|TestTunRejectsStaleFakeIPOnWire|TestTunDisablesPortalHijack'
  cfa/native/config cfa/native/tun
)

# `TestTunRejectsStaleFakeIPOnWire` binds `[::1]:0`; on Linux hosts with IPv6 disabled,
# run the wire suite inside an isolated user+network namespace with loopback IPv6 enabled.
ipv6_loopback_ok() {
  python3 -c '
import socket
s = socket.socket(socket.AF_INET6, socket.SOCK_STREAM)
try:
    s.bind(("::1", 0))
finally:
    s.close()
' 2>/dev/null
}

if ! ipv6_loopback_ok && command -v unshare >/dev/null 2>&1 && command -v ip >/dev/null 2>&1 \
  && unshare -rn sh -c 'ip link set lo up' 2>/dev/null; then
  unshare -rn sh -c 'ip link set lo up && exec "$@"' _ "${wire_cmd[@]}"
else
  "${wire_cmd[@]}"
fi
