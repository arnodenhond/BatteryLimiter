# Foreground service declaration draft

Applies to the phone and standalone Wear OS releases. Each device monitors its own battery.
This draft has not been submitted. Play review and acceptance are outstanding.

## Type and purpose

Use `specialUse` with `FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_SPECIAL_USE`.

The manifest declares the following subtype.

> Continuously receive battery change broadcasts for timely, local alerts at user-selected charging and discharging thresholds. The user can stop monitoring from the foreground notification.

Battery Limiter's only function is to notify the user when to plug in or unplug a charger. After the user opens the app and allows notifications, the foreground service keeps a dynamic battery receiver registered while the screen is off or another app is visible. Eligible boots restore monitoring after first use. An unintentional process loss can cause Android to restart the service. No scheduled work, polling, network transfer or separate audio playback occurs.

## Impact of delay or interruption

Users may miss the moment the battery goes above their configured maximum or below their minimum. Delayed checks can arrive after the user needed to act. The battery changed broadcast requires a dynamically registered receiver. Periodic jobs cannot guarantee the receiver remains available between runs. The use case involves local system battery changes and fits none of the dedicated service types.

## User controls

The ongoing, low-importance notice offers Stop monitoring. A high-importance dismissible alert offers Silence for the current connection state. Stop preserves an outstanding alert. Reopening the app or the next eligible reboot can resume monitoring. Blocking notifications or the Battery alerts channel prevents monitoring when detected. The app supplies a shortcut to notification settings.

## Demonstration video checklist

- [ ] Record a phone and a standalone watch, showing the app name and each device's own battery.
- [ ] Show first launch, permission grant, two threshold controls and the ongoing notice.
- [ ] Leave the app. Demonstrate connection and a reading above the maximum, including the alert text and percentage.
- [ ] Demonstrate Silence, then a power transition and a low disconnected reading.
- [ ] Demonstrate Stop monitoring with an alert visible. Use Silence and show the service stays stopped.
- [ ] Reopen the app and show monitoring returning. Explain eligible reboot behavior.
- [ ] Disable notifications and show the blocked message, settings shortcut and absence of monitoring.
- [ ] Restore simulated battery state. Remove private information from the recording.
- [ ] Supply a reviewer-accessible video URL in Play Console. No video or URL has been published.

Review [Android foreground service types](https://developer.android.com/develop/background-work/services/fgs/service-types) and [Google Play declaration guidance](https://support.google.com/googleplay/android-developer/answer/13392821) before submission.
