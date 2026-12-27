# Compatibility and verification

Tested on 2026-12-27 with the Gradle 9.6.0 wrapper, AGP 9.5.3, Android Studio's JBR 25, Build Tools 36.0.0 and SDK platform 37.2. Stable Compose dependencies require at least 37.1 for compilation. The app target remains 37. The shared library supports API 29. No SDK merge overrides were used.

| App | Minimum | Target | Version code | Tested emulator | Instrumentation |
| --- | --- | --- | --- | --- | --- |
| Mobile | 29 | 37 | 2 | Android 10, Google APIs x86_64, Pixel 4 | 4 passed |
| Mobile | 29 | 37 | 2 | Android 17 QPR2, Google APIs x86_64, medium phone | 4 passed |
| Wear | 35 | 37 | 100000002 | Wear OS 5.1, 35-ext15, small round x86_64 | 4 passed |
| Wear | 35 | 37 | 100000002 | Wear OS 7.1, signed 37.2, small round x86_64 | 4 passed |

Platform references include [Android 17](https://developer.android.com/about/versions/17/setup-sdk), [Wear OS 5.1](https://developer.android.com/training/wearables/versions/5-1), [Wear OS targeting](https://developer.android.com/training/wearables/versions/7/setup) and the [Wear 7.1 emulator](https://developer.android.com/training/wearables/versions/emulator/2026/12).

## Build results

- Gradle sync and all 12 distinct shared JVM tests passed. The debug JVM suite ran six decision tests and six coordinator tests.
- Android instrumentation passed on all four virtual devices. Each ran two shared adapter tests and two UI tests, for 16 executions.
- Lint reported no errors. The only warning was the availability of a newer Gradle distribution. The existing checksum-pinned wrapper built both variants successfully. The JVM also warned about internal Unsafe calls in DataStore's bundled protobuf implementation.
- Debug APKs, unsigned release APKs and unsigned release bundles built for both applications. All six archives passed integrity checks. Release builds used code and resource shrinking. Release artifacts were checked for signing and were not installed.
- Both apps' debug and release merged manifests have the four platform uses-permissions POST_NOTIFICATIONS, RECEIVE_BOOT_COMPLETED, FOREGROUND_SERVICE and FOREGROUND_SERVICE_SPECIAL_USE. AndroidX also declares an app-scoped signature permission for private dynamic receivers. No INTERNET or WAKE_LOCK permission was present. Backup is disabled, and both transfer and backup exclude the DataStore directory. Only the watch requires watch hardware and declares standalone operation.

## Device observations

- Both phones and both independent watches restored monitoring after real emulator reboots. After unlock the phones took longer than the initial 12-second check to deliver boot broadcasts. Allow for system delays.
- Android 10 showed the initial high alert. Stop removed ID 1 while leaving ID 2. Silence worked while stopped. Reopening an existing task preserved suppression. Unplugging caused the opposite alert at 30%, which cleared at 33%. Swiping an alert allowed a later qualifying broadcast to post again. With the battery at 60%, lowering Maximum to 53% did not post. The 61% broadcast posted an alert, editing Maximum back to 66% left it in place and the 62% broadcast cleared it.
- Android 17 denied first-use permission without starting a service. Reopening showed the warning without another prompt. The settings shortcut, permission grant on return, subsequent revocation and service shutdown were checked. Blocking just the Battery alerts channel stopped the background service and showed the warning. Re-enabling it and returning restored monitoring. The default high alert was absent at 66% and present at 67%. A simulated process loss produced a new application PID and Android logged a sticky service restart.
- Both small round watches displayed local-only alerts, allowed independent touch and rotary changes, and ran unpaired. Wear OS 7.1 also displayed the warning after revocation, opened system settings and resumed monitoring after access was restored. Large text was inspected at font scale 1.5 on that emulator.
- Notification construction tests assert requested sound, vibration, priority, local-only flags and actions. Repeated callbacks are checked using recorded requests, separate from system output.

## Not verified

- Android 10 rejected the debug process termination attempt. Its process-loss restart remains unconfirmed. Sticky recovery was not separately forced on either watch.
- Physical phones and watches, a paired phone/watch bridge test, TalkBack speech, hardware sound and vibration, Do Not Disturb, cooldown timing, channel sound and vibration overrides and actual cloud or cable migration remain untested.
- No production signing, Play review, external upload or video publication took place.

See [the walkthrough](Testing.md) for reproduction and the outstanding manual checks.
