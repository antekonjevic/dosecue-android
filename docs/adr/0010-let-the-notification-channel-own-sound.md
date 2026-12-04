# 10. Let the notification channel own sound and vibration

- **Status:** Accepted
- **Date:** 2026-12-02

## Context

The settings screen had a sound switch, a vibration switch and a tone picker. Since Android 8
(API 26), a notification's sound and vibration belong to its *notification channel*, and once
the channel exists, the user controls it, not the app. Two of the three settings did nothing on
almost every device the app supports, and the chosen tone was never used.

## Decision

- The three preferences are removed from the data model.
- Settings has a single *Sound & vibration* row that opens the system settings for the reminder
  channel (`Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS`).
- Reminders are posted on a high-importance channel with high priority and the reminder
  category. The "dose missed" notice is low priority and silent.

## Consequences

- What the user sets is what happens. The system screen is familiar and also covers options the
  app never had, such as overriding Do Not Disturb or the lock-screen display.
- Changing the sound means leaving the app.
- Per-medication sounds would need a channel per medication. That isn't supported, and adding
  it would be a new decision.
- On Android 7.x (API 24–25), which has no channels, reminders use the default sound and
  vibration.
