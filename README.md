# Selia Cycles

[![Android CI](https://github.com/Majkey25/SeliaCycles/actions/workflows/android.yml/badge.svg)](https://github.com/Majkey25/SeliaCycles/actions/workflows/android.yml)
[![Android 10+](https://img.shields.io/badge/Android-10%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com/about/versions/10)
[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

<p align="center">
  <img src="docs/play-store/assets/icon-512.png" width="180" alt="Selia Cycles calendar icon">
</p>

Selia Cycles is a private period calendar for Android. It records bleeding, spotting, flow, symptoms, mood, cervical mucus, ovulation and pregnancy tests, pain, energy, stress, activity, medication, weight, basal temperature, sleep, intimacy, and notes without an account, ads, analytics, or network permission.

## Features

- Open the [Czech web calendar](https://majkey25.github.io/SeliaCycles/app/) on iPhone, iPad or desktop. The public web app keeps entries only in the open page. Download an encrypted web backup before leaving. See [web privacy](https://majkey25.github.io/SeliaCycles/#web) and the [web guide](web/README.md).
- Search the Android journal by notes, imported details and symptom names. Use the calendar to start with a single month and the active filters, or open History to search all dates. Open any result to review and edit its day.
- Tap the date on Today to jump to a day. Expand the symptom list to record an infrequent symptom without opening the full editor.

- Separate local calendars with a profile switcher. Simple, Standard, and Detailed modes change the amount of information shown without deleting hidden records.
- Daily fertility labels share the calendar calculation. Detailed mode also shows the uncertainty around estimated fertile days. These are not pregnancy probabilities or safe-day labels.
- A full-width period-entry button below the month grid. Today has the stronger circle; the selected date has a quieter outline.

- Calendar-first Material 3 UI. Period started fills the expected duration in one action; Period ended confirms the completed range and removes the remaining automatically filled days.
- Direct period-day editing can add, remove, shorten, extend, split, or clear exact bleeding days while preserving other daily information.
- New period entries use the configured or learned duration. Automatically filled days persist and use the period color, but remain separate from confirmed bleeding in duration learning and recorded statistics. Individual days, including automatically filled future days, remain editable.
- The first start asks for the date of the last period and usual lengths, or loads a backup.
- Today shows the current cycle as a ring in the calendar's own colors, the week around it, one-tap mood, flow, symptom and contraception entries, and linked dates for the next period, fertile window and ovulation. Tap a day or drag along the ring to see and record another day.
- Starting and ending a period can be undone.
- Temperature rises and positive ovulation tests refine the estimates. See [How signals change an estimate](#how-signals-change-an-estimate).
- Swipeable month calendar with connected tracks, muted adjacent-month dates, and adjacent-day navigation into the correct full month.
- Resizable home-screen month widget with a fixed local profile, app colors, light/dark/system mode, month navigation, and tap-to-open dates. Cycle markings are opt-in during setup.
- Calendar color key stays fully hidden below one explanation control until requested.
- Optional Calendar filters show the existing blue marker only on dates matching up to three locally used trackers.
- Clear customizable color roles: prominent red menstruation and a short blue underline only for optional user information, with ovulation and fertility kept visually separate.
- Next period, fertile window, and ovulation stay together in one visible cycle timeline.
- Optional phase guidance and local self-care timers with cautious medical wording.
- Phase guidance covers physical signs, emotions, and energy for menstrual, follicular, estimated ovulation/fertile, and luteal phases.
- Optional details add relationships, social energy, personal patterns, food, movement, and rest without treating phase stereotypes as facts.
- Cycle-length analysis and a list of every recorded cycle on one scale, with period, fertile window and estimated ovulation. Each cycle opens in the calendar.
- Clean line-only cycle-length graph with exact values per recorded cycle, plus temperature, weight and sleep charts.
- A note when several recent cycles fall outside the FIGO reference ranges, with a link to the source.
- PDF report for a doctor with cycle dates, bleeding, pain and symptom counts. It leaves out notes, own symptoms, intimacy and tests.
- Optional app lock with the phone's fingerprint, face or screen lock.
- Saved-prediction accuracy summarizes average start-date error and results inside the original range.
- A symptom timeline shows on which cycle days symptoms repeat, once they appear in at least two cycles. It names a busiest time only when the records are concentrated there.
- The user's own symptoms next to the built-in ones.
- Pregnancy week and estimated due date, counted from the last recorded period.
- Personal estimates based on recorded intervals, with isolated outliers excluded from typical length and retained in the uncertainty range. Long cycles are never silently divided into invented cycles.
- Recorded or estimated windows for this month and next month.
- Real bleeding starts immediately re-anchor future estimates.
- Saved monthly estimates stay visible beside recorded reality.
- Saved estimates extend across the complete recorded history; only future estimates keep changing.
- Estimated ovulation, fertile window, cycle phase, and personal mood trends with clear evidence limits.
- Daily fertility status plus recorded cervical-mucus and ovulation-test signals; no false ovulation confirmation.
- Complete reproductive and wellbeing trackers kept behind one optional More details control.
- Connected period and fertility spans in the month calendar.
- Optional mirror to an existing Google Calendar, Outlook, Exchange, or local Android calendar.
- English, Czech, Slovak, German, Polish, and Spanish.
- Combined cycle and profile settings for predictions, tracking goal, life situation, body context, and luteal phase.
- Clear device, sun, and moon theme controls plus six palettes, a pencil-marked custom option, a color picker, and optional exact hex values.
- Local import and export with no upload. A backup can be protected with a password (`.selia`) or stay compatible (`.pc`); both preserve the complete local record.
- Optional automatic backup keeps the three latest encrypted daily copies per calendar and backup setup. Changing the folder or password starts a separate history. Keep your previous password to open older copies and remove them manually when you no longer need them.
- Optional local period reminders at a chosen time.
- Android device-to-device transfer during new-device setup without ordinary cloud backup of reproductive data.
- One-action deletion of all local app data.
- Separate period and daily-information editors prevent optional tracking changes from altering menstruation dates.
- Expanded month overview with recorded-day counts, separate timeline rows for reality and estimates, all overlapping date ranges, and observed mood, energy, pain, and sleep summaries.
- Independent automatic/manual cycle and period lengths with a live settings preview.

Existing local records remain in the SQLite database across normal app updates. Selia Cycles has no Selia cloud or partner account. A selected backup is read and merged locally. An exported file is created only after the user chooses a destination. A `.pc` file is not encrypted, so it should be stored securely. See [protected backups](#protected-backups) for the encrypted format. If calendar mirroring is enabled, short cycle labels are copied through Android to the selected provider; notes and raw health details are never mirrored.

## How signals change an estimate

Without any signals, ovulation is counted back from the next period by the luteal phase length, 14 days by default.

| Recorded signal | What the app does |
| --- | --- |
| Three temperatures above the previous six, the third at least 0.2 °C higher, and most of the next readings stay high | Places ovulation on the day before the rise |
| A positive ovulation test, when no temperature rise is found | Places ovulation on the day after the first positive test of the last run |
| Signals in at least two completed cycles | Uses your median luteal phase for the remaining cycles |
| A signal in the current cycle | Moves the next period to that ovulation plus the luteal phase |

[OvulationSignals.kt](app/src/main/java/com/majkeylab/seliacycles/OvulationSignals.kt) holds these rules. A fixed cycle length keeps the next period where you set it. Signals are ignored during pregnancy, menopause, perimenopause and hormonal contraception. The result is still an estimate and does not confirm ovulation.

## Protected backups

A `.selia` file is a complete `.pc` backup encrypted with a password. [BackupCrypto.kt](app/src/main/java/com/majkeylab/seliacycles/BackupCrypto.kt) defines the format.

| Part | Value |
| --- | --- |
| Key | PBKDF2-HMAC-SHA256, 600,000 iterations, random 16-byte salt |
| Encryption | AES-256-GCM with a random 12-byte nonce for every file |
| Header | Magic, version, iterations, salt and nonce, all authenticated |

Nobody can recover a forgotten password. [Automatic backup](app/src/main/java/com/majkeylab/seliacycles/AutoBackup.kt) keeps the derived key, not the password, in the app's private storage. The key protects copies that leave the phone. It adds no exposure on the phone itself, where the same storage already holds the records.

## Home-screen widget

Each widget keeps its own profile selection. If two widgets show different markings for the same day, check the selected profile and the visibility switch on each widget before editing the calendar.

```mermaid
flowchart TD
    Profile["Selected local profile"] --> Month["Month view"]
    Prefs["Settings for this widget"] --> Month
    Month --> Show{"Show markings?"}
    Show -->|Yes| Marked["Calendar with cycle markings"]
    Show -->|No| Plain["Calendar without markings"]
```

[Widget configuration](app/src/main/java/com/majkeylab/seliacycles/CalendarWidgetConfiguration.kt) controls what appears on the home screen. Hiding markings leaves the [local profiles](app/src/main/java/com/majkeylab/seliacycles/LocalProfiles.kt) and their records in place.

Add the calendar widget from **Settings > Appearance and language > Add calendar widget**, or from your launcher's widget picker. Choose its profile and whether to show cycle markings. Tap the three-dot control to change those choices. Today returns to the current month; changing records or appearance in the app refreshes existing widgets.

Each widget also has its own background transparency and optional background, text, and accent colors. The color picker and preview are available during setup or reconfiguration. Reset restores the app colors and an opaque background; Cancel leaves saved settings unchanged. Text contrast on a transparent widget depends on the wallpaper behind it.

## Build

Backups containing automatically filled days require Selia Cycles beta.18 or newer for lossless restore. Backups with own symptoms or the symptoms added in 1.1.0 require version 1.1.0, and so do password-protected files. Earlier backups remain supported. The compatible external calendar records contain confirmed bleeding; the Selia payload also preserves automatically filled days.

Requirements: JDK 17 and Android SDK 37.

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug bundleRelease --console=plain
```

The default release bundle is unsigned. Publication uses an external upload keystore that is never committed. See [release signing and publication](docs/RELEASE.md).

## Device tests

`qa` uses `com.majkeylab.seliacycles.qa` and its own database. Instrumentation refuses to seed data outside that package. Reserve the shared physical phone before running:

```powershell
.\gradlew.bat assembleQa assembleQaAndroidTest --console=plain
adb -s BQLDU19927002646 install -r app/build/outputs/apk/qa/app-qa.apk
adb -s BQLDU19927002646 install -r app/build/outputs/apk/androidTest/qa/app-qa-androidTest.apk
adb -s BQLDU19927002646 shell am instrument -w -r -e class com.majkeylab.seliacycles.CycleAcceptanceTest com.majkeylab.seliacycles.qa.test/androidx.test.runner.AndroidJUnitRunner
```

The device suite covers independent automatic settings, period start/edit/removal and future recalculation, draft recreation, monthly navigation, and `.pc` re-import over existing snapshots without widening partner access.

## Privacy and medical scope

See the [privacy policy](PRIVACY.md) and [Google Play declarations](docs/play-store/DATA_SAFETY.md).
The public policy is published at <https://majkey25.github.io/SeliaCycles/>.

Predictions are calendar estimates. They do not diagnose a condition, confirm ovulation, or provide contraception.

## Support

Use [GitHub Issues](https://github.com/Majkey25/SeliaCycles/issues) for bugs. For privacy questions, email [majkeylab@gmail.com](mailto:majkeylab@gmail.com).

## Contributing

Anyone can contribute. See [Contributing](CONTRIBUTING.md) for the fork-and-PR process and how to check your change.

## License

Original source code is available under the [MIT License](LICENSE). Third-party components retain their own terms. See [third-party notices](THIRD_PARTY_NOTICES.md).

[Earlier copies](https://github.com/Majkey25/SeliaCycles/tree/5c0da5989954463ed312e829e602b96adf71213e) distributed under the [Apache License 2.0](LICENSES/Apache-2.0.txt) retain that grant.
