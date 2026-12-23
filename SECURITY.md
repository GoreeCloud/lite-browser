# Security and privacy

Please report a vulnerability through [GitHub's private reporting](https://github.com/GoreeCloud/lite-browser/security/advisories/new), not a public issue.

## What Lite Browser promises

1. **It talks only to the sites you add.** No telemetry, no update check, no account. WebView's own usage metrics are switched off in the manifest.
2. **Sessions are kept apart by the engine,** using WebView profiles. Each has separate cookies, storage, databases and service workers. If profiles aren't available, private apps don't open.
3. **A site gets nothing silently.** Camera, microphone and location need your answer for that app, then Android's.
4. **Consent never travels in a file.** Restoring a backup resets permissions to Ask and drops trusted certificates.

## Threats and what stops them

| Threat | Control |
| --- | --- |
| One site reading another's session | WebView profile per app or space; the isolation proof checks it on the device |
| A crash leaving burner data behind | Every launch uses a new profile; leftovers are deleted at the next start |
| Interception of a self-signed server | Exact SHA-256 certificate match per app and host. A changed certificate stops the page |
| Interception on public networks | `http` is refused for every public host; mixed content is never loaded |
| A public page probing the home network | Private addresses are refused for apps whose own address is public |
| A page launching other apps | `intent:`, `market:`, `file:`, `content:`, `data:` and `javascript:` navigations are refused |
| A hostile manifest moving the app | `start_url` must share the page's origin |
| A hostile backup | Size, count, address, identifier and header checks before anything is saved |

## What it does not promise

- **All lite apps share one Android app.** They have separate sessions, not separate Linux users. A flaw in the engine that escaped its sandbox could cross sessions. Separately installed apps, planned for 0.5, close that gap.
- **It doesn't hide you from sites.** Two accounts in two sessions still share your IP address and device traits.
- **The home network guard works on addresses, not DNS answers.** A public name that resolves to a private address isn't caught yet.
- **It trusts certificate authorities you installed on your phone.** That's how many home servers work. It also means an authority installed by an employer or anyone else can read traffic.
- **Engine updates come from your phone.** An outdated Android System WebView is an outdated browser. The Shield screen shows the version.
- **WebView's Safe Browsing stays at the phone's default.** On phones with Google services it can check addresses with Google.

| Document control | Value |
| --- | --- |
| Status | Active |
| Internal document revision | rev.1 |
| External document version | 1.0.0 |
| Last edited | 2026-12-22T21:20:00-06:00 |
