# Implemented features

**Evidence:** commit `7d1e89e`, [run 51265263972](https://github.com/GoreeCloud/lite-browser/actions/runs/51265263972): build, lint, 24 unit tests, and 19 device tests on both Android 15 and Android 16. `main` holds exactly those files since `834bdf3`.

- **Driven:** a test used the real app on Android 15 and 16.
- **Built:** the code exists, but no device test has used it.

| Capability | State |
| --- | --- |
| Add a site: name, colour and icon read from its manifest or page | Driven; also used on my phone |
| SVG logos, drawn without running their scripts or links | Driven |
| Get an app's icon again | Built |
| Own, space and burner sessions | Driven |
| Shared session | Built |
| Isolation proof for cookies, storage, databases and erasure | Driven; also passed on my phone |
| Refuses to open an app when sessions can't be kept separate | Built; needs an old WebView to try |
| Self-signed certificate: fingerprint, trust for one app, stop on change | Driven |
| Tracker blocking with a count | Driven |
| Tracking parameters removed from links | Driven, confirmed by the server's log |
| `intent:` links and public `http` refused | Driven |
| Home network guard | Built; its rules are unit tested |
| Sign-in kept after a forced stop | Driven |
| Links to other sites go to the browser, sign-in redirects stay | Built; its rules are unit tested |
| One window per app with the site's name | Driven |
| Per-app settings | The screen opens in a test; each switch is not tried |
| Says why when the home screen app can't take icons | Built |
| Home screen icon, Recents icon, screen lock | Built |
| Camera, microphone, location, upload, download, find, full screen video, HTTP sign-in | Built |
| Backup and restore | Built; its rules are unit tested, the file picker is not tried |
| Light, dark, searchable settings, help and issue links, version and revision | Driven or checked in screenshots |

**Platforms:** Android 9 and newer. Tested on Android 15 and 16 emulators, with a first look on one phone.

**Limits:** see the known issues in the [changelog](CHANGELOGS.md) and what isn't covered in [testing](TESTING.md). There is no release yet.

| Document control | Value |
| --- | --- |
| Status | Living record |
| Internal document revision | rev.1 |
| External document version | 1.0.0 |
| Last edited | 2026-12-23T01:00:00-06:00 |
