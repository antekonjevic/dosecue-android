# 9. Keep all data on the device

- **Status:** Accepted
- **Date:** 2026-12-02

## Context

Medications and dose history are health data. Sending any of it off the device brings privacy
obligations, consent questions, security work, and Google Play data-safety declarations. None
of DoseCue's features need a server.

Backup is a separate question. Losing a medication schedule when switching phones is a real
harm, but the template backup rules the project started with sent everything to the cloud by
default, unencrypted. Nobody had chosen that.

## Decision

- **The app has no `INTERNET` permission.** It has no analytics, crash-reporting SDK, ads or
  accounts. This was checked against the merged release manifest, which includes every
  dependency's permissions.
- **Backup is explicit.** The Room database and DataStore preferences are backed up
  ([data_extraction_rules.xml](../../app/src/main/res/xml/data_extraction_rules.xml),
  [backup_rules.xml](../../app/src/main/res/xml/backup_rules.xml)):
  - cloud backup only when it's end-to-end encrypted with the user's lock-screen credential;
  - device-to-device transfer always, since it's local and encrypted in transit.
- **Export is user-initiated:** a JSON file shared through the system share sheet, via a
  `FileProvider` that only grants access to the app the user picks.
- **A dependency that adds `INTERNET` to the release manifest needs a new ADR superseding this
  one.** Re-check the merged manifest when adding a library.

## Consequences

- Android itself guarantees that nothing is sent. The Play data-safety answer is "no data
  collected" ([play-data-safety.md](../release/play-data-safety.md)), and the
  [privacy policy](../privacy-policy.md) is one page.
- There are no crash reports from the field. Bugs are found by tests and by users reporting
  them.
- There's no sync between devices.
