# RotationPilot

Original, offline Android orientation control. **Zero third-party application dependencies.** No helper app, root, Internet permission, analytics or ads.

**0.3.0 experimental:** Android 8.0–16 (min API 26, target API 36). This release removes the external helper integration and replaces it with Android's public rotation settings. Secure lock-screen support remains firmware-dependent; a physical Moto G Play (2024) test has not yet been performed.

## Download

[Signed RotationPilot 0.3.0 APK](https://github.com/breckenedge/RotationPilot/releases/download/v0.3.0/RotationPilot-0.3.0.apk)

- [SHA-256 checksum](releases/0.3.0/SHA256SUMS.txt)
- [Signing verification](releases/0.3.0/signing.txt)

The release uses the existing dedicated RSA 3072-bit signing key and original app ID `io.github.bockets.rotationpilot`. Install over an earlier version. The private signing key is not in the repository. Version 0.2.0 is historical and has a helper dependency; use 0.3.0 instead.

## Native system rotation

1. Open RotationPilot and select **Allow modify system settings**.
2. Grant the permission in Android settings, then return to RotationPilot.
3. Select **System landscape**, **System reverse landscape**, or **System portrait**. The app saves the existing auto-rotate and rotation angle before writing and verifies the values.
4. Tap **Restore original angle and auto-rotate** before uninstalling or using an overlay.

Android's public `Settings.System.USER_ROTATION` and `ACCELEROMETER_ROTATION` settings do not normally override every app or lock-screen orientation request. For devices that ignore those requests, a one-time privileged policy change is required.

### One-time lock-screen setup (optional, requires a computer)

Use [official Android SDK Platform-Tools](https://developer.android.com/tools/releases/platform-tools), enable USB debugging, connect the unlocked phone to a trusted computer, and authorize that computer. Run:

    adb devices
    adb shell wm fixed-to-user-rotation
    adb shell wm fixed-to-user-rotation enabled

Record the output from the second command (default, enabled, or disabled) before running the last command. If the query fails, do not proceed. Disconnect and disable USB debugging once setup is complete. On AOSP this forces the display to follow the user angle rather than app requests; the native app can then change that angle without ADB running, root, or a helper app. This policy can persist across reboot and affects all apps. Test the lock screen and PIN entry. Motorola firmware might still impose a different layout.

To undo, restore the original angle and auto-rotate in RotationPilot, then use the previously recorded policy, for example:

    adb shell wm fixed-to-user-rotation default

Use `enabled` or `disabled` instead if that was the prior value. The app cannot query or restore the privileged policy, and a readback of the two public rotation settings is not confirmation of lock-screen rotation. If upgrading after using the 0.2.0 helper, the app preserves its saved restore record and displays the appropriate policy restore command; an old auto-rotate-on record did not include the earlier angle.

## Overlay modes

For ordinary apps/home screens, select Standard overlay, grant Display over other apps, and select a rotation mode. The optional accessibility overlay may work in additional situations but is not guaranteed to work on the secure lock screen. Both use non-touchable, non-focusable windows. Select System default to release overlays. The Quick Settings tile is overlay-only and is disabled while a native restore record exists.

## Privacy and permissions

- No INTERNET, storage, microphone, camera, location, usage history, or package enumeration permission.
- Modify system settings is optional; only the two rotation settings are accessed by the native mode.
- Optional accessibility service cannot retrieve window content, perform gestures, filter keys, or take screenshots; all events are ignored.
- Foreground service notification, optional boot restoration for overlays, no backup.
- No external SDK, exported provider, shell process, or hidden Android API.

## Build and test

Requirements: JDK 17+, Android SDK Platform 36, Build Tools 36.0.0, bash, zip, Python 3. The native build needs **no Maven downloads or third-party app dependencies**.

    export JAVA_HOME=/path/to/jdk
    export ANDROID_HOME=/path/to/android-sdk
    sdkmanager 'platforms;android-36' 'build-tools;36.0.0'
    bash scripts/test.sh
    bash scripts/build.sh

The native build outputs `build/native/RotationPilot-unsigned.apk`. Android Studio can also open the Gradle project.

## Sign for installation

Use a dedicated release key. Never commit the key or its password.

    umask 077
    keytool -genkeypair -alias rotationpilot -keyalg RSA -keysize 3072 -validity 10000 -storetype PKCS12 -keystore ~/rotationpilot.p12
    ROTATION_KEYSTORE=~/rotationpilot.p12 ROTATION_PASSWORD_FILE=~/rotationpilot-password.txt bash scripts/sign.sh

The script verifies the APK and creates checksums and a signing report.

## Test plan

- Automated: mode mapping, native rotation value validation, legacy restore parsing, static permission and service boundaries, no third-party Gradle dependency declaration.
- Device testing required: native settings apply/restore, secure lock screen and PIN entry, overlays, boot, permission revocation and loss of app process.
- Test on the Moto G Play (2024) before claiming lock-screen support.

## License

MIT. Original implementation; no source copied from other rotation utilities.
