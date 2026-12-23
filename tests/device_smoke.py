"""Drives the real app on a disposable emulator against fixture_server.py.

  python3 tests/device_smoke.py --serial emulator-5580 --apk app-debug.apk --shots out/
"""
import argparse, os, re, ssl, subprocess, sys, time, urllib.request
import xml.etree.ElementTree as ET

PKG = "com.goreecloud.litebrowser"
p = argparse.ArgumentParser(); p.add_argument("--serial", required=True); p.add_argument("--apk", required=True); p.add_argument("--shots", default="shots"); A = p.parse_args()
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
        if m: return list(ET.fromstring(m.group(0)).iter("node"))
        time.sleep(.7)
    return []


def label(n): return n.get("text") or n.get("content-desc") or ""


def find(text, exact=True):
    hits = [n for n in nodes() if (label(n) == text if exact else text.lower() in label(n).lower())]
    return hits[-1] if hits else None


def wait(text, exact=True, seconds=25):
    end = time.time() + seconds; nudge = time.time() + 8
    while time.time() < end:
        n = find(text, exact)
        if n is not None: return n
        if time.time() > nudge:  # Android 16's test tool can miss a page's text after a navigation until the page is touched.
            nudge = end; adb("shell", "input", "swipe", "980", "1500", "980", "1450", "200")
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


def home(): adb("shell", "am", "start", "-W", "-n", f"{PKG}/.MainActivity"); time.sleep(1.2)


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


def hits(): return urllib.request.urlopen("http://127.0.0.1:8931/hits").read().decode().split("\n")


adb("install", "-r", A.apk); adb("shell", "pm", "clear", PKG); adb("logcat", "-c")


@step("Empty library invites a first site")
def _(): home(); wait("Every site, its own app"); shot("01-empty")


@step("Reads name, colour and icon from a private http server")
def _():
    add("http://10.0.2.2:8931", picture="02-add"); wait("Fixture"); shot("03-library")
    assert "/app.json" in hits() and "/icon.png" in hits()


@step("Opens the site in its own window")
def _(): tap("Fixture"); wait("session: new", False); shot("04-running")


@step("Blocks the tracker and counts it")
def _(): tap("Menu"); wait("1 request blocked", exact=False); shot("05-menu"); adb("shell", "input", "keyevent", "4"); time.sleep(1)


@step("Cleans tracking out of a tapped link")
def _():
    tap("second page"); time.sleep(2)
    assert "/second?id=5" in hits(), hits()
    assert not any("utm_" in h for h in hits()), hits()


@step("Refuses intent links")
def _():
    tap("open app"); time.sleep(1.5)
    assert PKG in adb("shell", "dumpsys activity activities | grep ResumedActivity"); wait("session: returning", False)


@step("Refuses plain http on the public internet")
def _(): tap("plain http"); wait("example.com isn't encrypted"); wait("Not opened"); shot("06-refused"); tap("Start page"); wait("session: returning", False)


@step("Stays signed in after the app is force-stopped")
def _(): home(); adb("shell", "am", "force-stop", PKG); home(); tap("Fixture"); wait("session: returning", False)


@step("A second copy of the same site starts signed out")
def _():
    add("http://10.0.2.2:8931", name="Second"); tap("Second"); wait("session: new", False)
    home(); tap("Fixture"); wait("session: returning", False)


@step("Two apps in one space share a sign-in")
def _():
    add("http://10.0.2.2:8931", name="FamilyA", space="Family"); tap("FamilyA"); wait("session: new", False)
    add("http://10.0.2.2:8931", name="FamilyB", space="Family"); shot("07-library-space"); tap("FamilyB"); wait("session: returning", False)


@step("A burner forgets between openings")
def _():
    add("http://10.0.2.2:8931", name="Throwaway", burner=True); wait("Throwaway"); shot("08-library-burner")
    tap("Throwaway"); wait("session: new", False); tap("Reload"); wait("session: returning", False)
    tap("Menu"); tap("Close and erase"); time.sleep(1.5); home(); tap("Throwaway"); wait("session: new", False)


@step("Shows a self-signed fingerprint, then trusts exactly that")
def _():
    add("https://10.0.2.2:8943", name="Vault"); tap("Vault"); wait("Is this your server?"); shot("09-certificate")
    tap("Trust for", exact=False); wait("session: new", False)
    adb("shell", "am", "force-stop", PKG); home(); tap("Vault"); wait("session: returning", False)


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
    tap("Sessions"); wait("On their own"); wait("Family"); shot("13-sessions"); tap("Settings"); wait("Save a backup"); shot("14-settings")
    tap("Dark"); time.sleep(1); tap("Library"); time.sleep(1); shot("15-library-dark"); tap("Settings"); tap("Match phone")


@step("Editing an app opens from a long press")
def _():
    tap("Library"); x1, y1, x2, y2 = map(int, re.findall(r"\d+", wait("Fixture").get("bounds"))); x, y = str((x1 + x2) // 2), str((y1 + y2) // 2)
    adb("shell", "input", "swipe", x, y, x, y, "900"); wait("Start page"); shot("16-edit")


@step("No crash in the log")
def _():
    log = adb("logcat", "-d", "-b", "crash"); assert PKG not in log, log[-1500:]


bad = [n for n, ok in results if not ok]
print(f"\n{len(results) - len(bad)}/{len(results)} passed")
sys.exit(1 if bad else 0)
