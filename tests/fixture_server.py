"""A pretend home server for the device tests. Synthetic data only.

  8931  http   "Fixture Media": manifest, icon, sets a cookie, loads a tracker, tries to leave its site
  8943  https  the same site behind a certificate it signed itself; POST /rotate swaps the certificate
"""
import http.server, os, ssl, struct, subprocess, sys, tempfile, threading, zlib

HITS = []
PAGES = []


def png(size=192, rgb=(15, 118, 110)):
    rows = b"".join(b"\0" + b"".join(bytes(rgb if (x - size / 2) ** 2 + (y - size / 2) ** 2 > (size * .28) ** 2 else (255, 255, 255)) for x in range(size)) for y in range(size))
    chunk = lambda t, d: struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d))
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", size, size, 8, 2, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(rows)) + chunk(b"IEND", b"")


ICON = png()
PAGE = """<!doctype html><html><head><meta charset=utf-8><meta name=viewport content="width=device-width"><title>Fixture Media page</title>
<link rel=manifest href=/app.json><meta name=theme-color content="#0f766e">
<style>body{{font:18px system-ui;margin:24px;color:#1c1917;background:#fafaf9}}a{{display:block;padding:14px 0;color:#0f766e}}</style></head><body>
<h1>Fixture Media</h1><p>session: {seen}</p>
<a href="/second?utm_source=mail&id=5">second page</a><a href="https://example.com/">other site</a><a href="intent://x#Intent;scheme=market;end">open app</a><a href="http://example.com/">plain http</a>
<script src="https://www.google-analytics.com/analytics.js"></script></body></html>"""


class Handler(http.server.BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def do_GET(self):
        HITS.append(self.path)
        status, extra = 200, []
        if self.path == "/app.json":
            kind, body = "application/manifest+json", b'{"name":"Fixture Media Server","short_name":"Fixture","start_url":"/","theme_color":"#0f766e","icons":[{"src":"/icon.png","sizes":"192x192"}]}'
        elif self.path == "/icon.png":
            kind, body = "image/png", ICON
        elif self.path == "/where/":
            kind, body = "text/html", b'''<!doctype html><title>Where</title><p id="o">idle<p><button style="font-size:22px;padding:16px" onclick="o.textContent='asking';navigator.geolocation.getCurrentPosition(()=>o.textContent='found',e=>o.textContent='gave up '+e.code,{timeout:60000})">Find me</button>'''
        elif self.path == "/svg/":
            kind, body = "text/html", b'<!doctype html><title>Vector</title><link rel="icon" type="image/svg+xml" href="logo.svg"><p>vector'
        elif self.path == "/svg/logo.svg":  # A rounded tile with a clear margin, like most GoreeCloud icons, plus things an icon must never do.
            kind, body = "image/svg+xml", b'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 128 128"><rect x="4" y="4" width="120" height="120" rx="28" fill="#7c3aed"/><image href="http://10.0.2.2:8931/leak" width="9" height="9"/><script>fetch("http://10.0.2.2:8931/leak")</script></svg>'
        elif self.path == "/secret/":  # Asks the app, not its site reader, for a name and password.
            kind, body = "text/html", b"<!doctype html><title>Secret</title><p>members only"
            if "wv" in self.headers.get("User-Agent", ""): status, extra = 401, [("WWW-Authenticate", 'Basic realm="Fixture"')]
        elif self.path == "/hits":
            kind, body = "text/plain", "\n".join(HITS).encode()
        elif self.path == "/pages":
            kind, body = "text/plain", "\n".join(PAGES).encode()
        else:
            seen = "returning" if "seen=1" in self.headers.get("Cookie", "") else "new"
            if "wv" in self.headers.get("User-Agent", ""): PAGES.append(seen)  # the app itself, not its site reader
            kind, body = "text/html", PAGE.format(seen=seen).encode()
            extra = [("Set-Cookie", "seen=1; Max-Age=86400; Path=/")]
        self.send_response(status)
        for k, v in [("Content-Type", kind), ("Content-Length", str(len(body))), *extra]:
            self.send_header(k, v)
        self.end_headers(); self.wfile.write(body)

    def do_POST(self):
        CONTEXT.load_cert_chain(*certificate()); self.send_response(200); self.send_header("Content-Length", "0"); self.end_headers()

    def log_message(self, *a): pass


def certificate():
    d = tempfile.mkdtemp(); c, k = os.path.join(d, "c.pem"), os.path.join(d, "k.pem")
    subprocess.run(["openssl", "req", "-x509", "-newkey", "rsa:2048", "-nodes", "-days", "30", "-subj", "/CN=fixture", "-addext", "subjectAltName=IP:10.0.2.2", "-keyout", k, "-out", c], check=True, capture_output=True)
    return c, k


CONTEXT = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
if __name__ == "__main__":
    CONTEXT.load_cert_chain(*certificate())
    plain = http.server.ThreadingHTTPServer(("127.0.0.1", 8931), Handler)
    secure = http.server.ThreadingHTTPServer(("127.0.0.1", 8943), Handler)
    secure.socket = CONTEXT.wrap_socket(secure.socket, server_side=True)
    threading.Thread(target=secure.serve_forever, daemon=True).start()
    print("ready", flush=True)
    try: plain.serve_forever()
    except KeyboardInterrupt: sys.exit(0)
