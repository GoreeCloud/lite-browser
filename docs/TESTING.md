# Testing

```sh
gradle :core:test                 # safety rules, no device needed
gradle :app:assembleDebug :app:lintDebug

python3 tests/fixture_server.py &  # a pretend home server on 127.0.0.1
python3 tests/device_smoke.py --serial emulator-5580 \
  --apk app/build/outputs/apk/debug/app-debug.apk --shots shots/
```

CI runs the same test on the `preview` build: the shrunk release code, signed with a throwaway key and named `com.goreecloud.litebrowser.preview`. Build it with `gradle :app:assemblePreview` and pass `--package`.

**Use a disposable emulator.** The device test clears Lite Browser's data.

The device test taps through the real app against a real server. It checks what the server received as well as what the screen shows. For example, the link test passes only if the server saw `/second?id=5` with no `utm_` anywhere.

It covers adding a site, tracker blocking, link cleaning, refused links, staying signed in, second accounts, burners, certificate trust and change, the isolation proof, and a scan of the crash log.

`tests/permissions.txt` lists every Android permission. CI fails if the app asks for one more.

**Watch for:** the test tool sometimes can't read a page's text after it reloads, although the page is on screen. The test then checks the server's own record and says so. TalkBack may be affected in the same way, so check that on a real phone.

**Not covered yet:** a full pass on a real phone, tablets, TalkBack, large text, camera, microphone, location, downloads, passkeys, low memory, Android 9 to 14 and Android 17.

| Document control | Value |
| --- | --- |
| Status | Active |
| Internal document revision | rev.2 |
| External document version | 1.0.0 |
| Last edited | 2026-12-23T01:00:00-06:00 |
