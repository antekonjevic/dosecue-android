# 13. Derive the version code from the version name

- **Status:** Accepted
- **Date:** 2026-12-02

## Context

Android apps carry two versions: `versionName` for people (`1.2.3`) and `versionCode`, an
integer that must increase with every upload to Google Play. Maintaining both by hand invites
mistakes: the two disagree, or the code is forgotten and Play rejects the upload. The release
tag and the changelog are two more places that have to match.

## Decision

- **The version is written once**, as `appVersion = "MAJOR.MINOR.PATCH"` in
  [app/build.gradle.kts](../../app/build.gradle.kts). `versionCode` is computed from it:
  `major × 10000 + minor × 100 + patch`, so `1.2.3` becomes `10203`.
- **Versions follow [Semantic Versioning](https://semver.org/)**, and
  [CHANGELOG.md](../../CHANGELOG.md) follows [Keep a Changelog](https://keepachangelog.com/).
- **A release is a `vX.Y.Z` tag.** The [release workflow](../../.github/workflows/release.yml):
  1. refuses a tag that doesn't match `appVersion`;
  2. runs `verify`;
  3. builds a signed App Bundle and APK;
  4. drafts a GitHub release with that version's changelog section and the R8 mapping file.

  Publishing to Google Play stays a manual step.
- **Signing secrets never enter the repository.** Locally they come from a git-ignored
  `keystore.properties`; in CI, from repository secrets passed as environment variables.

## Consequences

- The version code always increases with the version, and a release takes one edit plus a tag.
- Minor and patch numbers are limited to 0–99.
- Re-uploading a fixed build always means a new patch version. That's intended.
