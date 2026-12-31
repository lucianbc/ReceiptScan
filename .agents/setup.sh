#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ARCH="$(dpkg --print-architecture 2>/dev/null || echo amd64)"

# 1. Ensure JDK 21 (or JDK 17+) is available for Gradle 8.14 / AGP 8.13
JDK_HOME=""
for candidate in "/usr/lib/jvm/java-21-openjdk-${ARCH}" "/usr/lib/jvm/java-17-openjdk-${ARCH}"; do
  if [ -d "$candidate" ]; then
    JDK_HOME="$candidate"
    break
  fi
done
if [ -z "$JDK_HOME" ]; then
  sudo DEBIAN_FRONTEND=noninteractive apt-get update -qq
  sudo DEBIAN_FRONTEND=noninteractive apt-get install -y -qq openjdk-21-jdk
  JDK_HOME="/usr/lib/jvm/java-21-openjdk-${ARCH}"
fi

# 2. Persist JDK and Android SDK environment variables in ~/.bashrc
SDK_ROOT="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/opt/android-sdk}}"
touch ~/.bashrc
# Only strip Ubuntu's default non-interactive early-return guard if present at top of ~/.bashrc
if grep -q 'If not running interactively, don'\''t do anything' ~/.bashrc 2>/dev/null; then
  sed -i '/# If not running interactively/,/esac/d' ~/.bashrc
fi
grep -qxF "export JAVA_HOME=${JDK_HOME}" ~/.bashrc || echo "export JAVA_HOME=${JDK_HOME}" >> ~/.bashrc
grep -qxF 'export PATH="$JAVA_HOME/bin:$PATH"' ~/.bashrc || echo 'export PATH="$JAVA_HOME/bin:$PATH"' >> ~/.bashrc
grep -qxF "export ANDROID_SDK_ROOT=${SDK_ROOT}" ~/.bashrc || echo "export ANDROID_SDK_ROOT=${SDK_ROOT}" >> ~/.bashrc

# 3. Install required Android SDK platform and build-tools (API 35)
SDKMANAGER="${SDK_ROOT}/cmdline-tools/latest/bin/sdkmanager"
if [ -x "$SDKMANAGER" ]; then
  MISSING_PKGS=()
  [ -d "${SDK_ROOT}/platforms/android-35" ] || MISSING_PKGS+=("platforms;android-35")
  [ -d "${SDK_ROOT}/build-tools/35.0.0" ] || MISSING_PKGS+=("build-tools;35.0.0")

  if [ ${#MISSING_PKGS[@]} -gt 0 ]; then
    yes | JAVA_HOME="$JDK_HOME" "$SDKMANAGER" --licenses >/dev/null 2>&1 || true
    JAVA_HOME="$JDK_HOME" "$SDKMANAGER" "${MISSING_PKGS[@]}"
  fi
fi

# 4. Install Firebase Functions dependencies (export-backend)
if [ -f "${REPO_ROOT}/export-backend/functions/package-lock.json" ]; then
  (cd "${REPO_ROOT}/export-backend/functions" && npm ci --no-audit --no-fund)
fi

# 5. Pre-warm Gradle wrapper and build/test caches
export JAVA_HOME="$JDK_HOME"
export PATH="$JAVA_HOME/bin:$PATH"
export ANDROID_SDK_ROOT="${SDK_ROOT}"
CREATED_PLACEHOLDER=0
if [ ! -f "${REPO_ROOT}/app/google-services.json" ]; then
  CREATED_PLACEHOLDER=1
  cat <<'EOF' > "${REPO_ROOT}/app/google-services.json"
{"project_info":{"project_number":"000000000000","project_id":"receiptscan-ci-placeholder","storage_bucket":"receiptscan-ci-placeholder.appspot.com"},"client":[{"client_info":{"mobilesdk_app_id":"1:000000000000:android:0000000000000000000000","android_client_info":{"package_name":"com.lucianbc.receiptapp"}},"oauth_client":[],"api_key":[{"current_key":"AIzaSyPlaceholderKeyForCiBuildsOnly000000"}],"services":{"appinvite_service":{"other_platform_oauth_client":[]}}}],"configuration_version":"1"}
EOF
fi
trap 'if [ "$CREATED_PLACEHOLDER" = "1" ]; then rm -f "${REPO_ROOT}/app/google-services.json"; fi' EXIT
(
  cd "${REPO_ROOT}"
  ./gradlew :rxcameraview:assembleDebug :ui:testDebugUnitTest :ui:assembleDebug :app:assembleDebug :app:testDebugUnitTest --no-daemon
)
