# Verification guide

## Automated checks

Use JDK 25. From the repository root run the following commands.

```sh
./gradlew test lint
./gradlew :mobile:assembleDebug :wear:assembleDebug assembleDebugAndroidTest
./gradlew :mobile:bundleRelease :wear:bundleRelease
```

Shared JVM tests cover both connection states at 0, 32, 33, 49, 50, 51, 66, 67 and 100, including extreme thresholds, rounding ties, malformed data and large scales. Coordinator tests exercise DataStore persistence, event ordering, blocked permission, swipe, Stop, Silence and reboot. Notification requests are counted independently of sound.

Use fresh emulator profiles for Android 10 (29), Android 17 QPR2 (37.2), Wear OS 5.1 (35-ext15) and Wear OS 7.1 (37.2 signed). Select Small Round for the watches. Use a Google APIs phone image. On an Intel/AMD Linux host select x86_64. Boot each from Android Studio Device Manager. Keep the watches unpaired for the standalone checks.

Select only a dedicated test device. The following Bash commands replace the test APKs on the selected device. Use MODULE=wear on a watch. The two applications share a package name, so avoid deploying one over the other.

```sh
adb devices
export ANDROID_SERIAL=emulator-5556
MODULE=mobile
PKG=com.arnodenhond.batterylimiter
adb install -r shared/build/outputs/apk/androidTest/debug/shared-debug-androidTest.apk
adb shell am instrument -w "$PKG.shared.test/androidx.test.runner.AndroidJUnitRunner"
adb install -r "$MODULE/build/outputs/apk/debug/$MODULE-debug.apk"
adb install -r "$MODULE/build/outputs/apk/androidTest/debug/$MODULE-debug-androidTest.apk"
adb shell am instrument -w "$PKG.test/androidx.test.runner.AndroidJUnitRunner"
```

Expect two adapter tests and two Compose tests per configuration. Run on fresh channels because channel defaults are user-editable. Android instrumentation can stop the app process. Open the launcher again before manual checks.

## Notification permission

1. On API 33 or newer start with a fresh install. Deny the first request. Verify the warning, the Notification settings button, no foreground service and no repeated request on return, rotation or reopening.
2. Open the button, grant notification access and return. Expect one monitor. Disable the Battery alerts channel and check monitoring stops. Re-enable it and reopen.
3. Revoke the permission in system settings while monitoring. Reopen and check the warning and absence of the service. Repeat by using the commands below, returning to the activity after each change.

```sh
adb shell pm revoke "$PKG" android.permission.POST_NOTIFICATIONS
adb shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS
adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n "$PKG/.MainActivity"
adb shell dumpsys activity services "$PKG"
adb shell dumpsys notification --noredact | grep -F "$PKG"
```

Inspect notification dumps only on a dedicated emulator. They can contain private content. Verify the app has one active receiver registration, one low-importance local ongoing notice (1) with Stop monitoring and at most one high-importance local dismissible alert (2) with Silence. The monitor channel has no sound, vibration or badge by default.

## Controlled battery walkthrough

Return the thresholds to 33 and 66. Use a dedicated shell with the emulator serial set and pause between commands to observe the result. Simulated values persist until reset. Keep the exit trap and run the final reset even on failure.

```sh
trap 'adb shell dumpsys battery reset' EXIT
adb shell dumpsys battery unplug
adb shell dumpsys battery set level 33
adb shell dumpsys battery set level 32
adb shell dumpsys battery set level 31
adb shell dumpsys battery set ac 1
adb shell dumpsys battery set level 66
adb shell dumpsys battery set level 67
adb shell dumpsys battery set status 4
adb shell dumpsys battery set usb 1
adb shell dumpsys battery set ac 0
adb shell dumpsys battery set level 68
adb shell dumpsys battery reset
trap - EXIT
```

- At 33 expect no alert. At 32 expect Connect charger. Swipe it away. At 31 expect it again. Connecting AC clears it.
- At 66 expect no alert. At 67 expect Disconnect charger. Silence it. Pausing charging and switching from AC to USB while still plugged in must preserve suppression, including at 68. Repeat without Silence to check repeated requests.
- While connected at 68, set maximum to 70. The edit alone leaves an existing alert unchanged. A later broadcast at 69 clears it. Lower the maximum again and confirm only the next callback posts. Identical inputs may be coalesced by Android, so use unit tests to check identical delivered readings.
- With an alert visible, tap Stop monitoring. ID 1 disappears and ID 2 remains. Change level, then Silence the outstanding alert. Confirm the service stays stopped. Open the existing task from Recents. Suppression persists until a power transition.
- After Silence, simulate ordinary process loss on a disposable debug emulator while the app is backgrounded, and observe sticky service recreation. A system force-stop is a separate user action and can block restarts. For a real boot test use Device Manager cold boot or `adb reboot` on the dedicated emulator. Unlock it and allow time for Android to deliver BOOT_COMPLETED. Delivery took longer than 12 seconds on the phone emulators. Verify thresholds persist, suppression resets and monitoring resumes if allowed.
- Verify touch, large text, rotation and TalkBack. On Wear select each picker and turn the crown in both directions at 0/49 and 51/100. In Android Studio use the emulator's rotary controls when physical input is unavailable.
- First verify the watch by itself. Then pair clean emulators, use different thresholds, and trigger a phone alert with the watch at a neutral reading. No phone notice or alert should appear on the watch. Reverse the roles. Repeat with only the phone app installed.
- Observe channel overrides, Do Not Disturb and cooldown separately. System audio output is not evidence of the number of notification requests.

## Artifact checks

Inspect both variants in Android Studio's Merged Manifest view and the built APKs in APK Analyzer. Verify SDK levels, version codes, the standalone metadata on Wear, the specialUse property, private action and service components, backup exclusions and the absence of INTERNET and WAKE_LOCK. Check release bundles with `unzip -t` and confirm no signing material is included. See [recorded coverage](Compatibility.md).
