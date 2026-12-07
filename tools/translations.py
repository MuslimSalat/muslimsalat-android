#!/usr/bin/env python3
"""Writes app/src/main/res/values-*/strings.xml from the website's translations
(v5/internal/i18n/locales), only where a website string says what the app means.
Everything else falls back to English. Run again when the website's words change."""
import os, re, shutil, sys

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "app", "src", "main", "res")
LOCALES = os.path.join(HERE, "..", "..", "..", "v5", "internal", "i18n", "locales")

# Android's folder names where they differ from the website's language codes.
FOLDERS = {"id": "in", "ckb": "b+ckb", "pnb": "b+pnb"}

# app string: (website key, what {0}, {1}… become)
STRINGS = {
    **{f"prayer_{p}": (f"prayer.{p}", []) for p in ("fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha", "jumuah")},
    "suhoor": ("prayer.suhoor", []),
    "iftar": ("prayer.iftar", []),
    **{f"hijri_{n}": (f"hijri.{n}", []) for n in range(1, 13)},
    "hijri_date": ("date.hijri", ["%1$d", "%2$s", "%3$d"]),
    "asr_hanafi": ("asr.hanafi", []),
    "today": ("menu.today", []),
    "qibla": ("home.qibla", []),
    "action_qibla": ("home.qibla", []),
    "next_prayer": ("today.next", []),
    "widget_next": ("today.next", []),
    "next_in": ("w.in", ["%1$s"]),
    "at_time": ("w.at", ["%1$s"]),
    "facing_qibla": ("js.facing", []),
    "turn_right": ("js.right", ["%1$d"]),
    "turn_left": ("js.turnleft", ["%1$d"]),
    "hold_flat": ("js.flat", []),
    "compass_low_text": ("js.unsure", []),
    "degrees_from_north": ("home.north", ["%1$d"]),
    "km_to_makkah": ("og.km", ["%1$s"]),
    "qibla_from": ("qib.title", ["%1$s"]),
    "no_compass": ("qib.noscript", ["%1$d"]),
    "not_found_title": ("nf.titleq", ["%1$s"]),
    "language": ("lang.button", []),
    "search": ("search.btn", []),
    "city": ("acc.city", []),
    "search_city": ("nav.searchcity", []),
    "use_my_location": ("search.locate2", []),
    "finding_you": ("js.finding", []),
    "location": ("build.location", []),
    "light": ("build.light", []),
    "dark": ("build.dark", []),
    "done": ("home.done", []),
    "change": ("today.change", []),
    "credits": ("menu.credits", []),
    "share": ("today.share", []),
    "share_times_label": ("today.sharelabel", []),
    "share_calendar_label": ("city.sharecal", []),
    "share_day_text": ("seo.imgday", ["%1$s", "%2$s"]),
    "share_month_text": ("seo.imgcal", ["%1$s", "%2$s"]),
    "share_ramadan_text": ("seo.imgram", ["%1$s"]),
    "month": ("today.month", []),
    "widget_sample_at": ("w.at", ["3:55 pm"]),
}


def read(path):
    words = {}
    with open(path, encoding="utf-8") as f:
        for line in f:
            line = line.rstrip("\n")
            if line and not line.startswith("#") and "=" in line:
                key, value = line.split("=", 1)
                words[key.strip()] = value.strip()
    return words


def android(value, blanks):
    if re.search(r"\[.*\]", value):
        return None
    found = set(re.findall(r"\{(\d)\}", value))
    if found != {str(i) for i in range(len(blanks))}:
        return None
    if blanks:
        value = value.replace("%", "%%")
    for i, blank in enumerate(blanks):
        value = value.replace("{%d}" % i, blank)
    value = value.replace("\\", "\\\\").replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    value = value.replace("'", "\\'").replace('"', '\\"')
    if value[:1] in "@?":
        value = "\\" + value
    return value


def main():
    english = read(os.path.join(LOCALES, "en.txt"))
    missing = [k for k, _ in STRINGS.values() if k not in english]
    if missing:
        sys.exit(f"keys gone from en.txt: {missing}")
    done = 0
    for name in sorted(os.listdir(LOCALES)):
        code, ext = os.path.splitext(name)
        if ext != ".txt" or code == "en":
            continue
        words = read(os.path.join(LOCALES, name))
        lines = []
        for target, (key, blanks) in STRINGS.items():
            value = words.get(key)
            if not value or value == english[key]:
                continue
            value = android(value, blanks)
            if value:
                lines.append(f'    <string name="{target}">{value}</string>')
        folder = os.path.join(RES, "values-" + FOLDERS.get(code, code))
        os.makedirs(folder, exist_ok=True)
        with open(os.path.join(folder, "strings.xml"), "w", encoding="utf-8") as f:
            f.write('<?xml version="1.0" encoding="utf-8"?>\n')
            f.write("<!-- Written by tools/translations.py from the website's words. Do not edit here. -->\n")
            f.write("<resources>\n" + "\n".join(lines) + "\n</resources>\n")
        done += 1
        print(code, len(lines))
    print(done, "languages")


if __name__ == "__main__":
    main()
