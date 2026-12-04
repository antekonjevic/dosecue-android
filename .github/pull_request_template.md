## What and why

<!-- What does this change, and why? Link the issue if there is one. -->

## How it was tested

<!-- e.g. new unit tests, screenshot tests updated, tried on a device (which API level?) -->

## Checklist

- [ ] `./gradlew verify` passes locally (CI runs the same command)
- [ ] UI changes: screenshots re-recorded with `./gradlew recordRoborazziDebug` and the diffs reviewed
- [ ] Database schema changes: version bumped, migration added, `MigrationTest` extended
- [ ] User-facing text is in string resources (plurals where a number is involved)
- [ ] New behaviour is covered by a test that fails without the change
- [ ] A significant design decision has a record in `docs/adr/`
