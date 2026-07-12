from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
import os
import sys


class SpaHandler(SimpleHTTPRequestHandler):
    def send_head(self):
        requested_path = Path(self.translate_path(self.path))
        if not requested_path.exists() and "." not in Path(self.path).name:
            self.path = "/index.html"
        return super().send_head()


def main():
    port = int(sys.argv[1]) if len(sys.argv) > 1 else 3000
    directory = Path(sys.argv[2]) if len(sys.argv) > 2 else Path("dist-static")
    os.chdir(directory)
    server = ThreadingHTTPServer(("127.0.0.1", port), SpaHandler)
    print(f"Serving Angular SPA from {directory.resolve()} on http://localhost:{port}")
    server.serve_forever()


if __name__ == "__main__":
    main()
