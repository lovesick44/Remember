# Remember

An Android reminder app that calls you.

- **Call reminders**: at the set time the phone rings like an incoming call. Answer and the app speaks the reminder out loud in the caller voice you picked — the title, then the note if there is one; long reminders are read out in full (split into parts and queued, so text-to-speech limits do not cut them off). Then tap **Done** or **Snooze 10 min**. While the call screen is open the notification is hidden, so the reminder never shows twice; if you leave the call screen while it is still ringing, one notification with Answer / Decline stays in the status bar.
- **Alarm reminders**: ring with the phone's alarm sound and show **Dismiss** / **Snooze 10 min** straight away.
- **Notify reminders**: a third alert mode. No call or alarm screen: at the set time a notification appears in the status bar with **Done** and **Snooze 10 min**. Pick Call, Alarm or Notify in the reminder sheet, or say "notify" when adding by voice.
- **Snooze** rings the same reminder again 10 minutes later. A repeating reminder then goes back to its normal schedule; a one-time reminder is done after the snooze.
- **Today** tab: countdown to your next reminder and the reminders left later today.
- **All** tab: every reminder grouped by day. Tap a reminder to edit it, use the switch to turn it on or off, long-press for Star / Delete.
- **Callers** tab (4th tab): who rings you. A featured card shows your chosen caller, and below it every voice the phone's speech engine offers is shown as a tile with an avatar, a friendly name (like Arjun, Ananya or Diya), Male/Female, the accent and On-device/Online. Tap a tile to make that voice your caller, tap the play badge for a short sample. Voices are grouped into Studio (only when your phone lists Google's Studio voices, e.g. Pixel 8+ or Galaxy S25+), your phone's own accent, and other accents. Voices come from Android's built-in speech engine; names are friendly labels mapped from the engine's voice codes.
- **Settings** (gear at the top right): a two-column grid of tiles, each opening its own pane — Alerts (full-screen call popup + notification permissions), Appearance (theme Auto / Light / Dark, dynamic colour on Android 12+), Caller voice (shortcut to the Callers tab), Check-in & Pip, Test (send a test call or test notification 5 seconds from now), About (app version and link to the phone's Text-to-speech settings).
- **Single + / mic dock**: one floating pill on Today and All with the add (+) button and the record (mic) button side by side.
- **Road** tab ("The Old Road"): a jungle journey where every day is a stone on the map. Green stones are fully done, amber stones were missed, grey stones are rest days, and gates every 15 days are marked with ◆. Walked days earn relics, chapters (Fig Roots, Lotus Marsh, Canopy Walk, Moon Highlands) advance along the path, and each day holds its tasks, note, missed-yesterday carry-over ("Bring to today") and sealed notes that open 15 days later.
- **Pip the pangolin**: a small companion drawn on the call screen and on today's stone; Pip reacts to what is done, waiting or missed. You can turn Pip off in Settings → Check-in & Pip.
- **Add by voice**: tap the mic button on the Today/All tabs and say a reminder. "Remind me about take medicine" or just "about take medicine" sets the title; "today", "tomorrow", "in 3 days", "on the 25th", "25 December", "December 25" or "25/12" set the date; "once", "daily", "twice", "4 times a day" or "every Monday" set the repeat (times a day ring evenly spaced from the reminder's own time); "call" is the default alert, say "by call", "alarm" or "notify" to pick it, and "note bring the file" fills the optional note. The reminder sheet opens prefilled with everything heard so you can check it before saving.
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
On Android 14 and later, allow full-screen notifications (gear → Settings → Alerts) to see the call screen on the lock screen.

## Tech

- Language: Kotlin
- Min Android: 8.0 (API 26)
- Uses: AlarmManager, full-screen intent notification, TextToSpeech, SpeechRecognizer (on-device when available), Ringtone, custom Canvas views, Material 3
