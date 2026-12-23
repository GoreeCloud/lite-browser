# Testing

```sh
gradle :core:test                 # safety rules, no device needed
gradle :app:assembleDebug :app:lintDebug

python3 tests/fixture_server.py &  # a pretend home server on 127.0.0.1
python3 tests/device_smoke.py --serial emulator-5580 \
  --apk app/build/outputs/apk/debug/app-debug.apk --shots shots/
```

**Use a disposable emulator.** The device test clears Lite Browser's data.

The device test taps through the real app against a real server. It checks what the server received as well as what the screen shows. For example, the link test passes only if the server saw `/second?id=5` with no `utm_` anywhere.

It covers adding a site, tracker blocking, link cleaning, refused links, staying signed in, second accounts, burners, certificate trust and change, the isolation proof, and a scan of the crash log.

`tests/permissions.txt` lists every Android permission. CI fails if the app asks for one more.

**Watch for:** on Android 16, the test tool sometimes can't read a page after a second navigation until the page is touched. The test nudges it. Check the same case with TalkBack on a real phone before calling it only a test problem.

**Not covered yet:** real phones, tablets, TalkBack, large text, camera, microphone, location, downloads, passkeys, low memory, Android 9 to 14 and Android 17.

| Document control | Value |
| --- | --- |
| Status | Active |
| Internal document revision | rev.1 |
| External document version | 1.0.0 |
| Last edited | 2026-12-22T21:20:00-06:00 |
