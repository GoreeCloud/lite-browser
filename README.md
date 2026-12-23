# Lite Browser

**Every site, its own app.**

Lite Browser is my native Android web app manager, runtime and launcher. I give it a website or one of my own servers. It gives me a separate app: its own icon, its own window in Recents, its own settings and its own sign-in.

It is free and open source. There are no ads, no accounts, no analytics, no subscriptions and nothing to unlock.

> **Development preview, 0.1.0-dev.5.** It builds and runs, and its tests drive the real app on Android 15 and 16 emulators. The shrunk build is 3.1 MB. It has not been released.

## What works today

| | |
| --- | --- |
| **Four kinds of session** | On its own, shared with a named space, shared with everything, or a burner that is erased when it closes. All four are free and there is no limit on how many. |
| **Isolation proof** | One tap plants a secret in one session and tries to find it from others, on your phone's real engine. You see each result. |
| **Fails closed** | If the phone's WebView can't keep sessions apart, a private app refuses to open instead of quietly sharing. |
| **Built for home servers** | Plain `http` works for private addresses only. A self-signed certificate shows its fingerprint and is trusted for that one app. If it changes, the app stops and says so. |
| **Home network guard** | A public website can't load or open addresses on your home network. |
| **Links that behave** | Tapped links to other sites go to your browser. Sign-in redirects stay, so "Sign in with…" works. Tracking parameters are removed. |
| **Tracker blocking** | A small built-in list, applied to pages and service workers, with a count. |
| **Per-app control** | Scripts, cookies, desktop site, dark pages, text size, camera, microphone, location, screen lock, screenshots, window style. |
| **Portable** | One readable JSON backup. Permissions and trusted certificates never travel in it. |

Not here yet: push notifications, extensions, user scripts, custom filter lists, automation, separately installed apps. They are in the [roadmap](docs/ROADMAP.md).

## Build it

You need JDK 21, Gradle 9.4.1, Android SDK platform 37.1 and build tools 36.0.0.

```sh
git clone --recurse-submodules https://github.com/GoreeCloud/lite-browser
cd lite-browser
gradle :core:test :app:assembleDebug
```

To drive the app on a disposable emulator, see [docs/TESTING.md](docs/TESTING.md). It runs on Android 9 and newer.

## Find your way around

- [Architecture](docs/ARCHITECTURE.md): modules, sessions, and why there will be two engines
- [Implemented features](docs/IMPLEMENTED%20FEATURES.md): what works, and how each part was tested
- [Planned features](docs/PLANNED%20FEATURES.md) and the [roadmap](docs/ROADMAP.md): what comes next and what it has to prove
- [Integrations](docs/INTEGRATIONS.md): what connects to GoreeCloud, and what doesn't yet
- [Competitive objectives](docs/COMPETITIVE-OBJECTIVES.md): what Hermit, Peel, Wrappli and Native Alpha do, and what their users complain about
- [Security and privacy](SECURITY.md)
- [Help](docs/HELP.md)
- [Changelog and known issues](docs/CHANGELOGS.md)

## License

[GPL-3.0-or-later](LICENSE). Third-party components are listed in [NOTICE.md](NOTICE.md).

| Document control | Value |
| --- | --- |
| Status | Development preview |
| Internal document revision | rev.4 |
| External document version | 1.0.0 |
| Last edited | 2026-12-23T07:45:00-06:00 |
