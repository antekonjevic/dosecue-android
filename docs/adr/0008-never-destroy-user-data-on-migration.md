# 8. Never destroy user data on a schema change

- **Status:** Accepted
- **Date:** 2026-12-02

## Context

Dose history is the user's record of their medication. Two common Room shortcuts can silently
delete it:

- **`fallbackToDestructiveMigration()`** wipes and recreates the database whenever a migration
  is missing. The original design used it.
- **`OnConflictStrategy.REPLACE`** in SQLite deletes the existing row and inserts a new one. For
  a medication, the delete cascades to all of its dose history. The original medication insert
  used it.

## Decision

- **No destructive fallback.**
  [`DatabaseModule`](../../core/database/src/main/kotlin/com/ip/dosecue/core/database/di/DatabaseModule.kt)
  registers migrations only. A missing migration crashes during development instead of wiping
  data in production.
- **Schemas are exported and committed** to
  [`core/database/schemas/`](../../core/database/schemas). Every version bump comes with a
  migration and a `MigrationTest` case that runs on real SQLite against the exported schemas.
- **Inserts never replace existing rows.** Medications are inserted with `ABORT`. Dose logs have
  a unique index on (medication, date, time) and are inserted with `IGNORE`, so a reminder can
  never overwrite a dose that was already marked as taken.
- [Migration 1→2](../../core/database/src/main/kotlin/com/ip/dosecue/core/database/Migrations.kt)
  shows the pattern for adding a constraint to existing data. It removes duplicates first, then
  adds the unique index. An auto-migration can't do this, because creating the index would fail
  on the duplicates.

## Consequences

- Upgrades keep the user's history, and every migration is tested against the schemas it
  migrates between.
- Every schema change costs a migration and a test, even early in development when wiping the
  database would be easier.
