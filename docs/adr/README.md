# Architecture decision records

An architecture decision record (ADR) is a short note about one significant decision: what we
chose, why, and what it costs. The code shows *what* the project does; ADRs explain *why* it
does it that way instead of the obvious alternative.

These records were written in December 2026, at the end of the cleanup that produced
version 1.0.0. They document decisions made during that cleanup, each one checked against the
code as it is now.

| # | Decision | Area |
|---|---|---|
| [0001](0001-modularize-by-layer-and-feature.md) | Split the app into layer and feature modules | Architecture |
| [0002](0002-share-build-logic-with-convention-plugins.md) | Share build configuration through convention plugins | Build |
| [0003](0003-schedule-reminders-with-exact-alarms.md) | Schedule reminders with exact alarms the user can grant | Reminders |
| [0004](0004-keep-reminder-logic-in-plain-kotlin.md) | Keep the reminder logic in plain Kotlin | Reminders |
| [0005](0005-inject-the-clock-and-coroutine-scopes.md) | Inject the clock and coroutine scopes | Architecture |
| [0006](0006-repository-interfaces-and-fakes-over-mocks.md) | Repository interfaces, tested with fakes rather than mocks | Testing |
| [0007](0007-run-most-tests-on-the-jvm.md) | Run most tests on the JVM | Testing |
| [0008](0008-never-destroy-user-data-on-migration.md) | Never destroy user data on a schema change | Data |
| [0009](0009-keep-all-data-on-the-device.md) | Keep all data on the device | Privacy |
| [0010](0010-let-the-notification-channel-own-sound.md) | Let the notification channel own sound and vibration | Reminders |
| [0011](0011-type-safe-navigation-and-private-deep-links.md) | Type-safe navigation with private deep links | UI |
| [0012](0012-one-verify-gate-and-no-baselines.md) | One `verify` gate, no baselines | Tooling |
| [0013](0013-derive-version-code-from-version-name.md) | Derive the version code from the version name | Release |
| [0014](0014-ship-a-baseline-profile-before-measuring-it.md) | Ship a baseline profile before measuring its effect | Performance |

## Writing a new one

Write an ADR when a change would make a future reader ask "why didn't they just...?". Examples:
adding a module or a significant library, changing how data is stored or synced, adding a
permission, or loosening a quality gate.

1. Copy [template.md](template.md) to `NNNN-short-title-in-kebab-case.md` with the next number.
2. Keep it to about one screen. Link to code instead of repeating it.
3. Add it to the table above in the same pull request as the change it describes.

Records are not edited after they're accepted, except to fix mistakes or update links. To
change a decision, write a new ADR and set the old one's status to
`Superseded by [NNNN](NNNN-....md)`. The history of *why* is the point.

The format follows Michael Nygard's
[Documenting Architecture Decisions](https://cognitect.com/blog/2011/11/15/documenting-architecture-decisions).
