#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
ARCH="$(dpkg --print-architecture 2>/dev/null || echo amd64)"
JDK11_HOME="/usr/lib/jvm/java-11-openjdk-${ARCH}"

# 1. Install OpenJDK 11 (required by Gradle 7.2 / AGP 7.0.3)
if [ ! -d "${JDK11_HOME}" ]; then
  sudo DEBIAN_FRONTEND=noninteractive apt-get update -qq
  sudo DEBIAN_FRONTEND=noninteractive apt-get install -y -qq openjdk-11-jdk
fi

# 2. Persist JDK 11 and Android SDK environment variables in ~/.bashrc
SDK_ROOT="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/opt/android-sdk}}"
touch ~/.bashrc
# Only strip Ubuntu's default non-interactive early-return guard if present at top of ~/.bashrc
if grep -q 'If not running interactively, don'\''t do anything' ~/.bashrc 2>/dev/null; then
  sed -i '/# If not running interactively/,/esac/d' ~/.bashrc
fi
grep -qxF "export JAVA_HOME=${JDK11_HOME}" ~/.bashrc || echo "export JAVA_HOME=${JDK11_HOME}" >> ~/.bashrc
grep -qxF 'export PATH="$JAVA_HOME/bin:$PATH"' ~/.bashrc || echo 'export PATH="$JAVA_HOME/bin:$PATH"' >> ~/.bashrc
grep -qxF "export ANDROID_SDK_ROOT=${SDK_ROOT}" ~/.bashrc || echo "export ANDROID_SDK_ROOT=${SDK_ROOT}" >> ~/.bashrc

# 3. Install required Android SDK platforms and build-tools
#    (Android cmdline-tools/latest requires JDK 17+, so invoke sdkmanager with JDK 21/17 if present)
SDKMANAGER="${SDK_ROOT}/cmdline-tools/latest/bin/sdkmanager"
if [ -x "$SDKMANAGER" ]; then
  MISSING_PKGS=()
  [ -d "${SDK_ROOT}/platforms/android-28" ] || MISSING_PKGS+=("platforms;android-28")
  [ -d "${SDK_ROOT}/platforms/android-30" ] || MISSING_PKGS+=("platforms;android-30")
  [ -d "${SDK_ROOT}/platforms/android-31" ] || MISSING_PKGS+=("platforms;android-31")
  [ -d "${SDK_ROOT}/build-tools/30.0.2" ] || MISSING_PKGS+=("build-tools;30.0.2")
  [ -d "${SDK_ROOT}/build-tools/31.0.0" ] || MISSING_PKGS+=("build-tools;31.0.0")

  if [ ${#MISSING_PKGS[@]} -gt 0 ]; then
    SDK_JAVA_HOME="${JAVA_HOME:-}"
    for candidate in "/usr/lib/jvm/java-21-openjdk-${ARCH}" "/usr/lib/jvm/java-17-openjdk-${ARCH}"; do
      if [ -d "$candidate" ]; then
        SDK_JAVA_HOME="$candidate"
        break
      fi
    done
    yes | JAVA_HOME="$SDK_JAVA_HOME" "$SDKMANAGER" --licenses >/dev/null 2>&1 || true
    JAVA_HOME="$SDK_JAVA_HOME" "$SDKMANAGER" "${MISSING_PKGS[@]}"
  fi
fi

# 4. Configure Gradle repository mirrors (avoids Maven Central 429s and resolves legacy JCenter-only artifacts)
mkdir -p ~/.gradle/init.d
cat <<'EOF' > ~/.gradle/init.d/maven-mirror.gradle
def mavenCentralMirror = "https://maven-central.storage-download.googleapis.com/maven2/"
def jcenterArchiveMirror = "https://maven.aliyun.com/repository/jcenter"

def rewriteRepos = { RepositoryHandler repos ->
    def jcenterFound = false
    repos.all { ArtifactRepository repo ->
        if (repo instanceof MavenArtifactRepository) {
            def url = repo.url.toString()
            if (url.startsWith("https://jcenter.bintray.com") ||
                url.startsWith("http://jcenter.bintray.com")) {
                repo.setUrl(mavenCentralMirror)
                jcenterFound = true
            } else if (url.startsWith("https://repo.maven.apache.org/maven2") ||
                       url.startsWith("https://repo1.maven.org/maven2")) {
                repo.setUrl(mavenCentralMirror)
            }
        }
    }
    return { ->
        if (jcenterFound && !repos.any { it instanceof MavenArtifactRepository && it.url.toString() == jcenterArchiveMirror }) {
            repos.maven { url = jcenterArchiveMirror }
        }
    }
}

gradle.settingsEvaluated { settings ->
    def finalizePlugin = rewriteRepos(settings.pluginManagement.repositories)
    finalizePlugin()
}

gradle.allprojects {
    def finalizeBuildscript = rewriteRepos(buildscript.repositories)
    def finalizeProject = rewriteRepos(repositories)
    afterEvaluate {
        finalizeBuildscript()
        finalizeProject()
    }
}
EOF

# 5. Install Firebase Functions dependencies (export-backend)
if [ -f "${REPO_ROOT}/export-backend/functions/package-lock.json" ]; then
  (cd "${REPO_ROOT}/export-backend/functions" && npm ci --no-audit --no-fund)
fi

# 6. Pre-warm Gradle wrapper and build/test caches using JDK 11
export JAVA_HOME="${JDK11_HOME}"
export PATH="$JAVA_HOME/bin:$PATH"
export ANDROID_SDK_ROOT="${SDK_ROOT}"
(
  cd "${REPO_ROOT}"
  ./gradlew :rxcameraview:assembleDebug :v2:assembleDebug :app:assembleDebug :app:testDebugUnitTest -x :app:processDebugGoogleServices --no-daemon
)
