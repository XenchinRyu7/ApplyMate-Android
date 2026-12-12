#!/usr/bin/env bash
# Build and test ApplyMate Android (Kotlin + Jetpack Compose).
set -euo pipefail

ACTION="${1:-all}"
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
REPO_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"

if [ -z "${JAVA_HOME:-}" ] && [ -x "$HOME/.local/opt/jdk-17/bin/javac" ]; then
  export JAVA_HOME="$HOME/.local/opt/jdk-17"
fi
if [ -z "${ANDROID_HOME:-}" ] && [ -d "$HOME/Android/Sdk" ]; then
  export ANDROID_HOME="$HOME/Android/Sdk"
fi
export PATH="${JAVA_HOME:+$JAVA_HOME/bin:}${ANDROID_HOME:+$ANDROID_HOME/platform-tools:}$PATH"

cd "$REPO_DIR"
case "$ACTION" in
  test)  ./gradlew :app:testDebugUnitTest --console=plain ;;
  build) ./gradlew :app:assembleDebug --console=plain ;;
  all)   ./gradlew :app:testDebugUnitTest :app:assembleDebug --console=plain ;;
  *)     echo "Usage: $0 [test|build|all]" >&2; exit 2 ;;
esac
