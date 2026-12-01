#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "$0")"
if [[ -n "${JAVA_HOME:-}" ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
if ! command -v javac >/dev/null || ! javac -version 2>&1 | grep -Eq '^javac 21([.]|$)'; then
  echo 'Se requiere JDK 21. Ajusta JAVA_HOME a tu instalación de Java 21.' >&2; exit 1
fi
./test-core.sh
VERSION=8.12.1
BASE="${XDG_CACHE_HOME:-$HOME/.cache}/engineering-logbook-gradle"
GRADLE="$BASE/gradle-$VERSION/bin/gradle"
if [[ ! -x "$GRADLE" ]]; then
  mkdir -p "$BASE"
  TMP=$(mktemp -d); trap 'rm -rf "$TMP"' EXIT
  URL="https://services.gradle.org/distributions/gradle-$VERSION-bin.zip"
  curl --fail --location --retry 2 "$URL" -o "$TMP/gradle.zip"
  curl --fail --location --retry 2 "$URL.sha256" -o "$TMP/sha256"
  HASH=$(tr -d '[:space:]' < "$TMP/sha256")
  [[ "$HASH" =~ ^[a-fA-F0-9]{64}$ ]] || { echo 'Checksum inválido'; exit 1; }
  printf '%s  %s\n' "$HASH" "$TMP/gradle.zip" | sha256sum -c -
  unzip -q "$TMP/gradle.zip" -d "$TMP"
  mv "$TMP/gradle-$VERSION" "$BASE/"
fi
"$GRADLE" --no-daemon build --stacktrace "$@"
printf '\nJAR generado en:\n'; find "$PWD/build/libs" -maxdepth 1 -name '*.jar' -print
