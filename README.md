# RotationPilot

A small, original, offline Android rotation controller built for phones such as the Moto G Play (2024). It requests a global orientation without root, Shizuku, analytics, ads, or runtime dependencies.

**Status:** 0.1.1 experimental. Compiles for Android 8.0–16 (min API 26, target API 36). Secure lock screen rotation is not guaranteed: Motorola or Android System UI may ignore either mechanism. This project does not change lock screen authentication, replace the lock screen, dismiss keyguard, or bypass Android security.

## Download

[Download the signed 0.1.1 APK](https://github.com/breckenedge/RotationPilot/releases/download/v0.1.1/RotationPilot-0.1.1.apk).

- [SHA-256 checksum](releases/0.1.1/SHA256SUMS.txt)
- [APK signing verification](releases/0.1.1/signing.txt)

This test build was compiled from this source and signed with a dedicated RSA 3072-bit certificate. The certificate fingerprint and hash are documented alongside it. The private signing key is not in this repository. The application ID retains its original namespace, `io.github.bockets.rotationpilot`, for update compatibility.

## 0.1.1 troubleshooting

Selecting a rotation mechanism does not grant Android permission. This update shows the real permission and binding status, opens the appropriate Settings screen when a mode is tapped, remembers the requested mode while Settings is open, and applies it when Android grants access. A visible overlay-attached status means the overlay was accepted, not that Android honored the rotation. If Android rejects foreground-service startup or an overlay, the failure type is displayed locally.

On Android 11 and later, the display-over-other-apps Settings page may show a list; select RotationPilot and enable it. If the optional accessibility service is blocked as a restricted setting, only if you trust this signed APK, review Android's App info > More > Allow restricted settings, then return to Accessibility and enable RotationPilot. See [Android Help](https://support.google.com/android/answer/12623953).

## Usage

1. Open RotationPilot. Select Standard overlay and grant Display over other apps.
2. Choose Landscape or Sensor landscape. Test the home screen and then lock/wake the phone.
3. If it does not rotate on the secure lock screen, release the lock using System default, then select Experimental accessibility overlay. Enable RotationPilot in the system Accessibility settings (a sideloaded app may be blocked by restricted settings; do not disable that protection unless you have reviewed and trust the installed build).
4. Select Landscape again. If the secure lock screen remains portrait, the firmware may not honor app-driven orientation. Return to System default or disable the service.
5. Add RotationPilot in Quick Settings to toggle the last orientation. Notification controls release the standard overlay. Optional restart restoration is off by default.

A status of “requested” is not a claim that Android accepted the orientation. If the service stops the normal system policy resumes.

## Privacy & permissions

- No INTERNET, usage history, package enumeration, system-settings write, storage, microphone, camera, or location permission.
- Standard mechanism: a tiny transparent, non-touchable and non-focusable orientation window, maintained by a foreground service.
- Optional accessibility mechanism: a window with the same input restrictions. The configuration disables window content, gesture, key-filter and screenshot capabilities. The callback ignores all accessibility events. No package names or screen contents are stored.
- Notifications are optional; the foreground service has a persistent notification.
- Receive boot completion is used only for restoration/reset. Backup is disabled.
- Settings are local preferences. No SDKs or network code.
- The overlay service and receiver are not exported; the accessibility service and Quick Settings tile are protected by system binding permissions.

Neither overlay can guarantee a secure-lock-screen orientation. Don't install unverified binaries. The app has not yet been exercised on a physical Moto device.

## Build and test

Requirements: JDK 17 or newer, Android SDK Platform 36, Build Tools 36.0.0, bash, zip, Python 3. With zero dependencies the auditable native build needs no Maven downloads.

    export JAVA_HOME=/path/to/jdk
    export ANDROID_HOME=/path/to/android-sdk
    sdkmanager 'platforms;android-36' 'build-tools;36.0.0'
    bash scripts/test.sh
    bash scripts/build.sh

The native build outputs `build/native/RotationPilot-unsigned.apk`. Android Studio users can also open this directory as a standard Gradle project (AGP 8.12.2 / Gradle 8.13).

## Sign for installation

Create and protect a unique signing key once. Losing it means existing installs cannot be updated without uninstalling. Never commit key or password files.

    umask 077
    keytool -genkeypair -alias rotationpilot -keyalg RSA -keysize 3072 -validity 10000 -storetype PKCS12 -keystore ~/rotationpilot.p12
    # Put the keystore password in a private file with mode 600.
    ROTATION_KEYSTORE=~/rotationpilot.p12 ROTATION_PASSWORD_FILE=~/rotationpilot-password.txt bash scripts/sign.sh

The script verifies the APK and creates SHA256SUMS.txt and a signing report. Review the signer fingerprint before installing or upgrading. GitHub's signed release workflow only signs if both repository secrets ROTATION_KEYSTORE_B64 and ROTATION_KEYSTORE_PASSWORD are provided. The normal workflow builds an unsigned APK.

## Test plan

- Unit checks: orientation constants, mode parsing; static permission and exported-component checks.
- Device checks still required: home and secure lock screen in each rotation mode; PIN entry remains functional; screen off/on; notification release; Quick Settings toggle; permission revocation; app process death; optional boot restore.
- Confirm System default releases every overlay and rotation behavior returns to Android's own settings.
- Test on the Moto G Play (2024) firmware in particular before claiming lock-screen support.

## License

MIT. Original implementation, inspired by common Android orientation-control techniques. No source from other rotation utilities was copied.
