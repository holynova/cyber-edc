"""Private, read-only Cyber EDC download endpoint for a single Mac LAN."""
import argparse
import fcntl
from functools import lru_cache
import hashlib
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import io
import ipaddress
from pathlib import Path
import re
import socket
from socketserver import TCPServer
import struct
import time
import zipfile

import segno

ROOT = Path(__file__).resolve().parents[2]
NAME = re.compile(r"CyberEDC-([0-9]{1,6}\.[0-9]{1,6}\.[0-9]{1,6})\.apk")
ASSETS = {"/" + part + ".webp": ROOT / "app/src/main/assets/parts" / (part + ".webp")
          for part in ("dial_base", "dial_grip", "dial_index")}
ASSETS["/icon.webp"] = ROOT / "app/src/main/res/drawable-nodpi/launcher_part.webp"
APK = "application/vnd.android.package-archive"


@lru_cache(maxsize=1)
def read_apk(path, stamp):
    # Hold one small immutable snapshot so a rebuild cannot truncate an active download.
    data = path.read_bytes()
    with zipfile.ZipFile(io.BytesIO(data)) as z:
        if not {"AndroidManifest.xml", "classes.dex"}.issubset(z.namelist()) or z.testzip():
            raise ValueError("Incomplete APK")
    return data, hashlib.sha256(data).hexdigest()


def latest(folder):
    found = []
    for path in folder.glob("CyberEDC-*.apk"):
        match = NAME.fullmatch(path.name)
        if match and not path.is_symlink() and path.is_file():
            found.append((tuple(map(int, match[1].split("."))), match[1], path))
    if not found:
        raise FileNotFoundError("No APK available")
    _, version, path = max(found)
    st = path.stat()
    data, digest = read_apk(path, (st.st_ino, st.st_mtime_ns, st.st_size))
    return version, path.name, data, digest


def qr_png(url):
    stream = io.BytesIO()
    segno.make_qr(url, error="m").save(stream, kind="png", scale=12, border=4)
    return stream.getvalue()


class Handler(BaseHTTPRequestHandler):
    server_version = "CyberEDC"
    sys_version = ""
    timeout = 15

    def log_request(self, *args, **kwargs):
        pass  # No access history.

    def reply(self, data, mime, status=200, name=None):
        self.send_response(status)
        self.send_header("Content-Type", mime)
        self.send_header("Content-Length", str(len(data)))
        self.send_header("Cache-Control", "no-store")
        self.send_header("Content-Security-Policy",
                         "default-src 'none'; style-src 'unsafe-inline'; img-src 'self'; frame-ancestors 'none'")
        self.send_header("X-Content-Type-Options", "nosniff")
        if name:
            self.send_header("Content-Disposition", f'attachment; filename="{name}"')
        self.end_headers()
        if self.command != "HEAD":
            self.wfile.write(data)

    def do_HEAD(self):
        self.do_GET()

    def do_GET(self):
        route = self.path.partition("?")[0]
        try:
            if route in ASSETS:
                return self.reply(ASSETS[route].read_bytes(), "image/webp")
            if route == "/qr.png":
                return self.reply(self.server.qr, "image/png")
            if route not in ("/", "/latest.apk"):
                return self.reply(b"Not found", "text/plain", 404)
            version, name, data, digest = latest(self.server.folder)
            if route == "/latest.apk":
                return self.reply(data, APK, name=name)
            html = Path(__file__).with_name("index.html").read_text(encoding="utf-8")
            for key, value in {"VERSION": version, "SIZE": f"{len(data)/1e6:.2f}",
                               "HASH": digest, "URL": self.server.url}.items():
                html = html.replace("{{" + key + "}}", value)
            self.reply(html.encode(), "text/html; charset=utf-8")
        except (ConnectionError, TimeoutError):
            pass
        except (OSError, ValueError, zipfile.BadZipFile):
            self.reply("安装包暂不可用，请稍后刷新。".encode(), "text/plain; charset=utf-8", 503)


class Server(ThreadingHTTPServer):
    def __init__(self, address, network, folder):
        self.network = network
        self.folder = folder
        super().__init__(address, Handler)
        self.url = "http://%s:%d/" % self.server_address
        self.qr = qr_png(self.url)

    def server_bind(self):
        # The default HTTPServer reverse lookup can stall startup without DNS.
        TCPServer.server_bind(self)
        self.server_name, self.server_port = self.server_address

    def verify_request(self, request, client_address):
        return ipaddress.ip_address(client_address[0]) in self.network


def lan_address(interface, network):
    # Darwin SIOCGIFADDR (_IOWR('i', 33, struct ifreq)). Read the interface
    # directly, including after sleep or DHCP changes, without spawning a process.
    with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as sock:
        try:
            addr = fcntl.ioctl(sock, 0xc0206921, struct.pack("16s16x", interface.encode()))
        except OSError:
            return None
    value = socket.inet_ntoa(addr[20:24])
    return value if ipaddress.ip_address(value) in network else None


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--interface", required=True)
    parser.add_argument("--network", type=ipaddress.IPv4Network, required=True)
    parser.add_argument("--port", type=int, default=8787)
    args = parser.parse_args()
    if not any(args.network.subnet_of(ipaddress.ip_network(cidr))
               for cidr in ("10.0.0.0/8", "172.16.0.0/12", "192.168.0.0/16")):
        parser.error("Only a private IPv4 LAN is supported")
    while True:
        addr = lan_address(args.interface, args.network)
        if not addr:
            time.sleep(5)
            continue
        with Server((addr, args.port), args.network, ROOT / "dist") as server:
            print("Serving", server.url, flush=True)
            server.timeout = 2
            check = time.monotonic() + 5
            while True:
                server.handle_request()
                if time.monotonic() >= check:
                    if lan_address(args.interface, args.network) != addr:
                        break
                    check = time.monotonic() + 5


if __name__ == "__main__":
    main()
