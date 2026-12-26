# Changelog

## 0.1.0-dev.9 (unreleased, 2026-12-26)

- **Setup guide:** a welcome and three short steps that end with your first site added. You can skip it, restore a backup instead, or see it again in Settings. If you leave in the middle, it goes on where you were
- **Tips:** three short notes that point at the real buttons. "No more tips" ends them, and Settings brings them back
- **Widget "Your apps":** opens the sites you pick in one tap. Nothing is shown until you pick it, and a locked app still asks for your screen lock
- **Widget "Shield":** how much was blocked, and whether an app may use your camera, microphone or location without asking. It never names a locked, hidden or burner app
- If you already have apps, the guide and the tips don't start by themselves

## 0.1.0-dev.8 (unreleased, 2026-12-26)

- In the recent apps screen, a site's icon now sits on its own color instead of being a small square on white

## 0.1.0-dev.7 (unreleased, 2026-12-25)

- Settings has a screenshot choice for the whole of Lite Browser: block, allow until you leave, or always allow. It also covers screen recording and sharing. Nothing changes until you choose
- An app locked with your phone's screen lock is still hidden from screenshots, but now you can decide otherwise. Locking it again hides it again
- A link whose tracking is removed now opens a moment later, after Android's web engine has finished asking about it. The engine crashed once at that point in a test
- The window that asks for a site's name and password is hidden from screenshots unless you allow it
- Uses the released GoreeCloud UI 1.3.0 library instead of a copy of its source. The screens stay the same

## 0.1.0-dev.6 (unreleased, 2026-12-23)

- Location works the first time a site asks. Before, Lite Browser asked a second time by itself while the page was waiting, and the page gave up
- "Allow once" for location lasts until you leave or reload the page

## 0.1.0-dev.5 (unreleased, 2026-12-23)

Found while testing on a OnePlus Nord N200 with Android 17.

- An app's settings and the Add screen no longer scroll behind the clock, or under the camera in landscape
- Choosing approximate location is respected. Lite Browser no longer asks again for the precise one

## 0.1.0-dev.4 (unreleased, 2026-12-23)

- Icons with a clear margin around them now fill their tile, instead of shrinking onto a white square

## 0.1.0-dev.3 (unreleased, 2026-12-23)

- Pale icons have a thin edge, so they stand out from the background
- Scrolling text fades out above the navigation bar instead of being cut in half
- The library title lines up with the other screens

## 0.1.0-dev.2 (unreleased, 2026-12-23)

Found on the first real phone.

- Sites that only offer an SVG logo now get their icon instead of a letter
- "Get the icon again" in an app's settings
- Says why when your home screen app can't take icons, instead of hiding the button
- Clearer wording for restoring a backup

## 0.1.0-dev.1 (unreleased, 2026-12-22)

First working slice.

- Library, sessions, shield and settings screens
- Add a site by address or by sharing a link; name, colour and icon are read from the site
- Own, space, shared and burner sessions, and the isolation proof
- Per-app certificate trust for self-signed servers
- Tracker blocking, link cleaning, home network guard
- Home screen icons, per-app Recents entries, screen lock
- JSON backup and restore
- App icon approved on 2026-12-22
- Preview build: the small release code, installable next to a future release

### Known issues

- Downloads that a page creates in memory (`blob:` and `data:`) aren't supported. The app says so.
- Downloads from a server with a self-signed certificate fail, because Android's download manager doesn't know about the certificate you trusted.
- Links that open a new window open in the same window.
- Protected video (DRM) is refused.
- Passkeys are untested.
- With the three-button system navigation, choosing Dark in Lite Browser while the phone is light can leave the system buttons dim. Seen on the Android 15 emulator. With gesture navigation on an Android 17 phone everything is readable.
- The interface is English only and its text isn't in resource files yet.
- Site grouping uses a short built-in list, not the full Public Suffix List. Two strangers on an unlisted shared host could be treated as one site for link handling. Session isolation is not affected.

| Document control | Value |
| --- | --- |
| Status | Living record |
| Internal document revision | rev.9 |
| External document version | 1.0.0 |
| Last edited | 2026-12-26T05:59:08-06:00 |
