# Battery Limiter

Battery Limiter reminds you to connect or disconnect a charger. You control charging yourself.
The Android and Wear OS apps work independently, including on an unpaired watch.
Everything stays on the device. There is no account, network access, analytics or synchronization.

## How it works

- Open the app and allow notifications. When blocked, monitoring stops. Use **Notification settings** to restore access, including the Battery alerts channel, then return to the app.
- Set **Minimum** (0–49%, initially 33%) and **Maximum** (51–100%, initially 66%). On a watch tap a picker to select it, then swipe or use the crown. Every accepted step saves locally. Changing a threshold by itself leaves existing alerts untouched.
- Each Android battery broadcast supplies the power connection and battery reading. The percentage rounds to the nearest integer, with halves rounding up. At 66.5% the app uses 67%. At 32.5% it uses 33%.
- While plugged in, readings strictly above Maximum request **Disconnect charger**. While unplugged, readings strictly below Minimum request **Connect charger**. Equality stays quiet. Use 0 and 100 to disable either end.
- Every qualifying broadcast requests the same alert ID. Dismissing the alert allows a later broadcast to bring it back. **Silence** dismisses it for this power session, until an observed connection change or a reboot.
- **Stop monitoring** on the ongoing notice leaves an existing battery alert usable. Reopen the app to restart, or wait for the next eligible boot. Android can delay or prevent startup, especially following a system force-stop. A complete unplug/replug cycle while stopped is invisible if the final state is unchanged.
- System notification controls determine sound, vibration and visibility. Both notices are local to their originating device. A watch and phone can alert at different times.

## Build

Use Android Studio with JDK 25 and an Android SDK containing platform 37.2 and Build Tools 36.0.0. Install platform-tools for device testing. Set ANDROID_HOME or supply sdk.dir in local.properties. The checked-in Gradle 9.6.0 wrapper includes the distribution checksum. Allow dependency downloads on first build.

```sh
./gradlew test lint
./gradlew :mobile:assembleDebug :wear:assembleDebug assembleDebugAndroidTest
./gradlew :mobile:bundleRelease :wear:bundleRelease
```

Use gradlew.bat on Windows. The mobile and wear modules each write a debug APK under build/outputs/apk/debug/ and an unsigned release AAB under build/outputs/bundle/release/. Install the appropriate APK on each device. Both use the same application ID.

## Project map

| Module | Responsibility |
| --- | --- |
| mobile | Material 3 sliders and mobile launcher |
| wear | Wear Compose Material 3 pickers, rotary focus, watch metadata and launcher |
| shared | Decision function, DataStore, notification permission lifecycle, service, boot and actions |

The service consumes only dynamic battery callbacks. It never polls, queries battery state or requests a wake lock.
A coordinator serializes preference writes and alert decisions. A stored boot count distinguishes a reboot from process recreation. The notification carries its own immutable action identity so Silence can run without a service.
The system backup and transfer rules exclude DataStore.

See [testing](docs/Testing.md), [compatibility](docs/Compatibility.md), [release notes](docs/Release.md) and the [Play declaration draft](docs/Play-Declaration.md).

## License

[MIT](LICENSE). The copyright year and rights holder still need confirmation. The license contains placeholders for both.
