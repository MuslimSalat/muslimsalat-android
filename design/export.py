"""Renders every design board to docs/design/<board>.png with headless Chrome.

    python3 design/gen.py && python3 design/export.py
"""
import json, os, re, subprocess, tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "docs", "design")
CHROME = os.environ.get("CHROME_PATH", "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome")
BLOBS = {"1125258091085265d2dfbc460662b1cf": "icon-512.png", "33f14cf97e812dd716fe0f20a997ac0b": "body.webp",
         "d177132b9f9f2c8e4f165d258f2a6ac3": "throne.webp", "ae30c1508bf328e7070c4b1ef7b00eb9": "rete.webp",
         "041fb48ed2a5ce63a76058a33181cc82": "needle.webp", "4ed912ec43e99c74db01999020b61aaa": "hub.webp",
         "e7d47509b6770523e45d9c92cd4bc9a5": "kaaba.webp"}


def plain(source):
    inner = re.search(r"<x-dc>(.*)</x-dc>", source, re.S).group(1)
    helmet = re.search(r"<helmet>(.*?)</helmet>", inner, re.S).group(1)
    body = inner.split("</helmet>", 1)[1]
    for blob, name in BLOBS.items():
        body = body.replace("/_blob/" + blob, "file://" + os.path.join(HERE, "assets", name))
    return f'<!doctype html><html lang="en"><head><meta charset="utf-8">{helmet}</head><body>{body}</body></html>'


def main():
    boards = json.load(open(os.path.join(HERE, "project", "canvas.json")))["boards"]
    os.makedirs(OUT, exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        for file, box in boards.items():
            name, w, h = file[:-len(".dc.html")], box["w"], box["h"]
            page = os.path.join(tmp, name + ".html")
            open(page, "w").write(plain(open(os.path.join(HERE, "project", file)).read()))
            # Chrome will not make a window as narrow as a phone, so frame the board in
            # the middle of a larger one and cut the middle out.
            frame = os.path.join(tmp, name + ".frame.html")
            wide, tall = max(w, 600), h + 200
            open(frame, "w").write(f'<!doctype html><body style="margin:0"><iframe src="{name}.html" width="{w}" height="{h}" style="border:0;display:block;position:absolute;left:{(wide - w) // 2}px;top:{(tall - h) // 2}px"></iframe>')
            shot = os.path.join(tmp, name + ".png")
            subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=1",
                            "--allow-file-access-from-files", f"--window-size={wide},{tall}", "--virtual-time-budget=6000",
                            f"--screenshot={shot}", "file://" + frame], check=True, capture_output=True, timeout=90)
            subprocess.run(["sips", "-c", str(h), str(w), shot, "--out", os.path.join(OUT, name + ".png")],
                           check=True, capture_output=True)
            print(name, w, h, flush=True)


if __name__ == "__main__":
    main()
