#!/usr/bin/env bash
# Creates the Python venv for the sprite pipeline (scripts/process_sprites.py) on ext4.
set -euo pipefail
cd "$(dirname "$0")/.."
PROJECT_CACHE_DIR="$HOME/.cache/projects/$(basename "$PWD")-$(pwd -P | sha1sum | cut -c1-8)"
export PYTHONPYCACHEPREFIX="$PROJECT_CACHE_DIR/pycache"
[ -x "$PROJECT_CACHE_DIR/venv/bin/python" ] || python3 -m venv "$PROJECT_CACHE_DIR/venv"
"$PROJECT_CACHE_DIR/venv/bin/pip" install -q --upgrade pip
"$PROJECT_CACHE_DIR/venv/bin/pip" install -q -r scripts/requirements.txt
echo "venv ready: $PROJECT_CACHE_DIR/venv  (activate: source $PROJECT_CACHE_DIR/venv/bin/activate)"
