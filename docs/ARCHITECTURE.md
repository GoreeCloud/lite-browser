# Architecture

## Modules

| Module | Holds | Rule |
| --- | --- | --- |
| `core` | Addresses, link routing, sessions, certificate pins, blocklists, site reading, backup format | Plain Kotlin. No Android imports, so every safety rule is unit tested in milliseconds |
| `app` | Compose screens, storage, WebView runtime | Asks `core` for each decision |

The theme and controls come from the released GoreeCloud UI library. The build refuses it if its checksum is wrong.

```text
Library ──tap──▶ RuntimeActivity (one Android task per lite app)
                     │ ProfileNames.forApp  → which session
                     │ Scope.route          → here, browser, or refuse
                     │ Pins.check           → trust, ask, or stop
                     ▼
              WebView bound to one profile
```

## Sessions

| Choice | WebView profile | Erased |
| --- | --- | --- |
| On its own (default) | `app-<id>` | When you erase or remove it |
| In a space | `space-<hex of the name>` | When you erase the space |
| Shared | The engine's default | When you erase it |
| Burner | `burner-<random>`, new every launch | When it closes, and again at the next start |

A profile is chosen before anything else touches the view. If the engine can't do profiles, the page is not loaded.

## Decision: two engines, WebView first

| | Android System WebView | GeckoView |
| --- | --- | --- |
| Adds to the app | Almost nothing | Tens of megabytes per processor type |
| Isolation | Profiles | Session contexts |
| Web push | No | Yes, through `WebPushController` |
| Extensions | No | Yes |
| Updated by | The phone | This app, so a release every few weeks is mandatory |

WebView keeps Lite Browser light, which is the point of the app. GeckoView is the only honest route to web push and full extensions. So the plan is a small `Engine` contract, WebView in the main app, and GeckoView as an optional add-on that you pick per lite app. The contract gets extracted when the second engine arrives, not before.

## Decision: shortcuts now, installed apps later

A pinned icon plus its own task already feels like an app. A separately installed APK adds a real entry in the app drawer, a separate Linux user, and per-app VPN rules. It also brings a signing key that must never be lost, and Android's developer verification, which adds friction to installing apps from unregistered developers. It is planned as an extra level of isolation, not the default.

## Data

`library.json` holds every lite app and is written atomically. If it can't be read, it is moved aside, never overwritten. Icons are decoded with a size cap and saved again as PNG, so a site's original bytes aren't kept. Nothing is included in Android's cloud backup.

| Document control | Value |
| --- | --- |
| Status | Active |
| Internal document revision | rev.2 |
| External document version | 1.0.0 |
| Last edited | 2026-12-24T18:49:00-06:00 |
