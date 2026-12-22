#!/usr/bin/env bash
set -euo pipefail

# Downloads the official Stockfish 19 Android ARM64 Universal binary (GPLv3)
# and installs it into app/src/main/jniLibs/arm64-v8a/libstockfish.so.

DEST_DIR="app/src/main/jniLibs/arm64-v8a"
TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT

echo "Downloading official Stockfish 19 (ARM64 Universal)..."
curl -fL "https://github.com/official-stockfish/Stockfish/releases/download/sf_19/stockfish-android-arm64-universal.tar.gz" \
  -o "$TMP_DIR/sf19.tar.gz"

tar -xzf "$TMP_DIR/sf19.tar.gz" -C "$TMP_DIR"
mkdir -p "$DEST_DIR"
cp "$TMP_DIR/stockfish/stockfish-android-arm64-universal" "$DEST_DIR/libstockfish.so"
chmod +x "$DEST_DIR/libstockfish.so"
echo "Installed $DEST_DIR/libstockfish.so ($(du -h "$DEST_DIR/libstockfish.so" | cut -f1))"
