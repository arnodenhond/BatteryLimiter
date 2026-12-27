# Battery Limiter 1.0

## User-facing release notes

- Set independent minimum and maximum battery reminders on your Android phone or Wear OS watch.
- Adjust levels in whole percentages. Settings save automatically on the device.
- Silence reminders for the current power connection, or stop monitoring from its notification.
- If battery alerts are disabled, open notification settings directly from the warning.

The app gives reminders. It cannot switch charging hardware on or off.

## Google Play preparation

Both standalone artifacts use com.arnodenhond.batterylimiter. Reserve codes 2 through 100000001 for mobile releases and 100000002 upward for Wear. Verify upgrade codes against any existing Play listing before distribution. Use the phone and Wear OS tracks and keep the watch feature required only in the Wear artifact.

Build with `./gradlew :mobile:bundleRelease :wear:bundleRelease`. The two unsigned release bundles are in each module's build/outputs/bundle/release directory. Code and resources are shrunk for release. Keep mapping files with the corresponding build. The repository contains no production signing configuration. Configure signing outside the repository through the owner's release process.

Before submission, verify accessibility and notification behavior on physical devices, review the [specialUse draft](Play-Declaration.md), provide the demonstration video, and complete the current Play Console declarations. The app has no network or telemetry implementation. Preferences are excluded from backup and device transfer. Confirm the MIT copyright details in [LICENSE](../LICENSE).

## Private installation

Use a debug APK for local testing only. Build an unsigned release APK for each platform with `./gradlew :mobile:assembleRelease :wear:assembleRelease`. For private distribution the owner must sign the correct APK using a securely managed key. Updates require the same package, compatible signing identity and a higher version code. A Play-installed copy and a privately signed copy may have incompatible signatures.

Select the intended device with `adb devices`, then use `adb -s SERIAL install -r PATH_TO_SIGNED_APK`. A new install requires opening the app once and granting notification access. A phone installation is unnecessary on the watch. Never store keystores or passwords in source control.

No production credentials, external publication, store submission or approval are part of this build.
