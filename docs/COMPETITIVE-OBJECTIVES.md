# Competitive objectives

Checked on 2026-12-22 from each project's own site, README and issue tracker. "Not stated" means I found no claim either way, not that the feature is missing.

## The bar is higher than Hermit

I set out to beat Hermit. The stronger rivals are open source: **Peel** and **Wrappli** already do much of what Hermit charges for, and some things it can't do.

| | Hermit | Native Alpha | Peel | Wrappli | Lite Browser 0.1 |
| --- | --- | --- | --- | --- | --- |
| Source | Closed | Open, GPL-3.0 | Open, GPL-3.0 | Open, GPL-3.0 | Open, GPL-3.0-or-later |
| Engine | WebView | WebView | GeckoView | WebView | WebView |
| Separate sessions | Five plus default and incognito; paid | Yes | Per app or group | One installed app each | Per app, space, shared or burner; no limit |
| Shows proof of isolation | Not stated | Not stated | Not stated | Not stated | **Yes** |
| Web push | No, feeds and page monitors instead | No | UnifiedPush | Mozilla's push server | Planned |
| Extensions | No, user scripts (paid) | No | Firefox | Experimental | Planned |
| Self-signed servers | Not stated | Users asked to skip the warning | Import a certificate authority | Exceptions for home devices | **One exact certificate, one app** |
| Proxy per session | Not stated | Not stated | Yes | Through per-app VPN rules | Planned |
| Separately installed apps | No | No | Requested | **Yes** | Planned |

**Where rivals are ahead today:** push, extensions, proxies, background media, translation, user scripts and filter lists. I treat that as the work list, not a footnote.

## Complaints turned into requirements

| What users reported | Requirement here | Status |
| --- | --- | --- |
| Assigning a Hermit sandbox needs a restart and clearing Recents, or the app can open in the wrong one ([Hermit](https://hermit.chimbori.com/features/sandbox)) | The session is fixed before the page loads; changing it restarts only that app | Built |
| Hermit's feeds and monitors work only in the default sandbox ([Hermit](https://hermit.chimbori.com/features/sandbox)) | Alerts work in every session type | 0.3 |
| Recents shows Native Alpha's icon, not the site's ([#152](https://github.com/cylonid/NativeAlphaForAndroid/issues/152)) | Name and icon set per task | Built |
| Requests to switch off certificate warnings ([#16](https://github.com/cylonid/NativeAlphaForAndroid/issues/16), [#192](https://github.com/cylonid/NativeAlphaForAndroid/issues/192)); bad certificate errors ([Peel #23](https://github.com/mazzz1y/peel/issues/23), [#41](https://github.com/mazzz1y/peel/issues/41)) | Home servers work without ever disabling checks | Built |
| Site icon not found ([#2](https://github.com/cylonid/NativeAlphaForAndroid/issues/2)) | Try manifest, page icons, then favicon; fall back to a drawn letter | Built |
| White frame around home screen icons ([Peel #8](https://github.com/mazzz1y/peel/issues/8)) | Extend the icon's own edge colour | Built |
| An update lost every site ([Peel #6](https://github.com/mazzz1y/peel/issues/6)) | Atomic saves; an unreadable library is kept, never overwritten | Built |
| The prompt for links to other sites didn’t work ([Peel #16](https://github.com/mazzz1y/peel/issues/16)) | Taps leave, sign-in redirects stay | Built |
| Sites drawn under the system bars ([#84](https://github.com/cylonid/NativeAlphaForAndroid/issues/84), [#171](https://github.com/cylonid/NativeAlphaForAndroid/issues/171)); keyboard covers fields ([#194](https://github.com/cylonid/NativeAlphaForAndroid/issues/194)) | Edge-to-edge and keyboard insets handled by the shell | Built, needs phone testing |
| Page-made downloads ignored ([#74](https://github.com/cylonid/NativeAlphaForAndroid/issues/74)) | Save `blob:` files | 0.2 |
| Open an app from automation tools ([#206](https://github.com/cylonid/NativeAlphaForAndroid/issues/206)) | A scoped launch intent | 0.4 |
| Passkeys fail ([Peel #27](https://github.com/mazzz1y/peel/issues/27), [#77](https://github.com/mazzz1y/peel/issues/77)) | Test and support passkeys | 0.2 |
| Backups fail ([Wrappli #4](https://github.com/arikw/wrappli/issues/4)) | Restore is tested, not only save | Unit tested |

## Build, fork or reuse?

I compared forking Peel with building new. Peel is excellent and moving fast, but it is GeckoView-only, so it starts from the heavy end, and it descends from a different design. I am building new, keeping a compatible license, and will offer fixes upstream where they apply. Before writing the GeckoView engine or the APK builder, I will review Peel's and Wrappli's source for proper, credited reuse.

| Document control | Value |
| --- | --- |
| Status | Living record |
| Internal document revision | rev.2 |
| External document version | 1.0.0 |
| Last edited | 2026-12-23T01:00:00-06:00 |
