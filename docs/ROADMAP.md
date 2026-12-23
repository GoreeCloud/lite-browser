# Roadmap

Milestones ship when their proof exists, not on a date. "Built" means a test drives it.

## 0.1 Foundation (in development)

Sessions, isolation proof, home server trust, link rules, tracker blocking, backup, settings and support.

**Done when:** the device tests pass on Android 15 and 16, the app runs on my own phone, I approve the icon, and a signed build installs and updates without losing data.

## 0.2 Daily driver

- Save files that pages create, and download from servers with a trusted certificate
- Passkeys, new-window sign-ins, clipboard, file sharing into a lite app, print
- Real filter lists: subscribe, update, allow one site, see what was blocked and why
- User scripts and styles per app
- Folders and manual order, icon and colour editing, tablets and foldables
- Text in resource files, right-to-left layouts, TalkBack and large text checks

**Done when:** I can replace Hermit for a week on my phone with no missing daily task.

## 0.3 Alerts

- `Engine` contract, then the GeckoView add-on, chosen per lite app
- Web push through UnifiedPush, so my own Notify server can deliver it
- Page watch: check part of a page on a schedule and say what changed, in any session type
- Background media with lock screen controls

**Done when:** a push from a self-hosted service arrives while the app is closed, with no Google service involved.

## 0.4 Home server mode and automation

- **Service recipes:** recognize common self-hosted services and suggest sensible settings
- **Home and away:** one app, two addresses. The home address is used only when the server proves its identity with its trusted certificate, so a stranger's network can't impersonate it
- **Server health:** is it up, how fast is it, when does its certificate expire
- **Rules:** on a schedule, on a network, on charge: open, refresh, erase or lock. A plain list you can read, and every run is logged
- Scoped launch intent, share recipes as files, a small command line over `adb`

**Done when:** each of my own services opens correctly at home and away with one tap.

## 0.5 Sealed apps

- Turn a lite app into a separately installed app, built and signed on the phone, with its own Linux user
- Key backup that is tested before the first app is made
- Proxy or VPN rules per app

**Main risk:** Android's developer verification. Installing apps from unregistered developers now takes a one-time process with a 24-hour wait in some countries, with a wider rollout due in 2027. Installing over `adb` is exempt. If it blocks normal use, this milestone becomes an advanced option.

## 0.6 GoreeCloud connections

All optional. Lite Browser must stay complete with none of them.

| System | Purpose | Waiting on |
| --- | --- | --- |
| Open Sync | Sync the library, end-to-end encrypted | Its remote transport and encryption |
| Identity | Sign in for sync only | Its first production release |
| GoreeShield | Shared filter lists and privacy rules | A published client contract |
| Wardveil | Warn about known-bad sites, checked on the phone | A published data format |
| Mesh | List my services for one-tap setup | A read-only service list |
| Launcher, Dispatch, Spaces | Better icons, link routing, work profile copies | Contracts with each app |
| GoreeCloud AI | Optional: summarize a page, draft a style or rule for review | Consent design; nothing is sent without asking |

## 1.0

Tests on real phones, an independent look at the threat model, reproducible builds, and three months of my own daily use without data loss.

## Platforms

Android phones first, then tablets and foldables, then Android TV. A web version or a watch app makes no sense for this product: its value is Android's windows, icons and sandbox. Linux would be a separate product on a different engine, so it isn't promised here.

| Document control | Value |
| --- | --- |
| Status | Active plan |
| Internal document revision | rev.1 |
| External document version | 1.0.0 |
| Last edited | 2026-12-22T21:30:00-06:00 |
