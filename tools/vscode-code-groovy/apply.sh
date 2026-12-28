#!/usr/bin/env bash
# Reinstall FlexyGames patches onto the local Code Groovy VS Code extension.
# Applies unified diffs so a later upstream change is kept when it does not
# conflict with our edits. Full-file overwrite is not used.
# Usage: tools/vscode-code-groovy/apply.sh
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
PATCH_DIR="$ROOT/tools/vscode-code-groovy/patches"
SNAPSHOT_DIR="$ROOT/tools/vscode-code-groovy/extension"
LAUNCH_SRC="$ROOT/tools/vscode-code-groovy/launch.json"
BASE_VERSION="0.4.0"

find_extension() {
    local base
    for base in "$HOME/.vscode/extensions" "$HOME/.vscode-oss/extensions" "$HOME/.cursor/extensions"; do
        if [[ -d "$base" ]]; then
            local match
            match="$(ls -d "$base"/marlon407.code-groovy-* 2>/dev/null | sort -V | tail -n 1 || true)"
            if [[ -n "$match" ]]; then
                printf '%s\n' "$match"
                return 0
            fi
        fi
    done
    return 1
}

EXT="$(find_extension)" || {
    echo "Code Groovy extension not found under ~/.vscode/extensions." >&2
    exit 1
}

VERSION="$(basename "$EXT" | sed 's/^marlon407\.code-groovy-//')"
echo "Patching $EXT (version $VERSION, patches based on $BASE_VERSION)"
if [[ "$VERSION" != "$BASE_VERSION" ]]; then
    echo "Warning: installed version differs from $BASE_VERSION. Diffs will be applied only if they still match."
fi

apply_diff() {
    local rel="$1"
    local dest="$EXT/$rel"
    local snapshot="$SNAPSHOT_DIR/$rel"
    local patch_file="$PATCH_DIR/${rel//\//__}.patch"

    if [[ ! -f "$dest" ]]; then
        echo "Missing upstream file: $rel" >&2
        return 1
    fi
    if [[ -f "$snapshot" ]] && cmp -s "$dest" "$snapshot"; then
        echo "  already applied  $rel"
        return 0
    fi
    if patch -s -N --dry-run "$dest" < "$patch_file" >/dev/null; then
        patch -s -N "$dest" < "$patch_file"
        echo "  patched          $rel"
        return 0
    fi
    echo "  CONFLICT         $rel" >&2
    echo "    Upstream changed this file. Diff was not applied, and the file was left untouched." >&2
    return 1
}

status=0
apply_diff out/debug/groovy_debug.js || status=1
apply_diff out/debug/groovy_debug_adapter.js || status=1
apply_diff out/debug/groovy_debug_logic.js || status=1
apply_diff out/groovy/symbol_parser.js || status=1
apply_diff out/groovy_document_symbol_provider.js || status=1
apply_diff out/file_parser.js || status=1

NEW_REL="out/debug/groovy_breakpoint_bind.js"
NEW_SRC="$PATCH_DIR/groovy_breakpoint_bind.js"
NEW_DEST="$EXT/$NEW_REL"
if [[ -f "$NEW_DEST" ]] && cmp -s "$NEW_DEST" "$NEW_SRC"; then
    echo "  already applied  $NEW_REL"
elif [[ -f "$NEW_DEST" ]]; then
    echo "  CONFLICT         $NEW_REL" >&2
    echo "    File already exists with different content. Left untouched." >&2
    status=1
else
    mkdir -p "$(dirname "$NEW_DEST")"
    cp "$NEW_SRC" "$NEW_DEST"
    echo "  installed        $NEW_REL"
fi

mkdir -p "$ROOT/.vscode"
if [[ ! -f "$ROOT/.vscode/launch.json" ]]; then
    cp "$LAUNCH_SRC" "$ROOT/.vscode/launch.json"
    echo "Wrote .vscode/launch.json"
fi

echo
if [[ "$status" -ne 0 ]]; then
    echo "Some patches could not be applied. Resolve the conflicts, then run this script again." >&2
    exit 1
fi
echo "Done. Reload the VS Code window (Ctrl+Shift+P → Developer: Reload Window), then start debug again."
