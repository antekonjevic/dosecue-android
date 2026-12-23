# Changelog

All notable changes to DoseCue are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versions follow
[Semantic Versioning](https://semver.org/) (see `app/build.gradle.kts` for how the Android
`versionCode` is derived from it).

## [Unreleased]

## [1.0.1] - 2026-12-23

Maintenance release: updated libraries, no new features. Still supports Android 7.0 and later.

### Changed
- Updated the libraries the app is built with: Compose BOM 2026.12.00, Hilt 2.61, AndroidX Core
  1.20.0 and Activity 1.13.1.
- Updated the build and test tooling: Gradle 9.9.4, KSP 2.3.16, Roborazzi 1.82.0 and the CI actions.

## [1.0.0] - 2026-12-03

First production-ready release.

### Added
- Medication reminders with follow-ups: a reminder at each dose time, a second one 10 minutes
  later, and the dose is recorded as missed after 35 minutes without a response.
- Taken / Skip / Snooze directly from the notification; tapping it opens the dose screen.
- Quiet hours: reminders that fall inside them are delivered when they end.
- Dashboard of today's doses, adherence history with weekly and monthly rates, and corrections.
- Export of medications and dose history as JSON.
- A banner explaining reduced reminder precision when "Alarms & reminders" access is off.
- Themed (monochrome) app icon on Android 13+.

### Fixed
- Reminders stopped after the first day.
- Follow-up and snooze alarms for one dose could overwrite another dose's reminder.
- Doses inside quiet hours were silently dropped.
- Tapping a reminder notification did nothing.
- Editing a medication reset its start date and active state, and kept removed times ringing.
- Snoozing did not stop the follow-up reminder.
- Choosing an end date could save the previous day in time zones behind UTC.
- Several screens failed WCAG AA contrast, notably white text on teal and "Taken" in dark mode.

### Changed
- The first reminder comes at the dose time instead of 5 minutes before it, so "Time to take
  your medication" arrives when it's true.
- Sound, vibration and tone are set in Android's notification settings for DoseCue (the in-app
  switches had no effect on Android 8 and later).

### Security & privacy
- No internet permission; all data stays on the device.
- Cloud backup only when end-to-end encrypted.
