# Integrations

Lite Browser is complete on its own. Only GoreeCloud UI is connected today.

| System | Use here | State |
| --- | --- | --- |
| [GoreeCloud UI](https://github.com/GoreeCloud/gc-ui) | Theme, navigation, buttons, switches, search, screenshot setting | In use, version 1.3.0 from its release, pinned by checksum |
| GoreeShield | Shared filter lists and privacy rules | Planned for 0.6. Its principles shape the defaults; there is no technical link |
| Wardveil | Warnings about known-bad sites, checked on the phone | Planned for 0.6. No technical link |
| GoreeCloud Identity | Sign-in for sync only. The app needs no account | Planned for 0.6 |
| Open Sync | Encrypted library sync | Planned for 0.6 |
| GoreeCloud Mesh | A read-only list of my services for one-tap setup | Planned for 0.6 |
| Notify | Push server for web push | Planned for 0.3 |
| GoreeCloud Launcher | Icons on the home screen | Needs work in Launcher: it doesn't accept icons from other apps yet (checked at `745751f`) |
| Dispatch | Sends links to the right lite app | Planned |
| Spaces | A copy inside a work profile | To try in 0.2 |
| GoreeCloud AI | Optional helpers | Planned for 0.6 |

## Third party

Android System WebView shows the pages, and the phone updates it. AndroidX, Jetpack Compose and Kotlin libraries are listed in [NOTICE.md](../NOTICE.md).

## Data boundaries

Lite Browser contacts only the sites a person adds. A future connection sends data only after it is turned on, and never page content, sign-ins or history.

There is no server, so there is no network API. A launch intent and an `adb` command line are planned for 0.4. An MCP server would show private browsing to an agent, so I leave it out until there is a clear need.

| Document control | Value |
| --- | --- |
| Status | Living record |
| Internal document revision | rev.3 |
| External document version | 1.0.0 |
| Last edited | 2026-12-25T06:10:00-06:00 |
