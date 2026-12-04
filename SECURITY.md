# Security policy

DoseCue stores medication data, which is health data, only on the user's device. A security
problem is anything that lets that data leave the device, or lets someone other than the user
read or change it. For example:

- another app on the device reading or changing DoseCue's data, opening its screens, or
  triggering or cancelling its reminders;
- data ending up somewhere it shouldn't, such as an unencrypted backup, the system log, or an
  export file that contains more than the user chose to share;
- a dependency with a known vulnerability that affects the app.

## Reporting a vulnerability

Please don't open a public issue. Instead, open the repository's **Security** tab and choose
**Report a vulnerability**. Only the maintainers can see the report.

Include the app version (shown under Settings → Version), the Android version, the device, and
the steps to reproduce.

DoseCue is maintained in spare time, so there is no guaranteed response time. You'll get a reply
once a maintainer has looked at the report. When the problem is fixed, you'll be credited in the
[changelog](CHANGELOG.md), unless you'd rather not be named.

## Supported versions

Only the latest release receives security fixes.
