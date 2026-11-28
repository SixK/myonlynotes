#!/usr/bin/env bash
#
# Build de MyOnlyNotes dans l'image Docker Android 16 (API 36).
#
#   ./build.sh                  # APK debug + tests unitaires
#   ./build.sh assembleRelease # autre(s) tâche(s) Gradle
#
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
IMAGE="${MYONLYNOTES_BUILD_IMAGE:-myonlynotes-android-builder:api36}"
DOCKERFILE="${ROOT_DIR}/docker/Dockerfile"
CACHE_DIR="${MYONLYNOTES_CACHE_DIR:-${XDG_CACHE_HOME:-${HOME}/.cache}/myonlynotes-android}"
BUILD_HOME="${CACHE_DIR}/home"

if ! command -v docker >/dev/null 2>&1; then
    echo "Erreur : Docker est requis pour builder l'application." >&2
    exit 1
fi

mkdir -p "${BUILD_HOME}/.gradle" "${BUILD_HOME}/.android"

echo "==> Image de build : ${IMAGE}"
docker build -t "${IMAGE}" -f "${DOCKERFILE}" "${ROOT_DIR}/docker"

DOCKER_ARGS=(
    --rm
    --user "$(id -u):$(id -g)"
    -e HOME=/home/build
    -e GRADLE_USER_HOME=/home/build/.gradle
    -e ANDROID_HOME=/opt/android-sdk-linux
    -e ANDROID_SDK_ROOT=/opt/android-sdk-linux
    -v "${ROOT_DIR}:/workspace"
    -v "${BUILD_HOME}:/home/build"
    -w /workspace
)

if [ ! -f "${ROOT_DIR}/gradlew" ]; then
    echo "==> Génération du wrapper Gradle"
    docker run "${DOCKER_ARGS[@]}" "${IMAGE}" \
        gradle wrapper --gradle-version 8.11.1 --distribution-type bin
fi

if [ "$#" -eq 0 ]; then
    TASKS=(assembleDebug testDebugUnitTest)
else
    TASKS=("$@")
fi

echo "==> Tâches Gradle : ${TASKS[*]}"
docker run "${DOCKER_ARGS[@]}" "${IMAGE}" \
    ./gradlew --no-daemon --console=plain "${TASKS[@]}"

APK="${ROOT_DIR}/app/build/outputs/apk/debug/app-debug.apk"
if [ -f "${APK}" ]; then
    echo
    echo "APK : ${APK}"
    echo "Installation : adb install -r \"${APK}\""
fi
