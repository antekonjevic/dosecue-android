# Google Play "Data safety" answers

How to fill in the Data safety form in Play Console for DoseCue, with the reason for each answer.
Re-check this whenever a dependency or permission changes: the merged release manifest is the
source of truth (`app/build/intermediates/merged_manifest/release/.../AndroidManifest.xml`).

| Question | Answer | Why |
|---|---|---|
| Does your app collect or share any of the required user data types? | **No** | Data never leaves the device. The app has no `INTERNET` permission, so it *cannot* transmit anything. |
| Is all of the user data collected by your app encrypted in transit? | Not applicable | Nothing is transmitted. |
| Do you provide a way for users to request that their data is deleted? | Not applicable (no collection) | In-app deletion exists anyway: Clear history, delete medication, uninstall. |

Notes for reviewers:

- **Android Auto Backup** is enabled, restricted to end-to-end-encrypted backups
  (`app/src/main/res/xml/data_extraction_rules.xml`). Google Play's guidance treats data handled by
  Android's own backup service, not by the developer, as not "collected".
- **Data export** is user-initiated through the system share sheet; the user chooses the destination.
  That is not "sharing" in the Data safety sense.
- **Health data:** medication data is sensitive. If the app ever adds syncing or analytics, it will
  collect health data, and both this form and the privacy policy must change *before* release.

## Other Play Console declarations

| Declaration | Answer |
|---|---|
| Target audience | Adults (18+) |
| Ads | No ads |
| Exact alarm permission (`SCHEDULE_EXACT_ALARM`) | Core functionality: medication reminders must arrive at the time the user set. The app requests the permission from the user and still works, less precisely, without it. |
| Health apps declaration | Medication reminder / tracker, no medical advice or diagnosis. |
| Privacy policy URL | Host `docs/privacy-policy.md` (e.g. GitHub Pages) and link it. |
