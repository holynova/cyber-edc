import http.client
import ipaddress
from pathlib import Path
import tempfile
import threading
import unittest
import zipfile

import server


class Downloads(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.folder = Path(tmp.name)
        self.http = server.Server(("127.0.0.1", 0), ipaddress.ip_network("127.0.0.0/8"), self.folder)
        worker = threading.Thread(target=self.http.serve_forever, args=(0.02,), daemon=True)
        worker.start()
        self.addCleanup(self.http.server_close)
        self.addCleanup(self.http.shutdown)

    def request(self, route, method="GET"):
        client = http.client.HTTPConnection(*self.http.server_address, timeout=3)
        with self.subTest(path=route):
            client.request(method, route)
            response = client.getresponse()
            body = response.read()
            client.close()
        return response, body

    def build(self, version):
        path = self.folder / f"CyberEDC-{version}.apk"
        with zipfile.ZipFile(path, "w") as z:
            z.writestr("AndroidManifest.xml", version)
            z.writestr("classes.dex", b"test")
        return path

    def test_live_upgrade(self):
        self.build("0.9.0")
        self.assertIn(b"v0.9.0", self.request("/")[1])
        path = self.build("0.10.0")
        self.assertIn(b"v0.10.0", self.request("/")[1])
        response, body = self.request("/latest.apk")
        self.assertEqual(body, path.read_bytes())
        self.assertIn(path.name, response.headers["Content-Disposition"])
        self.assertEqual(response.headers["Content-Type"], server.APK)
        self.assertEqual(response.headers["Cache-Control"], "no-store")
        head, body = self.request("/latest.apk", "HEAD")
        self.assertEqual(int(head.headers["Content-Length"]), path.stat().st_size)
        self.assertEqual(body, b"")

    def test_private_files(self):
        path = self.build("0.5.0")
        (self.folder / "CyberEDC-1.0.0.apk").symlink_to(path)
        for route in ("/dist/", "/../README.md", "/%2E%2E/.git/config", "/CyberEDC-Studio.blend",
                      "/CyberEDC-0.5.0.apk", "/index.html"):
            self.assertEqual(self.request(route)[0].status, 404)
        self.assertIn(b"v0.5.0", self.request("/")[1])
        self.assertFalse(self.http.verify_request(None, ("192.168.1.2", 2323)))
        self.assertEqual(self.request("/latest.apk", "POST")[0].status, 501)

    def test_incomplete_build(self):
        self.assertEqual(self.request("/latest.apk")[0].status, 503)
        path = self.folder / "CyberEDC-0.5.0.apk"
        path.write_bytes(b"partial")
        self.assertEqual(self.request("/latest.apk")[0].status, 503)
        self.build("0.5.0")
        self.assertEqual(self.request("/latest.apk")[0].status, 200)

    def test_qr_and_art(self):
        self.assertTrue(self.request("/qr.png")[1].startswith(b"\x89PNG"))
        for url in server.ASSETS:
            self.assertEqual(self.request(url)[1][8:12], b"WEBP")


if __name__ == "__main__":
    unittest.main()
