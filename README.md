# A-Music (temporary name)

Android music player. Change the name with `APP_NAME` in `gradle.properties`.

## Build
Requires JDK 17 and Android SDK 36.

    ./gradlew :core:common:test testDebugUnitTest lintDebug assembleDebug

APK: `app/build/outputs/apk/debug/`. GitHub Actions uploads it as `A-Music-debug-apk`, and the
shrunk release build as `A-Music-release-apk`. The device test also installs the release APK and
checks that it starts (`scripts/release-smoke.sh`).

## Release signing
Without secrets the release APK is signed with the debug key. For a permanent key, add the
GitHub secrets `RELEASE_KEYSTORE_BASE64`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS` and
`RELEASE_KEY_PASSWORD`. Never commit a keystore or a password: this repository is public.

## Install
Copy the APK to the phone (Android 8.0 or newer) and open it, allowing installation
from that source. Or run `adb install <apk>`.

## Documentation
- [Architecture](documentation/ARCHITECTURE.md)
- [Development log](documentation/DEVLOG.md)
