# Madar

A personal life system with a proactive secretary powered by Claude.

- **Today**: three rings (focus, balance, habits), Madar's daily brief and questions, priorities picked by the balance engine, habits.
- **Areas**: every area of life gets a weekly share of your focus hours by weight. An area that falls behind or goes untouched rises to the top on its own.
- **Notebook**: ideas, drafts, scripts, images and links for every project.
- **Balance**: where your time went, weekly review, weights.
- **Ask Madar**: Assistant (tasks, calendar, messages, calls, alarms, reminders), Director (artistic feedback) and Mentor (what to learn next).
- **Secretary**: scheduled check-ins with answer buttons, an evening question about tomorrow you can answer from the notification, and a background heartbeat that nudges you when an area is neglected.

## Install on Android

1. Open the latest release on your phone: Releases › latest › `Madar-x.y.z.apk`.
2. Open the file and tap **Install**. Android asks once to allow installs from your browser or files app.
3. In Madar, open **Settings** (gear on Today):
   - paste your Claude API key (it stays on the phone),
   - allow notifications, exact timing and background running.

Each push to `main` builds a new signed APK and publishes it as a release. New versions install over the old one and keep your data.

## Build

`npm ci && npx cap sync android && cd android && ./gradlew assembleRelease`

The web app lives in `www/` (`index.html`, `runner.js` for the background heartbeat, `seed.js` for the starting areas and projects). Native extras (alarms, calendar, battery, links) are in `android/app/src/main/java/com/hamza/madar/MadarSystemPlugin.java`.
