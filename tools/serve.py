"""Serves the APKs in dist\ to the BlackBerry over the USB link: the users' app (LichViet-<version>.apk) and the
dev app (LichVietDev-<version>.apk), which install side by side.

    python serve.py <host> <port> <dist folder>
"""
import html
import http.server
import os
import sys
import urllib.parse

host, port, folder = sys.argv[1], int(sys.argv[2]), sys.argv[3]


def apks():
    return sorted(f for f in os.listdir(folder) if f.lower().endswith('.apk'))


def label(name):
    """"LichVietDev-1.0.28-dev.apk" -> "Lịch Việt Dev (bản thử) 1.0.28-dev"."""
    app, _, version = name[:-4].partition('-')
    return ('Lịch Việt Dev (bản thử)' if app == 'LichVietDev' else 'Lịch Việt') + ' ' + version


class Handler(http.server.BaseHTTPRequestHandler):
    def do_GET(self):
        path = urllib.parse.unquote(self.path.split('?')[0])
        if path in ('/', '/index.html'):
            links = ''.join('<p><a href="/%s">Tải %s</a><br><small>%s</small></p>'
                            % (urllib.parse.quote(f), html.escape(label(f)), html.escape(f)) for f in apks())
            page = ('<!DOCTYPE html><html><head><meta name="viewport" content="width=device-width">'
                    '<title>Lịch Việt</title></head><body style="font-family:sans-serif;padding:12px">'
                    '<h2>Lịch Việt</h2>%s</body></html>' % links)
            self.send(page.encode('utf-8'), 'text/html; charset=utf-8')
        elif path[1:] in apks():
            with open(os.path.join(folder, path[1:]), 'rb') as f:
                self.send(f.read(), 'application/vnd.android.package-archive', path[1:])
        else:
            self.send_error(404)

    def send(self, body, ctype, filename=None):
        self.send_response(200)
        self.send_header('Content-Type', ctype)
        self.send_header('Content-Length', str(len(body)))
        # Never let the phone's browser hand back an older download.
        self.send_header('Cache-Control', 'no-store')
        if filename:
            self.send_header('Content-Disposition', 'attachment; filename="%s"' % filename)
        self.end_headers()
        self.wfile.write(body)


http.server.ThreadingHTTPServer((host, port), Handler).serve_forever()
