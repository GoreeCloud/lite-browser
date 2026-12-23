# Working on Lite Browser

- Safety decisions live in `core` with a unit test for the refusal as well as the success. `app` never re-decides them.
- `WebViewCompat.setProfile` stays the first call on a new WebView. Isolation fails closed.
- Never add an "ignore certificate errors" setting. Trust is one exact certificate, one app.
- No telemetry, trackers, ads, paywalls or network calls to anyone but the sites the user added.
- Consent never comes from a file, link or web page.
- A new Android permission needs a line in `tests/permissions.txt` and a reason in the manifest.
- `third_party/gc-ui` is pinned and read-only here. Fix design system bugs upstream.
- Describe a feature as working only when a test drives it.

Verify: `gradle :core:test :app:assembleDebug :app:lintDebug`, then `docs/TESTING.md`.

| Document control | Value |
| --- | --- |
| Internal document revision | rev.1 |
| Last edited | 2026-12-22T21:20:00-06:00 |
