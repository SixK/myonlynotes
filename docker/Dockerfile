# Image de build Android 16 (API 36) pour MyOnlyNotes.
# Base : SDK Android 36 + JDK 21 fourni par saschpe/android-sdk.
FROM saschpe/android-sdk:36-jdk21.0.12_8

USER root

ARG GRADLE_VERSION=8.11.1
ARG BUILD_TOOLS_VERSION=36.0.0

ENV ANDROID_HOME=/opt/android-sdk-linux \
    ANDROID_SDK_ROOT=/opt/android-sdk-linux \
    GRADLE_USER_HOME=/home/build/.gradle

# L'image de base ne contient que la plateforme android-36 : on ajoute
# les build-tools nécessaires à la fabrication de l'APK.
RUN yes | sdkmanager --sdk_root=/opt/android-sdk-linux --licenses >/dev/null 2>&1 || true \
 && sdkmanager --sdk_root=/opt/android-sdk-linux \
        "build-tools;${BUILD_TOOLS_VERSION}" \
        "platform-tools" \
 && yes | sdkmanager --sdk_root=/opt/android-sdk-linux --licenses >/dev/null 2>&1 || true \
 && chmod -R a+rX /opt/android-sdk-linux

# Gradle est embarqué dans l'image pour pouvoir générer le wrapper et builder
# sans dépendre d'une installation sur la machine hôte.
RUN curl -fsSL "https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-bin.zip" -o /tmp/gradle.zip \
 && unzip -q /tmp/gradle.zip -d /opt \
 && ln -s "/opt/gradle-${GRADLE_VERSION}/bin/gradle" /usr/local/bin/gradle \
 && rm /tmp/gradle.zip \
 && mkdir -p /home/build/.gradle \
 && chown -R nonroot:nonroot /home/build

ENV PATH="/opt/gradle-${GRADLE_VERSION}/bin:${PATH}"

USER nonroot
WORKDIR /workspace
