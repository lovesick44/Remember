# Remember

An Android reminder app that calls you.

- **Call reminders**: at the set time the phone rings like an incoming call. Answer and the app speaks the reminder out loud in the caller voice you picked. Then tap **Done** or **Snooze 10 min**.
- **Alarm reminders**: ring with the phone's alarm sound and show **Dismiss** / **Snooze 10 min** straight away.
- **Snooze** rings the same reminder again 10 minutes later. A repeating reminder then goes back to its normal schedule; a one-time reminder is done after the snooze.
- **Today** tab: countdown to your next reminder and the reminders left later today.
- **All** tab: every reminder grouped by day. Tap a reminder to edit it, use the switch to turn it on or off, long-press for Star / Delete.
- **Settings** tab: alert permissions (full-screen call popup, notifications), caller voice with a test button, theme (Auto / Light / Dark), dynamic colour on Android 12+, and app version.
- **Road** tab ("The Old Road"): a jungle journey where every day is a stone on the map. Green stones are fully done, amber stones were missed, grey stones are rest days, and gates every 15 days are marked with ◆. Walked days earn relics, chapters (Fig Roots, Lotus Marsh, Canopy Walk, Moon Highlands) advance along the path, and each day holds its tasks, note, missed-yesterday carry-over ("Bring to today") and sealed notes that open 15 days later.
- **Pip the pangolin**: a small companion drawn on the call screen and on today's stone; Pip reacts to what is done, waiting or missed. You can turn Pip off in Settings → Check-in & Pip.
- **Add by voice**: tap the mic button on the Today/All tabs and say a reminder ("Remind me to call mom tomorrow at 7 pm"). The reminder sheet opens prefilled with the title and time; a note field is available too.
- **Spoken check-in**: after a call reminder finishes speaking, the app listens for "Done" or "Not yet" ("Snooze" also works) and records the result on that day's stone. It can be turned off in Settings → Check-in & Pip; the Done / Not yet buttons always work as a fallback.

## Build the APK from GitHub (no Android Studio)

1. Open the **Actions** tab.
2. Open the latest **Build APK** run.
3. Download the artifact **remember-debug-apk**.
4. Unzip it and copy `app-debug.apk` to your phone.
5. Install it. Allow install from unknown sources if asked.

A new build starts on every push to `main`.

## First run on the phone

Allow notifications when asked. Allow exact alarms when asked, so reminders fire on time.
On Android 14 and later, allow full-screen notifications (Settings tab → Alerts) to see the call screen on the lock screen.

## Tech

- Language: Kotlin
- Min Android: 8.0 (API 26)
- Uses: AlarmManager, full-screen intent notification, TextToSpeech, SpeechRecognizer (on-device when available), Ringtone, custom Canvas views, Material 3
