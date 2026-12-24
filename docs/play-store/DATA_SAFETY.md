# Google Play declarations

Current source reference: code 42, version 1.1.0. Source permissions rechecked December 23, 2026. Saved Play form checks remain dated below.

## Data safety

- Data collected: **No**.
- Data shared: **No**.
- Ads: **No**.
- Account creation: **No**.
- App access restrictions: **No**.
- Local deletion: **Settings > Data and transfer > Clear this calendar** clears the selected profile. **Manage profiles > Delete profile** removes an additional profile. Android app-storage deletion removes all local profiles.
- Network permission: **No**.
- Android device-to-device transfer may copy private app data during new-device setup. Normal cloud backup is blocked.
- User-selected compatible `.pc` backups are read and merged locally. They are not uploaded.
- User-requested exports are written only to the selected Android file-provider destination. A `.selia` export is encrypted with the user's password; a `.pc` export is not encrypted. A cloud-backed provider may upload the file under its own terms; Selia Cycles has no upload service.
- Clearing app data does not delete exported files or provider-held copies. Users must delete these separately.
- Optional Android calendar read/write permission lists writable calendars and mirrors short cycle labels to the calendar the user selects.
- Selia Cycles does not upload calendar or cycle data to a MajkeyLab service. A selected calendar provider may synchronize the user-directed copies under its own terms.
- The calendar transfer is an explicit user-initiated action with an in-app disclosure before the runtime permission and target selection; Google Play lists this as an exception from the Data safety "shared" disclosure.
- External support, source, and privacy links open in the browser without attaching cycle data. Browser connections and any support correspondence are described in the privacy policy.

## Health apps declaration

- Health feature: **Period Tracking**, which Google defines to include ovulation tracking/prediction and fertility awareness.
- Reproductive signs and test results remain in app-private local storage and are not transmitted.
- Medical device: **No**.
- Diagnosis or treatment: **No**.
- Research: **No**.
- Health Connect permissions: **None**.
- Store descriptions explicitly state that the app is not a medical device and cannot diagnose, treat, cure, or prevent a medical condition, and direct users to a healthcare professional.

## Store setup

- Category: **Health & Fitness**.
- Target audience: **18 and over**, as saved in Play Console and verified October 5, 2026.
- Privacy policy URL: `https://majkey25.github.io/SeliaCycles/play/`.
- Contact email: `majkeylab@gmail.com`.
- Contains ads: **No**.

Recheck these answers after every dependency or feature change.

## December 23 protected and automatic backups

Code 42 can encrypt a backup with a password on the device. Optional automatic backup writes encrypted copies to a folder that the user picks in the Android file picker, through a folder permission that the user can revoke. It is off by default. The password is never stored or sent. Neither feature adds an Android permission, network access, service or shared data, and the answers above stay the same. A folder synchronized by another app is a user-directed transfer to that provider.

## December 23 app lock and PDF report

Code 41 adds the `USE_BIOMETRIC` permission for an optional app lock. Android performs the check and returns only its result, so no biometric data is collected. The PDF report is written on the device to a destination the user selects. Neither feature adds a network permission, service or shared data, and the answers above stay the same.

## October 13 artifact check

The signed code 33 APK has no Internet, advertising-ID, or Health Connect permission. Appearance presets, separate light/dark colors and text size remain local. No billing, advertising, analytics or account service was added.

The manifest now explicitly selects full backup with `fullBackupOnly=true`. Existing transfer-only backup checks and cloud-exclusion rules are retained. Instrumentation checks the compiled flag and rules; an actual transfer between two phones was not performed. The calendar provider remains responsible for any account synchronization.

## October 4 calendar cleanup change

Code 31 adds a local preview for older calendar copies whose Android app identifiers are missing. The user chooses a calendar and checks individual copies before deletion. A title-only match cannot identify its original profile, so those copies are not deleted automatically. The preview cannot include cloud events that are absent from the device provider.

New mirrored event descriptions include a local profile identifier, event type, and date. They do not include the profile name. This reference preserves ownership if account synchronization drops Android-specific fields. There is no new network service or permission. The selected calendar provider still controls account synchronization. The privacy policy describes the reference and cleanup limits.

## September 6 verification

Play Console's saved form selects Period Tracking and no medical-device category. Data safety answers No to reportable collection or sharing; the privacy URL matches the app's link. No declaration required attention at the time of this check.

`aapt dump permissions` on the signed code 22 APK confirms no Internet, advertising-ID, or Health Connect permission. In addition to calendar and notification permissions, WorkManager contributes wake lock, boot-completed, and foreground-service permissions. AndroidX adds a signature-protected receiver permission.

The backup agent and both Android backup rule files permit device-to-device transfer and exclude ordinary cloud backup. Export uses Android's user-selected document provider. No billing, advertising, or analytics SDK is declared in the app dependencies. `THIRD_PARTY_NOTICES.md` records the direct component license families, and the AAB retains AndroidX license texts. This is a scoped source/artifact check, not a complete transitive-license audit or legal certification.

Sources: [Data safety definitions and user-directed transfer exception](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en), [Health Content and Services](https://support.google.com/googleplay/android-developer/answer/16679511?hl=en).
