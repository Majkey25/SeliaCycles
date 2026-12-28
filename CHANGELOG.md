# Changelog

## 1.4.1 - 2026-12-28

- Process long histories in one pass when grouping readings by cycle. Skip recalculating a forecast that is already saved.

## 1.4.0 - 2026-12-27

- Compare up to three calendar filters. Each keeps its own symbol and shows how many days match in the month. Tap a saved entry to edit just that field.

## 1.3.0 - 2026-12-27

- On phones, a floating dock shows the active tab with a moving indicator. The tablet layout keeps its side navigation.
- Tap **+** to open period, symptom and note shortcuts. The menu shows the date before you edit. Selecting Note focuses the existing note field. Closing the menu leaves your records unchanged.

## 1.2.3 - 2026-12-26

- Selia Cycles is now TideDiary. Calendars and backups stay in place. The app can still identify older event names when you review calendar entries.

## 1.2.2 - 2026-12-26

### Fixed

- Automatic backups check the saved file before reporting success. A missing or incomplete copy can be repaired even if the calendar has not changed.
- A failed folder or password change keeps the previous backup settings and copies.
- Changing the password or folder starts a separate backup history. Older copies remain in their original folder.

## 1.2.1 - 2026-12-26

### Fixed

- When you turn off cycle markings, the home screen widget now omits period and fertility patterns from the data it sends to the launcher.

## 1.2.0 - 2026-12-26

### Added

- Search the journal from History or the month calendar. Find a note, an imported detail or a symptom without remembering the date. Open a result to review or edit the day.
- Filter the calendar and journal by sleep, temperature, weight, cervical mucus, activity and medication.
- Pick a date directly on Today. Expand all symptoms for one-tap recording or open More details next to the daily check-in.
- Use the Czech [mobile web calendar](https://majkey25.github.io/SeliaCycles/app/) on a phone or tablet. Download an encrypted web backup to keep entries across sessions. Android and web backups have different formats.

### Fixed

- After changing months, the date picker opens in the visible month.
- At the custom symptom limit the app explains how to add another. Conflicting edits that exceed the limit keep the draft open.
- Daily suggestions use at most 181 dates. Changing months in the web calendar reuses the current history summary.

## 1.1.0 - 2026-12-23

### Added

- The first start asks when the last period began, so the first estimate appears at once. An existing backup can be loaded from the same screen.
- Today shows the whole week. Tap a day, or drag along the ring, to see and record any day of the cycle.
- Starting or ending a period can be undone.
- Automatic daily backup: encrypted copies of all calendars in a folder you choose. Manual backups can be protected with a password too.
- Ten more symptoms, including hot flashes and night sweats, and your own symptoms.
- History shows on which cycle days your symptoms repeat, and lists every cycle. Tap one to open it in the calendar.
- Contraception can be recorded on Today and directly from the reminder.
- During pregnancy Today shows the week and the estimated due date. After a positive test the app offers to pause period estimates.
- The calendar can jump to any date and back to today.
- Tablets, foldables and landscape phones use side navigation and two columns on Today.

### Changed

- The day overview starts with what you recorded and names the symptoms instead of counting them.
- The tracking goal changes Today: trying to conceive puts the fertile window first and adds the ovulation test.
- Settings show the current choices without opening each page.
- The back button returns to Today before it closes the app.
- Each calendar day is drawn as one element and the history is prepared in the background.

### Fixed

- Saving no longer waits for calendar synchronization.
- The privacy policy for Google Play now describes the age check in that edition.

## 1.0.0 - 2026-12-23

### Added

- Today shows the whole cycle as a ring, with one-tap mood, flow and symptom entries below it.
- Recorded temperature rises and positive ovulation tests place ovulation, move the next period estimate and teach the app your luteal phase. A fixed cycle length or a manual luteal phase still takes precedence.
- History charts temperature, weight and sleep, and points out repeated values outside the FIGO reference ranges.
- History saves a PDF for a doctor with cycle dates, bleeding, pain and symptom counts. Notes, intimacy and tests are left out.
- An optional app lock uses the phone's fingerprint, face or screen lock.
- Period reminders arrive at a chosen time.

### Changed

- Saving an entry writes only the changed days, and every screen shares one calculation of the cycle.
- Navigation bars, sheets and dividers follow the chosen palette.

### Fixed

- The app no longer flashes the default colors before a saved dark theme loads.
- The period reminder no longer arrives at an arbitrary hour.

## 0.9.0-beta.32 - 2026-12-12

- Preserve automatically filled future days when importing a calendar.
- Check backup size before writing to the selected file and stop cancelled exports when the file opens.
- Keep export errors visible after settings changes and skip the calendar reload after export.

## 0.9.0-beta.31 - 2026-11-20

- Check Play Age Signals on launch where Google Play requires age sharing.

## 0.9.0-beta.30 - 2026-10-31

- Remove the unused native path iterator dependency from optimized release bundles.

## 0.9.0-beta.29 - 2026-10-31

- Use the current AndroidX window API for edge-to-edge layout while retaining theme-aware system bar icons and keyboard insets.

## 0.9.0-beta.28 - 2026-10-31

- Keep period and fertility band colours consistent across month boundaries in the app and widget.
- Show original forecasts only when enabled in the calendar explanation, while retaining current and overdue predictions.
- Keep settings scroll position across navigation and recreation; scope the expanded overview to its month.
- Resize input screens for the keyboard and keep form actions reachable.
- Enable optimized resource shrinking for release builds.

## 0.9.0-beta.27 - 2026-10-24

- Remove external donation actions from Google Play builds while preserving them in GitHub APKs.
- Open the source directory directly from Play builds, keeping privacy and help links available.

## 0.9.0-beta.26 - 2026-10-22

- Make settings restoration from My Calendar imports an explicit choice while preserving existing sharing and reminder consent.
- Bind calendar copies to the app variant; keep ambiguous older copies available only through reviewed manual cleanup.
- Restrict widget and reminder profile routing to a private activity.
- Pin CI and Pages actions to immutable revisions.

## 0.9.0-beta.25 - 2026-10-13

### Added

- Material, AMOLED, Graphite, Sand and Mint palettes, separate light/dark custom colors, and adjustable text size.

### Fixed

- Calendar copies use guarded collection updates and deletions, including providers that reject item-URI selections. Sync remains OFF after failed cleanup.
- Local imports reject views and oversized payloads; larger valid backups round-trip without the default cursor-window limit. Restore preserves local reminder choices and authentic forecast snapshots.
- Fertility estimates stop presenting an overdue cycle as a current ovulation window. Confirmed period edits replace conflicting reconstructed fertility markers while retaining saved forecasts for comparison.
- Comparison statistics count each matched recorded start once and explain their matching limits.
- Profile deletion, widget reads and reminder delivery share the existing profile lock. Missing profiles cannot recreate deleted databases or deliver stale notifications.
- Settings updates preserve concurrent period changes. Inactive custom palettes retain their exact colors until edited; the color picker no longer changes colors merely by opening it.
- Calendar and editor state survive navigation; large-text actions wrap, and important symptom guidance remains visible before ordinary self-care advice.
- File-based device-transfer backup is enabled explicitly; cloud backup remains excluded.
- Historical estimates remain visible in the current month when predictions are paused. Future estimates remain hidden.
- Local readers receive records and settings from one database transaction. Repeated snapshot inserts retain the original without turning an ignored duplicate into a read failure.
- Period-editor weekdays remain aligned at the supported date boundary; calendar copies exclude events ending before the first mirrored day.

## 0.9.0-beta.24 - 2026-10-07

### Added

- Resizable home-screen calendar widget with month navigation, Today and tap-to-open dates.
- Each widget stays bound to its chosen local profile and follows the app theme by default. Cycle markings are opt-in.
- Per-widget background transparency, background/text/accent colors, a color preview and reset controls. Cancel keeps saved settings unchanged.
- Widget updates after local record or appearance changes. Deleted or unavailable profiles clear the displayed records instead of showing another profile.

## 0.9.0-beta.23 - 2026-10-04

### Fixed

- Explicit calendar cleanup now previews legacy Selia copies without Android provider metadata. Choose the calendar and select the events before deletion.
- Known profile ownership is preserved. Title-only copies are marked as profile unknown and never selected automatically.
- New copies retain a profile reference in their description, allowing reconciliation after provider metadata loss without duplicating events.
- Cleanup rechecks each selected event and guards deletion against changes after preview. Calendar-edited notes are preserved.
- All supported language resources are bundled so older localized titles can be recognized offline.

## 0.9.0-beta.22 - 2026-10-03

### Fixed

- Calendar sync persists OFF before cleanup. Failed deletion or revoked permission cannot restart event creation after reload or restart.
- Calendar copies stop at two months ahead. Cleanup removes only Selia events for the selected profile and can be retried independently.
- Legacy calendar selections start disabled after this update. Select a calendar explicitly to reconnect.

### Added

- Separate contraception records, calendar filtering and optional daily reminders for profiles using hormonal contraception.
- User-selected reminder time with Android precise-alarm access and an inexact fallback. Records never imply a confirmed dose without user input.
- Database and local backup migration preserve contraception records and settings; importing a backup does not enable reminders.

## 0.9.0-beta.21 - 2026-09-22

### Added

- Self-care prioritizes the selected day's symptoms, mood, energy, sleep and cycle context, with food ideas and additional everyday care.
- Food instructions open without a timer. Timed activities retain pause/resume and recreation recovery.
- Four suggestions are shown first; other options expand on demand. Daily information can be edited directly from self-care.
- Localized care content in all six languages and expanded self-care terms, evidence and privacy disclosures.

### Changed

- Repeated general disclaimers move to linked terms. Relevant activity precautions and serious-symptom guidance remain beside the advice.
- Self-care remains accessible when no cycle phase can be estimated.

## 0.9.0-beta.20 - 2026-09-19

### Fixed

- The daily information editor keeps its title and close button above the scrolling form, including when the keyboard is open.
- Repeated editor tests retain screenshots and verify closing without first scrolling back to the header.

Beta.19 was withdrawn before Play review after an intermittent editor check failed. Beta.20 includes its fertility, guidance, and profile changes.

## 0.9.0-beta.19 - 2026-09-19

### Fixed

- Ovulation estimates follow corrected period dates in past months without overwriting saved period forecasts.
- Phase guidance respects a recorded shorter period. Personal menstrual mood summaries compare nearby bleeding days instead of pooling the whole phase.

### Added

- Early, middle, and later bleeding-day guidance with care options and source links in all six languages.
- Named local profiles have selectable icons and a direct Add profile action. Profile editors wait for successful saving.
- The luteal setting explains how its days are counted and why the result is still an estimate.

## 0.9.0-beta.12 - 2026-09-05

### Added

- Month overview with recorded-day counts, separate timelines, every overlapping period, date links, and summaries of recorded mood, energy, pain, and sleep.
- Independent automatic/manual cycle and period length settings with a live prediction preview.
- Isolated physical-device tests for editing, future recalculation, backup round trips, recreation, and rapid settings updates.

### Fixed

- Long recorded cycles are no longer split into invented shorter cycles or hidden from history.
- Irregular history widens date estimates; future periods retain their uncertainty ranges.
- Reconstructed estimates are clearly labeled and excluded from saved-prediction accuracy.
- Daily detail and monthly calendar agree on historical and short-cycle fertility windows. Incompatible cycle/luteal lengths pause fertility estimates with an explanation.
- History averages use observed records rather than manual prediction lengths.
- Older background operations cannot overwrite newer settings, import previews, or deletion results.
- Status updates reuse existing cycle calculations. On Huawei Android 10 with 10,000 synthetic daily records, median status-copy time dropped from 14.63 ms to 0.0052 ms across 21 warmed samples.
- Dark-mode system icons, light-theme accent contrast, and custom-palette text remain readable.
- The relief-care sheet remains open across screen recreation.

## 0.9.0-beta.11 - 2026-09-04

### Changed

- The launcher and Play Store icon now use one clear calendar mark with a red tracked-day drop, transparent outer space, and safer adaptive-icon scaling.
- Theme controls, calendar-day selection, switches, and long information dialogs now expose clearer accessible behavior.
- The period editor follows the user's configured first day of week and unsaved editor or care-timer state survives screen recreation.
- The public privacy page now explains local unencrypted `.pc` export.

### Fixed

- An expected period no longer disappears or jumps forward by a full cycle immediately after its predicted start. The dashboard now shows how many days late it is while future fertility stays on the next cycle.
- Current live estimates take priority over overlapping saved historical estimates without deleting the historical baseline.
- Maximum-size exports stay within the reader's container-entry limit, and the store cannot grow beyond the supported backup size.
- Imported backups cannot enable partner calendar visibility, replace newer local forecast history, or fail merely because a snapshot month already exists.
- Invalid imported forecast dates are rejected before persistence.
- Deleting local data succeeds even when Calendar access was revoked; calendar cleanup resumes when access returns.
- Delayed reminders still arrive within their configured window, but only once per predicted period.
- Calendar mirroring no longer rewrites recorded events only because their private description is intentionally preserved.
- Today data refreshes after the local date changes while the app is backgrounded.

## 0.9.0-beta.10 - 2026-09-04

### Fixed

- Historical days no longer offer the quick period end action, which could unintentionally shorten an earlier period. Exact past dates remain editable through the period-day editor.
- The daily information action now uses a clear plus icon when adding information and a pencil when editing it.

## 0.9.0-beta.9 - 2026-09-01

### Added

- A period-day editor can add, remove, shorten, extend, split, or clear exact bleeding days without deleting other daily information.

### Fixed

- Adding, editing, or deleting symptoms, mood, pain, notes, and measurements no longer starts or removes a period.

### Changed

- The day overview now separates `Edit period` from `Add/Edit information`.
- Calendar information uses a short blue underline instead of a dot. Menstruation alone never creates the underline, and the old period-overlap underline is gone.

## 0.9.0-beta.8 - 2026-09-01

### Added

- Calendar filters for up to three locally used symptoms or experiences without adding icons to day cells.
- Personal symptom-by-phase patterns after at least three observations across two completed cycles.

### Fixed

- A newly recorded period no longer revives a stale saved estimate as the next live period, fertility window, ovulation date, or mirrored event.
- Calendar mirroring no longer rewrites provider events whose dates, labels, visibility, and status are already current.

### Changed

- Calendar collections and localized day descriptions avoid repeated work during recomposition.
- Legacy Android backups allow reproductive data only for device-to-device transfer, and the Gradle wrapper now verifies its distribution checksum.

## 0.9.0-beta.7 - 2026-09-01

### Added

- Optional phase details now cover emotions, relationships, social energy, food, movement, rest, and personal patterns with medical disclaimers.
- Relief care now recommends a smaller set of activities for the selected phase.

### Changed

- Predicted periods use a quiet red tint while recorded bleeding stays prominent.
- Fertility and ovulation highlights are less dominant, and the calendar legend uses full-width rows.
- System, light, and dark modes now fit in one compact row.
- Phase cards use the full content width, settings categories are tighter, and the trying-to-conceive goal no longer uses a stroller icon.

## 0.9.0-beta.6 - 2026-09-01

### Fixed

- Current calendar, Today, fertility, and calendar sync now use one coherent live prediction instead of mixing it with a saved monthly baseline.
- The month overview shows the full predicted period range and labels a differing saved start window separately.
- Fertility windows no longer overlap a period because of a stale current-month snapshot.

### Changed

- Combined Cycle and tracking with Profile into one Cycle and profile settings page.

## 0.9.0-beta.5 - 2026-09-01

### Changed

- Renamed the local backup section to Import and export and removed third-party brand wording from user-facing copy.
- Reverified a real 154,036-byte `.pc` backup through the device import preview without merging it.

## 0.9.0-beta.4 - 2026-09-01

### Changed

- Release builds now use R8 code/resource optimization and include deobfuscation metadata.
- Release bundles request all native debug metadata available from dependencies for Play crash diagnostics.

## 0.9.0-beta.3 - 2026-08-31

### Added

- Local compatible `.pc` export with full-fidelity Selia data for lossless re-import.
- Compact linked Today dashboard and expanded guided relief care.

### Fixed

- Manual cycle and period lengths now immediately control future estimates.
- Starting a period records only the confirmed day; ending it fills the completed span.
- Future-period cards now open the matching date and phase cards open focused guidance.
- New installs use the Light theme and Ocean palette.
- ImageGen-designed launcher artwork now uses a white rounded calendar and red drop on a black circular mark with transparent adaptive-icon margins.

## 0.9.0-beta.2 - 2026-08-31

### Fixed

- Launcher and Google Play icons now preserve the supplied three-arrow, double-ring geometry with an inverted white/black palette, unchanged red drop, and separate safe crops for Play and adaptive launcher masks.
- Czech phase guidance now uses natural phrasing for wanting more contact with people instead of an awkward comparative adjective.

## 0.9.0-beta.1 - 2026-08-30

### Added

- Semantic icons for navigation, settings, profile choices, trackers, calendar states, and history.
- Cautious phase guidance, optional self-care timers, and a six-cycle history chart.
- Full-history saved estimates, adolescent profile ages, and per-cycle period/fertility detail.
- Aggregate saved-prediction accuracy with average error and in-range count.
- Gentle warmth and massage routines with explicit safety wording.
- Ready-made HSV color picker, custom-palette presets, and optional exact hex entry.
- Home-screen visibility controls for phase guidance, self-care, and expanded cycle details.
- Device, sun, and moon icons for theme mode; the editable custom palette now has a clear pencil action and explanation.
- Optional Simple mode that keeps period prediction while hiding fertility and ovulation details without deleting data.
- A confirmed Remove period action that clears one connected period while preserving notes and other daily values.
- Hydration, quiet rest, and foot-massage care routines with distinct icons and safety wording.

### Changed

- Home now prioritizes cycle day, next period, fertile window, ovulation, and the Start/End action.
- Calendar supports horizontal month swipes, shows muted adjacent-month dates, and opens an adjacent day after switching to its full month.
- Calendar keeps period and fertility tracks independent during overlaps and uses consistent customizable color roles.
- Tablet content is centered at a readable width instead of stretching edge to edge.
- Calendar legend is fully hidden below one explanation control until requested.
- Recorded menstruation stays prominent red and optional user-entry markers stay blue across preset themes; both remain editable in the custom palette.
- Default color roles now use strong red for menstruation, gold for estimated ovulation, and teal for the fertile window; custom palettes keep the same editable roles.
- Phase guidance names the current phase and separates physical signs from emotions and energy.
- Launcher icon uses a white adaptive background with a black cycle mark and red drop.
- Google Play icon, feature graphic, and screenshots now match the current app.
- Pregnancy and menopause use the neutral daily-log action instead of offering to start a period.
- Cycle analysis now uses one clean line graph instead of overlapping bars and points.
- Day, editor, and self-care sheets open full height with explicit close controls and scroll independently from sheet gestures.
- Period and ovulation icons now use simpler water-drop and sun symbols.

## 0.8.0-beta.1 - 2026-08-30

### Fixed

- Day overview shows prediction-versus-reality only on relevant period days.
- Future recorded periods no longer appear as completed history.

### Changed

- Calendar legend now appears before the month grid and the add button no longer covers calendar content.
- History separates completed starts from future recorded entries.

## 0.7.0-beta.1 - 2026-08-30

### Fixed

- A future recorded period remains the next cycle boundary instead of pushing fertility one cycle ahead.
- Next-month prediction baselines remain visible after recorded reality is added.

### Changed

- Today now leads with one Start/End action and an always-visible next period, fertile window, and ovulation timeline.
- Calendar shows a compact month overview above the grid and keeps connected fertile and ovulation days visible.
- Day overview removes repeated guidance and keeps optional details secondary.

## 0.6.0-beta.1 - 2026-08-29

### Added

- One-tap period start and end; start fills the learned or configured usual length.
- Local `.pc` import with preview and non-destructive merge.
- Profile goal, life situation, body context, and configurable luteal phase.
- Forest, Sunset, Lilac, and custom color palettes.

### Changed

- A day opens with status, saved estimate comparison, fertility, recorded values, and legend before optional detailed editing.
- Pregnancy, menopause, hormonal contraception, and perimenopause settings suppress estimates that are not appropriate for that situation.
- Bottom-sheet gestures no longer compete with the day-content scroller.

## 0.4.0-beta.1 - 2026-08-29

### Added

- Saved or reconstructed monthly estimates shown beside recorded reality.
- Estimated ovulation, fertile window, cycle phase, and evidence-gated personal mood trend.
- Connected calendar spans with visible recorded/estimated overlap.
- Optional native calendar mirror for installed Google Calendar, Outlook, Exchange, or local providers.
- Optional plain-language Partner view without a partner account.

### Changed

- Calendar mirroring exposes short cycle labels only; private notes, symptoms, measurements, intimacy, and raw moods remain local.

## 0.3.0-beta.1 - 2026-08-28

### Added

- Robust local prediction that handles missed tracking cycles and isolated outliers.
- Recorded or estimated windows for the current and next month.
- Direct Android device-to-device transfer without normal cloud backup.

### Removed

- Google/Firebase account sync and partner calendars.
- Manual backup/restore, `.pc` import, and Health Connect import.

## 0.1.0-beta.1 - 2026-08-28

### Added

- Offline daily period, flow, symptom, mood, and note tracking.
- Calendar estimates, history, Czech and English languages, themes, and reminders.
- Encrypted manual backup, Android Auto Backup, and atomic restore.
- Read-only Health Connect menstruation import with explicit consent.
- Local data deletion, privacy policy, Google Play declarations, and CI.
