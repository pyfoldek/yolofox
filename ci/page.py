#!/usr/bin/env python3
"""Serves a test page: a cookie notice, a long text and a sound that a site would pause in the background."""
import http.server
import io
import math
import struct
import wave

PAGE = """<!doctype html><meta name=viewport content="width=device-width"><title>Test page</title>
<body style="font:18px sans-serif;margin:16px;padding-bottom:20px">
<h1 id=cookies>COOKIES-ASKED</h1><button id=play style="font-size:24px;padding:20px">PLAY-SOUND</button>
<p id=log style="font-size:22px">LOG-EMPTY</p><audio id=a src=/tone.wav loop></audio>
<div id=b style="position:fixed;bottom:0;left:0;right:0;background:#fc0;padding:30px">Notice
<button id=onetrust-accept-btn-handler>ACCEPT</button> <button id=onetrust-reject-all-handler>REJECT</button></div>
<div id=text></div><script>
const $ = (i) => document.getElementById(i);
$("onetrust-accept-btn-handler").onclick = () => { $("cookies").textContent = "COOKIES-ACCEPTED"; $("b").remove(); };
$("onetrust-reject-all-handler").onclick = () => { $("cookies").textContent = "COOKIES-REFUSED"; $("b").remove(); };
$("play").onclick = () => $("a").play();
let hidden = 0;
document.addEventListener("visibilitychange", () => { hidden++; if (document.hidden) $("a").pause(); });
setInterval(() => { $("log").textContent = `SOUND-${$("a").paused ? "PAUSED" : "PLAYING"} HIDDEN-${hidden} SPEED-${$("a").playbackRate}`; }, 300);
for (let i = 1; i < 80; i++) $("text").insertAdjacentHTML("beforeend", `<p>Paragraph ${i}. ${"Long reading text. ".repeat(12)}</p>`);
</script>"""

buffer = io.BytesIO()
with wave.open(buffer, "wb") as w:
    w.setparams((1, 2, 22050, 0, "NONE", ""))
    w.writeframes(b"".join(struct.pack("<h", int(6000 * math.sin(i * 0.12))) for i in range(22050 * 5)))


class Handler(http.server.BaseHTTPRequestHandler):
    def do_GET(self):
        sound = self.path.startswith("/tone")
        body = buffer.getvalue() if sound else PAGE.encode()
        self.send_response(200)
        self.send_header("Content-Type", "audio/wav" if sound else "text/html; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, *args):
        pass


http.server.ThreadingHTTPServer(("127.0.0.1", 8765), Handler).serve_forever()
