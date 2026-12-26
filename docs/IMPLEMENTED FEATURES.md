# Implemented features

**Evidence:** commit `7d1e89e`, [run 51265263972](https://github.com/GoreeCloud/lite-browser/actions/runs/51265263972): build, lint, 24 unit tests, and 19 device tests on both Android 15 and Android 16. `main` holds exactly those files since `834bdf3`.

- **Driven:** a test used the real app on Android 15 and 16.
- **Built:** the code exists, but no device test has used it.
- **On the phone:** checked on a OnePlus Nord N200 with Android 17 on December 23, 2026, with version 0.1.0-dev.4.

| Capability | State |
| --- | --- |
| Setup guide: skipped, finished with a real app, and continued after a forced stop | Driven |
| Three tips at the real buttons, ended and shown again | Driven |
| Widgets "Your apps" and "Shield" | Driven on an emulator's home screen, where that home screen takes widgets from an app. Their wording and sizes are unit tested |
| Add a site: name, colour and icon read from its manifest or page | Driven; also used on my phone |
| SVG logos, drawn without running their scripts or links | Driven |
| Get an app's icon again | On the phone |
| Own, space and burner sessions | Driven |
| Shared session | Built |
| Isolation proof for cookies, storage, databases and erasure | Driven; also passed on my phone |
| Refuses to open an app when sessions can't be kept separate | Built; needs an old WebView to try |
| Self-signed certificate: fingerprint, trust for one app, stop on change | Driven |
| Tracker blocking with a count | Driven |
| Tracking parameters removed from links | Driven, confirmed by the server's log |
| `intent:` links and public `http` refused | Driven |
| Home network guard | Built; its rules are unit tested |
| Sign-in kept after a forced stop | Driven; also on the phone |
| Links to other sites go to the browser, sign-in redirects stay | Built; its rules are unit tested |
| One window per app with the site's name | Driven |
| Per-app settings | The screen opens in a test; each switch is not tried |
| Says why when the home screen app can't take icons | On the phone |
| Color behind the icon in the recent apps screen | Driven |
| Home screen icon, screen lock | Built |
| Camera, microphone, upload, download with the sign-in, full screen | On the phone |
| Location | On the phone, with approximate location. Needs version 0.1.0-dev.6 for the first request |
| Screenshot choice for all apps, for one app, for a locked app and for sign-in windows | Driven, with real captures. Recording, sharing and the Recents picture are not tested |
| HTTP sign-in | The window opens in a test; signing in is not tried |
| Find | Built |
| Save a backup | On the phone. The file holds settings only, no sign-ins |
| Restore a backup | Built; its rules are unit tested, the file picker is not tried |
| Update over an older version | On the phone, from dev.2 to dev.4 with the library kept |
| Light, dark, searchable settings, help and issue links, version and revision | Driven or checked in screenshots |

**Platforms:** Android 9 and newer. Tested on Android 15 and 16 emulators and on one Android 17 phone.

**Limits:** see the known issues in the [changelog](CHANGELOGS.md) and what isn't covered in [testing](TESTING.md). There is no release yet.

| Document control | Value |
| --- | --- |
| Status | Living record |
| Internal document revision | rev.5 |
| External document version | 1.0.0 |
| Last edited | 2026-12-26T05:59:08-06:00 |
