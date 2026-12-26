# Help

**How do I use two accounts on one site?** Add the site twice and leave both on "On its own".

**Why does a sign-in with another site fail?** Turn on "Keep links to other sites here", or add the sign-in site under "Also open these sites here". Some providers refuse to sign in inside any WebView. That is their rule, and changing sessions won't help.

**My server says it has a different certificate.** If you renewed it, open the app's settings, find Trusted certificates and remove the old one. If you didn't, don't trust it: something may be intercepting the connection.

**Why won't it open an `http` address?** Plain `http` works only for private addresses, such as `192.168.x.x`, `10.x.x.x`, `100.64.x.x` and names ending in `.local`, `.lan` or `.home.arpa`.

**A site looks broken.** Turn off "Block ads and trackers" for that app, then "Remove tracking from links". If that fixes it, please [report it](https://github.com/GoreeCloud/lite-browser/issues/new).

**The app says my phone can't keep it separate.** Update Android System WebView.

**I chose "Nothing" for the window style. How do I get back?** Swipe back to leave the page, then long-press its icon in the library.

**There's no "Add to home screen".** Your home screen app doesn't accept icons from other apps. Use the "Your apps" widget instead, or a home screen app that allows icons.

**How do I add a widget?** Settings, Home screen. If your home screen app doesn't take widgets from there, hold an empty spot on the home screen, choose Widgets, then Lite Browser. To change which apps it shows, hold the widget and choose its settings, or remove it and add it again.

**How do I see the setup guide or the tips again?** Settings, Help. Your apps and settings stay as they are.

**A site can't use my camera, microphone or location.** Android's web engine offers them only to encrypted sites. A home server on plain `http` can't use them, whatever you allow. Give it a certificate.

**An app shows a letter instead of its logo.** Long-press it in the library, open its settings and tap "Get the icon again". If the letter stays, the site doesn't offer a logo Lite Browser can read.

**How do I take a screenshot of a locked app?** Long-press it, open its settings and turn off "Hide from screenshots and Recents". Then check that Settings, Screenshots, isn't set to Block. Locking the app again hides it again.

**What's in a backup?** Your apps and their settings, as readable text. That includes server addresses, so keep it somewhere private. Sign-ins aren't in it.

| Document control | Value |
| --- | --- |
| Status | Active |
| Internal document revision | rev.4 |
| External document version | 1.0.0 |
| Last edited | 2026-12-26T05:59:08-06:00 |
