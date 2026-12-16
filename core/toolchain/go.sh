#!/usr/bin/env bash
# The Go the core is built with, the same on every computer and in CI (D-330): the official
# release of the version below, checked against its SHA-256, with the patches of this directory.
# Called like `go`. The first run prepares it in ~/.cache/ducker; later runs only start it.
set -euo pipefail

VERSION=1.27.5

case "$(uname -s)-$(uname -m)" in
  Linux-x86_64)
    PLATFORM=linux-amd64 SUM=sha256sum
    SHA256=174b28eaedab04ef98bf14ee72d24122d14f66fcde618c76028b61d9f88fff91 ;;
  Darwin-x86_64)
    PLATFORM=darwin-amd64 SUM="shasum -a 256"
    SHA256=830cfc7aa9cac957f03908131bee2a0e0e5d5b22f1596e2b5dcdd8740e1ee597 ;;
  Darwin-arm64)
    PLATFORM=darwin-arm64 SUM="shasum -a 256"
    SHA256=fc3e42ad253316ca380b8c79650e5949a2070035240bcba14020400eef19d2b0 ;;
  *)
    echo "go.sh: no pinned Go for $(uname -s)-$(uname -m)" >&2
    exit 1 ;;
esac

HERE=$(cd "$(dirname "$0")" && pwd)
PATCHES=("$HERE"/*.patch)
# The patches are part of the name: a changed patch gets a fresh copy instead of one patched twice.
STAMP=$(cat "${PATCHES[@]}" | $SUM | cut -c1-12)
CACHE=${XDG_CACHE_HOME:-$HOME/.cache}/ducker
GOROOT=$CACHE/go$VERSION-$PLATFORM-$STAMP

# ponytail: an older version stays in the cache after an update (about 250 MB each); delete
# ~/.cache/ducker by hand, or prune here if updates become frequent.
if [ ! -x "$GOROOT/bin/go" ]; then
  mkdir -p "$CACHE"
  TMP=$(mktemp -d "$CACHE/.go.XXXXXX")
  trap 'rm -rf "$TMP"' EXIT
  echo "go.sh: downloading Go $VERSION for $PLATFORM" >&2
  curl -fsSL --retry 3 -o "$TMP/go.tar.gz" "https://go.dev/dl/go$VERSION.$PLATFORM.tar.gz"
  echo "$SHA256  $TMP/go.tar.gz" | $SUM -c --status \
    || { echo "go.sh: go$VERSION.$PLATFORM.tar.gz does not match its SHA-256" >&2; exit 1; }
  tar -xzf "$TMP/go.tar.gz" -C "$TMP"
  rm "$TMP/go.tar.gz"
  for p in "${PATCHES[@]}"; do patch -s -t -N -p1 -d "$TMP/go" < "$p"; done
  # Several builds may prepare it at once (one task per ABI, an IDE): only one of them can
  # create the link, and the others drop their copy. Without -n a second `ln` would put its link
  # inside the first one's Go.
  ln -sn "$TMP/go" "$GOROOT" 2>/dev/null || rm -rf "$TMP"
  trap - EXIT
fi

export GOROOT GOTOOLCHAIN=local
exec "$GOROOT/bin/go" "$@"
