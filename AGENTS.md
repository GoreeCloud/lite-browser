# Working on Lite Browser

- Safety decisions live in `core` with a unit test for the refusal as well as the success. `app` never re-decides them.
- `WebViewCompat.setProfile` stays the first call on a new WebView. Isolation fails closed.
- Never add an "ignore certificate errors" setting. Trust is one exact certificate, one app.
- No telemetry, trackers, ads, paywalls or network calls to anyone but the sites the user added.
- Consent never comes from a file, link or web page.
- A new Android permission needs a line in `tests/permissions.txt` and a reason in the manifest.
- GoreeCloud UI comes from its release. `gradle/verification-metadata.xml` pins its checksum, so a new version needs both files changed. Fix design system bugs upstream.
- Describe a feature as working only when a test drives it.
- `main` is protected. Every change needs a pull request with `build`, `device (35)` and `device (36)` passing.
- Update the affected files in `docs/` in the same pull request as the change: `CHANGELOGS`, `IMPLEMENTED FEATURES`, `PLANNED FEATURES`, `ROADMAP`, `COMPETITIVE-OBJECTIVES`, `INTEGRATIONS`.

Verify: `gradle :core:test :app:assembleDebug :app:lintDebug`, then `docs/TESTING.md`.

| Document control | Value |
| --- | --- |
| Internal document revision | rev.3 |
| Last edited | 2026-12-24T18:49:00-06:00 |
