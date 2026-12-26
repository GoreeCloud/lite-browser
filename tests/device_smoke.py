"""Drives the real app on a disposable emulator against fixture_server.py.

  python3 tests/device_smoke.py --serial emulator-5580 --apk app-debug.apk --shots out/
"""
import argparse, os, re, ssl, struct, subprocess, sys, time, urllib.request
import xml.etree.ElementTree as ET

p = argparse.ArgumentParser(); p.add_argument("--serial", required=True); p.add_argument("--apk", required=True); p.add_argument("--package", default="com.goreecloud.litebrowser"); p.add_argument("--shots", default="shots"); A = p.parse_args()
PKG = A.package
os.makedirs(A.shots, exist_ok=True)
results = []


def adb(*a, binary=False, check=True):
    r = subprocess.run(["adb", "-s", A.serial, *a], capture_output=True, timeout=120)
    if check and r.returncode: raise RuntimeError(r.stderr.decode()[-400:])
    return r.stdout if binary else r.stdout.decode(errors="replace")


def nodes():
    for _ in range(6):
        out = adb("exec-out", "uiautomator", "dump", "/dev/tty", check=False)
        m = re.search(r"<\?xml.*</hierarchy>", out, re.S)
        if m:
            seen = list(ET.fromstring(m.group(0)).iter("node"))
            # Another app's freeze dialog, usually the emulator's launcher. Ours would be reported, not dismissed.
            stuck = [n for n in seen if "isn't responding" in label(n) and "Lite Browser" not in label(n)]; go = [n for n in seen if label(n) == "Wait"]
            if not (stuck and go): return seen
            print("  (dismissed:", label(stuck[0]) + ")", flush=True); press(go[0]); time.sleep(4)
        time.sleep(.7)
    return []


def label(n): return n.get("text") or n.get("content-desc") or ""


def find(text, exact=True):
    hits = [n for n in nodes() if (label(n) == text if exact else text.lower() in label(n).lower())]
    return hits[-1] if hits else None


def wait(text, exact=True, seconds=25):
    end = time.time() + seconds
    while time.time() < end:
        n = find(text, exact)
        if n is not None: return n
        time.sleep(.5)
    raise AssertionError(f"never saw {text!r}. On screen: {[label(n) for n in nodes() if label(n)][:40]}")


def press(n):
    x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
    adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2)); time.sleep(.9)


def tap(text, exact=True, seconds=25): press(wait(text, exact, seconds))


def seek(text, exact=True, tries=8):
    for _ in range(tries):
        if find(text, exact) is not None: return
        adb("shell", "input", "swipe", "500", "1400", "500", "700", "300"); time.sleep(.7)
    wait(text, exact, 1)


def shot(name):
    with open(os.path.join(A.shots, name + ".png"), "wb") as f: f.write(adb("exec-out", "screencap", "-p", binary=True))


def step(name):
    def wrap(f):
        try: f(); results.append((name, True)); print("PASS", name, flush=True)
        except Exception as e: results.append((name, False)); shot(f"fail-{len(results)}"); print("FAIL", name, "::", e, flush=True)
    return wrap


def hide_keyboard():
    if "mInputShown=true" in adb("shell", "dumpsys", "input_method"): adb("shell", "input", "keyevent", "4"); time.sleep(1)


def home(): adb("shell", "am", "start", "-W", "-n", f"{PKG}/com.goreecloud.litebrowser.MainActivity"); time.sleep(1.2)


def named(name): return [n for n in nodes() if label(n) == name]


def add(address, name=None, burner=False, space=None, picture=None):
    home(); tap("Add your first site" if find("Add your first site") is not None else "Add")
    adb("shell", "input", "text", address); tap("Continue"); wait("Sign-in", seconds=30)
    if picture: shot(picture)
    if name:
        field = [n for n in nodes() if n.get("class") == "android.widget.EditText"][-1]; press(field)
        adb("shell", "input", "keyevent", "KEYCODE_MOVE_END"); adb("shell", "input", "keyevent", *["KEYCODE_DEL"] * 40)
        adb("shell", "input", "text", name); hide_keyboard()
    if burner: seek("Burner"); tap("Burner")
    if space:
        seek("In a space"); tap("In a space"); wait("Space name")
        field = [n for n in nodes() if n.get("class") == "android.widget.EditText"][-1]
        if field.get("text") != space:  # The last space you used is already filled in.
            press(field); adb("shell", "input", "text", space); time.sleep(.5); hide_keyboard()
    seek("Add to library", exact=False); tap("Add to library", exact=False); time.sleep(1)


CHECKED = 0


def session(state):
    """What the page says. The test tool sometimes can't read a page after it reloads; the server's own record then decides,
    but only if it served a page since the last check."""
    global CHECKED
    end = time.time() + 25; blind = time.time() + 8
    while time.time() < end:
        said = [label(n) for n in nodes() if label(n).startswith("session: ")]
        if said and said[-1] == f"session: {state}": CHECKED = len(served()); return
        if not said and time.time() > blind and len(served()) > CHECKED and served()[-1] == state: CHECKED = len(served()); print("  (read from the server)", flush=True); return
        time.sleep(.5)
    raise AssertionError(f"expected {state!r}, page said {said}, server said {served()[-3:]}")


def link(text):
    """Taps a link on the page. A fresh window makes the page readable again."""
    end = time.time() + 8
    while time.time() < end and find(text) is None: time.sleep(.5)
    if find(text) is None: adb("shell", "am", "force-stop", PKG); home(); tap("Fixture")
    tap(text)


def served(): return urllib.request.urlopen("http://127.0.0.1:8931/pages").read().decode().split("\n")


def hits(): return urllib.request.urlopen("http://127.0.0.1:8931/hits").read().decode().split("\n")


# A slow emulator can freeze its own launcher and cover the screen. Ours is checked for freezes at the end.
adb("shell", "settings", "put", "global", "hide_error_dialogs", "1"); time.sleep(20)
for _ in range(4): nodes(); time.sleep(5)
adb("install", "-r", A.apk); adb("shell", "pm", "clear", PKG); adb("logcat", "-c")


@step("A new phone starts with the setup guide, and it can be skipped")
def _():
    home(); wait("Set up in 3 short steps"); shot("30-guide-welcome"); tap("Set up in 3 short steps"); wait("Which site first?")
    tap("Address"); adb("shell", "input", "text", "http://photos.example.org"); tap("Continue"); wait("needs https", exact=False); hide_keyboard(); shot("31-guide-refused")
    tap("Back"); tap("Skip setup"); wait("Add your first site")
    adb("shell", "am", "force-stop", PKG); home(); wait("Add your first site"); assert find("Skip setup") is None, "the guide came back"


@step("Empty library invites a first site")
def _(): home(); wait("Every site, its own app"); shot("01-empty")


@step("Reads name, colour and icon from a private http server")
def _():
    add("http://10.0.2.2:8931", picture="02-add"); wait("Fixture"); shot("03-library")
    assert "/app.json" in hits() and "/icon.png" in hits()


@step("The first tip points at the first app")
def _():
    wait("Hold an app to change it"); wait("1 of 3"); shot("32-tip-hold"); tap("No more tips"); time.sleep(1); assert find("Hold an app to change it") is None


@step("Opens the site in its own window")
def _(): tap("Fixture"); session("new"); shot("04-running")


@step("Gives the recent apps screen the icon's own color")
def _():
    # Without a color of its own, Android fills in the theme's pale default.
    found = re.findall(r'label="Fixture".*?primaryColor=([0-9a-f]+)', adb("shell", "dumpsys", "activity", "activities"), re.S)
    assert found and found[0].startswith("ff") and found[0] != "fff5f5f5", f"no color of its own: {found[:3]}"


@step("Blocks the tracker and counts it")
def _(): tap("Menu"); wait("1 request blocked", exact=False); shot("05-menu"); adb("shell", "input", "keyevent", "4"); time.sleep(1)


@step("Cleans tracking out of a tapped link")
def _():
    link("second page"); time.sleep(2)
    assert "/second?id=5" in hits(), hits()
    assert not any("utm_" in h for h in hits()), hits()


@step("Refuses intent links")
def _():
    link("open app"); time.sleep(1.5)
    assert PKG in adb("shell", "dumpsys activity activities | grep ResumedActivity"); session("returning")


@step("Refuses plain http on the public internet")
def _(): link("plain http"); wait("example.com isn't encrypted"); wait("Not opened"); shot("06-refused"); tap("Start page"); session("returning")


@step("Stays signed in after the app is force-stopped")
def _(): home(); adb("shell", "am", "force-stop", PKG); home(); tap("Fixture"); session("returning")


@step("A second copy of the same site starts signed out")
def _():
    add("http://10.0.2.2:8931", name="Second"); tap("Second"); session("new")
    home(); tap("Fixture"); session("returning")


@step("Two apps in one space share a sign-in")
def _():
    add("http://10.0.2.2:8931", name="FamilyA", space="Family"); tap("FamilyA"); session("new")
    add("http://10.0.2.2:8931", name="FamilyB", space="Family"); shot("07-library-space"); tap("FamilyB"); session("returning")


@step("Asks for location once, not twice")
def _():
    # Browsers offer location only to encrypted sites and to this device itself, so the server is reached as 127.0.0.1.
    adb("reverse", "tcp:8931", "tcp:8931")
    for p in ("ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION"): adb("shell", "pm", "revoke", PKG, f"android.permission.{p}", check=False)
    add("http://127.0.0.1:8931/where/"); tap("Where"); tap("Find me"); tap("Allow once"); tap("ONLY THIS TIME"); time.sleep(5); shot("08-location")
    assert not named("Allow once"), "asked a second time for the same request"


@step("Draws an SVG logo, safely")
def _():
    add("http://10.0.2.2:8931/svg/"); x1, y1, x2, _y = map(int, re.findall(r"\d+", wait("Vector").get("bounds"))); shot("08-svg")
    raw = adb("exec-out", "screencap", binary=True); w, h = struct.unpack("<II", raw[:8]); start = len(raw) - w * h * 4
    density = int(re.findall(r"\d+", adb("shell", "wm", "density"))[-1]) / 160
    # The middle, and close to the left and right edges: the tile must fill its place, with no white frame.
    for dx in (0, -26, 26):
        at = start + (int(y1 - 38 * density) * w + int((x1 + x2) / 2 + dx * density)) * 4; r, g, b = raw[at:at + 3]
        assert abs(r - 0x7c) < 9 and abs(g - 0x3a) < 9 and abs(b - 0xed) < 9, (dx, r, g, b)
    assert "/leak" not in hits(), "the logo reached the network"


@step("A burner forgets between openings")
def _():
    add("http://10.0.2.2:8931", name="Throwaway", burner=True); wait("Throwaway"); shot("08-library-burner")
    tap("Throwaway"); session("new"); tap("Reload"); session("returning")
    tap("Menu"); tap("Close and erase"); time.sleep(1.5); home(); tap("Throwaway"); session("new")


@step("Shows a self-signed fingerprint, then trusts exactly that")
def _():
    add("https://10.0.2.2:8943", name="Vault"); tap("Vault"); wait("Is this your server?"); shot("09-certificate")
    tap("Trust for", exact=False); session("new")
    adb("shell", "am", "force-stop", PKG); home(); tap("Vault"); session("returning")


@step("Another app does not inherit that trust")
def _(): add("https://10.0.2.2:8943", name="Other"); tap("Other"); wait("Is this your server?"); tap("Don't open"); wait("Couldn't verify", False)


@step("Stops when the certificate changes")
def _():
    c = ssl.create_default_context(); c.check_hostname = False; c.verify_mode = ssl.CERT_NONE  # fixture on loopback only
    urllib.request.urlopen(urllib.request.Request("https://127.0.0.1:8943/rotate", data=b"", method="POST"), context=c)
    adb("shell", "am", "force-stop", PKG); home(); tap("Vault"); wait("has a different certificate", exact=False); assert find("Encrypted", False) is None; shot("10-certificate-changed")


@step("Isolation proof passes on this engine")
def _():
    home(); tap("Shield"); wait("Isolation proof"); shot("11-shield"); tap("Run the proof"); wait("Sessions are separate", seconds=40); shot("12-proof")


@step("Sessions and settings open")
def _():
    tap("Sessions"); wait("On their own"); wait("Family"); shot("13-sessions"); tap("Settings"); wait("Your apps widget"); shot("14-settings")
    tap("Dark"); time.sleep(1); tap("Library"); time.sleep(1); shot("15-library-dark"); tap("Settings"); tap("Match phone")


@step("Editing an app opens from a long press")
def _():
    tap("Library"); x1, y1, x2, y2 = map(int, re.findall(r"\d+", wait("Fixture").get("bounds"))); x, y = str((x1 + x2) // 2), str((y1 + y2) // 2)
    adb("shell", "input", "swipe", x, y, x, y, "900"); wait("Start page"); shot("16-edit")
    # The page must scroll below the clock, never behind it.
    tops = [int(re.findall(r"\d+", n.get("bounds"))[1]) for n in nodes() if n.get("scrollable") == "true"]
    assert tops and min(tops) > 20, f"settings scroll behind the clock: {tops}"


@step("The guide adds a real app and goes on where it was interrupted")
def _():
    top(); tap("Settings"); seek("See the setup guide again"); tap("See the setup guide again"); tap("Set up in 3 short steps"); wait("Which site first?")
    tap("Address"); adb("shell", "input", "text", "http://10.0.2.2:8931/where/"); tap("Continue"); wait("isn't encrypted", exact=False); shot("33-guide-site"); tap("Continue"); wait("Who shares its sign-in?")
    adb("shell", "am", "force-stop", PKG); home(); wait("Which site first?"); wait("isn't encrypted", exact=False); tap("Continue"); wait("Who shares its sign-in?"); shot("34-guide-signin")
    tap("Continue"); wait("is ready", exact=False); shot("35-guide-ready"); tap("Go to my library"); wait("Library"); assert find("Set up in 3 short steps") is None


@step("The tips lead through the real buttons")
def _():
    top(); tap("Settings"); seek("Show the tips again"); tap("Show the tips again"); wait("Hold an app to change it"); tap("Next")
    wait("This is the real address"); shot("36-tip-address"); tap("Next"); wait("Tap an app to move it"); shot("37-tip-sessions"); tap("Done"); time.sleep(1); assert find("Tap an app to move it") is None
    adb("shell", "am", "force-stop", PKG); home(); wait("Library"); assert find("No more tips") is None


def on_home(text, exact=True):
    """Looks through the home screen's pages."""
    adb("shell", "input", "keyevent", "3"); time.sleep(2)
    for _ in range(4):
        if find(text, exact) is not None: return
        adb("shell", "input", "swipe", "900", "900", "150", "900", "250"); time.sleep(1.5)
    raise AssertionError(f"{text!r} is not on the home screen. Seen: {[label(n) for n in nodes() if label(n)][:30]}")


def pin(name):
    """True when the home screen app took the widget."""
    top(); tap("Settings"); tap(name); time.sleep(3)
    for words in ("Add to home screen", "Add to Home screen", "Add automatically"):
        if find(words) is not None: tap(words); time.sleep(3); return True
    print("  (this home screen app takes no widgets from an app)", flush=True); return False


@step("Two widgets are offered, and they work on a home screen")
def _():
    offered = set(re.findall(re.escape(PKG) + r"/com\.goreecloud\.litebrowser\.(\w+)", adb("shell", "dumpsys", "appwidget"))); assert offered == {"AppsWidget", "ShieldWidget"}, offered
    if not pin("Shield widget"): return
    on_home("requests blocked", exact=False); shot("38-widget-shield")
    assert pin("Your apps widget"); on_home("Nothing chosen yet"); shot("39-widget-empty"); tap("Choose"); wait("Choose apps"); tap("Fixture"); tap("Second"); shot("40-widget-choose"); tap("Save")
    on_home("Open Fixture"); shot("41-widget-apps"); tap("Open Fixture"); wait("Menu"); session("returning")


def black():
    """Android draws a protected window as pure black in a real capture. The status and navigation bars don't count."""
    raw = adb("exec-out", "screencap", binary=True); w, h = struct.unpack("<II", raw[:8]); p = raw[len(raw) - w * h * 4:]
    area = p[h * 10 // 100 * w * 4:h * 88 // 100 * w * 4]
    return not any(any(area[c::4]) for c in range(3))


def captured(allowed, what):
    for _ in range(8):
        if black() != allowed: return
        time.sleep(1)
    raise AssertionError(f"{what}: expected screenshots {'allowed' if allowed else 'blocked'}")


def top():
    """The library or settings. Goes back from an app's own settings, which can be scrolled so far that nothing on them says Back."""
    home()
    for _ in range(3):
        if find("Library") is not None: return
        adb("shell", "input", "keyevent", "4"); time.sleep(1)
    wait("Library")


def pick(mode): press(next(n for n in nodes() if label(n) == mode))  # Sign-in windows repeat these words further down.


def choose(mode): top(); tap("Settings"); seek("Always allow"); pick(mode); time.sleep(.5)


def edit(name):
    top(); tap("Library"); x1, y1, x2, y2 = map(int, re.findall(r"\d+", wait(name).get("bounds"))); x, y = str((x1 + x2) // 2), str((y1 + y2) // 2)
    adb("shell", "input", "swipe", x, y, x, y, "900"); wait("Start page")


HIDE, LOCK = "Hide from screenshots and Recents", "Unlock with your phone's screen lock"


def is_on(text):
    middle = lambda n: sum(map(int, re.findall(r"\d+", n.get("bounds"))[1::2])) / 2
    wait(text); seen = nodes(); y = middle([n for n in seen if label(n) == text][-1])
    return min((n for n in seen if n.get("checkable") == "true"), key=lambda n: abs(middle(n) - y)).get("checked") == "true"


def switch(text, on):
    seek(text); adb("shell", "input", "swipe", "500", "1400", "500", "1100", "500"); time.sleep(1)  # Clear of the bottom edge.
    tap(text); assert is_on(text) == on, f"{text} should be {on}"


@step("Screenshots can be blocked and allowed, also in a site")
def _():
    top(); captured(True, "the start"); choose("Block"); captured(False, "Block")
    tap("Library"); tap("Fixture"); wait("Menu"); captured(False, "a site after Block")
    choose("Allow until I leave"); captured(True, "a temporary choice"); adb("shell", "input", "keyevent", "3"); time.sleep(2); home(); captured(False, "coming back")
    choose("Always allow"); captured(True, "Always allow"); shot("17-screenshots")
    adb("shell", "am", "force-stop", PKG); home(); captured(True, "Always allow after a restart")


@step("A hidden app stays hidden when the choice for all apps changes")
def _():
    edit("Fixture"); switch(HIDE, True); shot("18-hidden"); top(); tap("Fixture"); wait("Menu"); captured(False, "a hidden app")
    choose("Block"); pick("Always allow"); captured(True, "the library")  # Its window is still open behind this.
    tap("Library"); tap("Fixture"); wait("Menu"); captured(False, "a hidden app after the change")
    edit("Fixture"); switch(HIDE, False); top(); tap("Fixture"); wait("Menu"); captured(True, "no longer hidden")


@step("A lock hides an app until you decide otherwise")
def _():
    edit("Second"); switch(LOCK, True); assert is_on(HIDE), "a lock should hide"
    switch(HIDE, False); seek("Its pages can be captured", exact=False); shot("19-locked-shown")
    switch(LOCK, False); switch(LOCK, True); assert is_on(HIDE), "locking again should hide again"
    switch(LOCK, False); assert not is_on(HIDE)


@step("A sign-in window starts hidden, and its page doesn't")
def _():
    top(); tap("Library"); add("http://10.0.2.2:8931/secret/"); tap("Secret"); wait("Sign in to 10.0.2.2"); captured(False, "a sign-in window")
    tap("Cancel"); captured(True, "the page behind it")


@step("No crash or freeze in the log")
def _():
    frozen = [l for l in adb("logcat", "-d", "-b", "events").splitlines() if "am_anr" in l and PKG in l]; assert not frozen, frozen
    log = adb("logcat", "-d", "-b", "crash"); assert PKG not in log, "\n".join(l[:300] for l in log.splitlines() if re.search(r"pid: |Abort message|FATAL|Exception|DanglingUntriaged|Dangling|backtrace", l))[:3000]


bad = [n for n, ok in results if not ok]
print(f"\n{len(results) - len(bad)}/{len(results)} passed")
sys.exit(1 if bad else 0)
