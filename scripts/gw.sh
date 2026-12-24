#!/usr/bin/env bash
# Gradle wrapper launcher for Android Laptop: keeps caches & build outputs on the VM's ext4 disk.
set -euo pipefail
cd "$(dirname "$0")/.."
if [ -d "/usr/lib/jvm/java-25-openjdk-arm64" ]; then
  export JAVA_HOME="/usr/lib/jvm/java-25-openjdk-arm64"
  export PATH="$JAVA_HOME/bin:$PATH"
fi
PROJECT_CACHE_DIR="$HOME/.cache/projects/$(basename "$PWD")-$(pwd -P | sha1sum | cut -c1-8)"
[ ! -f "$HOME/.cache/gradle/init.d/antigravity-low-memory.gradle" ] || export MALLOC_ARENA_MAX=2
exec ./gradlew "$@" --no-watch-fs \
  --project-cache-dir="$PROJECT_CACHE_DIR/gradle" \
  -PbuildRoot="$PROJECT_CACHE_DIR/build"
