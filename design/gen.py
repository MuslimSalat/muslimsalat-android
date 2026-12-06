"""Builds the design canvas artboards for the MuslimSalat Android app."""
import json, os

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "project")
os.makedirs(OUT, exist_ok=True)

ICON = "/_blob/1125258091085265d2dfbc460662b1cf"
BODY = "/_blob/33f14cf97e812dd716fe0f20a997ac0b"
THRONE = "/_blob/d177132b9f9f2c8e4f165d258f2a6ac3"
RETE = "/_blob/ae30c1508bf328e7070c4b1ef7b00eb9"
NEEDLE = "/_blob/041fb48ed2a5ce63a76058a33181cc82"
HUB = "/_blob/4ed912ec43e99c74db01999020b61aaa"
KAABA = "/_blob/e7d47509b6770523e45d9c92cd4bc9a5"

DARK = dict(bg="#10172E", card="#1A2342", card2="#232E55", line="#303B63", ink="#F3F1EA", muted="#B4BCD3", dim="#929BB8",
            gold="#E8B83A", goldt="#E8B83A", soft="#312C1F", goldline="#8A6E2C", ongold="#1A1400", ok="#9BD3AA", okbg="#173323", okline="#2C5A3A", nav="#141C38")
LIGHT = dict(bg="#FBFAF6", card="#FFFFFF", card2="#F4F1E8", line="#E7E2D6", ink="#1F1D18", muted="#5E5A50", dim="#6E695E",
             gold="#B8860B", goldt="#7A5A0C", soft="#FBF3DE", goldline="#E4C56E", ongold="#1F1D18", ok="#1E5A2B", okbg="#EAF4EC", okline="#B9DABF", nav="#F4F1E8")

SERIF = "font-family:Fraunces,Georgia,serif"
SANS = "font-family:Inter,Roboto,system-ui,sans-serif"
ARAB = "font-family:Amiri,serif"

ICONS = {
    "pin": '<path d="M12 21s-7-6.2-7-11.5a7 7 0 0114 0C19 14.8 12 21 12 21z"/><circle cx="12" cy="9.5" r="2.5"/>',
    "chev": '<path d="M9 6l6 6-6 6"/>',
    "down": '<path d="M6 9l6 6 6-6"/>',
    "back": '<path d="M15 6l-6 6 6 6"/>',
    "sound": '<path d="M4 10v4h4l5 4V6l-5 4z"/><path d="M16.5 8.5a5 5 0 010 7M19 6a8.5 8.5 0 010 12"/>',
    "chime": '<path d="M6 16V11a6 6 0 0112 0v5l1.5 2h-15z"/><path d="M10 21h4"/>',
    "vib": '<rect x="8" y="4" width="8" height="16" rx="2"/><path d="M4 8v8M20 8v8"/>',
    "silent": '<path d="M6 16V11a6 6 0 019.5-4.9M18 11v5l1.5 2H8M10 21h4M4 4l16 16"/>',
    "off": '<circle cx="12" cy="12" r="8"/><path d="M6.5 6.5l11 11"/>',
    "today": '<rect x="4" y="5" width="16" height="15" rx="3"/><path d="M4 10h16M9 3v4M15 3v4"/>',
    "compass": '<circle cx="12" cy="12" r="9"/><path d="M15.5 8.5l-2 5-5 2 2-5z"/>',
    "gear": '<path d="M4 7h10M18 7h2M4 17h2M10 17h10"/><circle cx="16" cy="7" r="2"/><circle cx="8" cy="17" r="2"/>',
    "search": '<circle cx="11" cy="11" r="6.5"/><path d="M16 16l4.5 4.5"/>',
    "check": '<path d="M5 12.5l4.5 4.5L19 7.5"/>',
    "warn": '<path d="M12 4l9 16H3z"/><path d="M12 10v4M12 17.5v.1"/>',
    "cloudoff": '<path d="M7 18h10a4 4 0 001-7.9A6 6 0 009 7M6.5 10.5A4 4 0 007 18M4 4l16 16"/>',
    "moon": '<path d="M19 14.5A8 8 0 119.500 5a6.5 6.500 0 009.500 9.500z"/>',
    "stop": '<rect x="7" y="7" width="10" height="10" rx="2" fill="currentColor"/>',
    "plus": '<path d="M12 5v14M5 12h14"/>',
    "alarm": '<circle cx="12" cy="13" r="7"/><path d="M12 10v3l2 2M5 5L3 7M19 5l2 2"/>',
    "lock": '<rect x="6" y="11" width="12" height="9" rx="2"/><path d="M9 11V8a3 3 0 016 0v3"/>',
    "key": '<rect x="3" y="7" width="18" height="11" rx="2"/><path d="M7 11h.1M11 11h.1M15 11h.1M8 14.500h8"/>',
}


def ic(n, size=22, color="currentColor"):
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 24 24" fill="none" stroke="{color}" stroke-width="1.8" '
            f'stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex:none;color:{color}">{ICONS[n]}</svg>')


def page(name, title, w, h, body, bg):
    html = f'''<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>{title}</title>
<script src="./support.js"></script>
</head>
<body>
<x-dc>
<helmet>
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Fraunces:wght@500;600&amp;family=Inter:wght@400;500;600;700&amp;family=Amiri:wght@700&amp;display=swap">
<style>body{{margin:0}} a{{color:#E8B83A}} a:hover{{color:#F6CE5E}} button{{font:inherit;cursor:pointer}}</style>
</helmet>
<div style="width:{w}px;height:{h}px;box-sizing:border-box;overflow:hidden;position:relative;display:flex;flex-direction:column;background:{bg};{SANS};font-size:15px;line-height:1.4">
{body}
</div>
</x-dc>
<script type="text/x-dc" data-dc-script data-props='{{"$preview":{{"width":{w},"height":{h}}}}}'>
class Component extends DCLogic {{
renderVals() {{ return {{}}; }}
}}
</script>
</body>
</html>
'''
    with open(os.path.join(OUT, name + ".dc.html"), "w") as f:
        f.write(html)


def col(inner, gap=12, style=""):
    return f'<div style="display:flex;flex-direction:column;gap:{gap}px;{style}">{inner}</div>'


def row(inner, gap=12, style=""):
    return f'<div style="display:flex;align-items:center;gap:{gap}px;{style}">{inner}</div>'


def txt(s, size=15, color="inherit", weight=400, style=""):
    return f'<div style="font-size:{size}px;color:{color};font-weight:{weight};{style}">{s}</div>'


def btn(label, t, kind="gold", icon=None, style="", aria=""):
    base = "display:inline-flex;align-items:center;justify-content:center;gap:8px;min-height:48px;padding:0 22px;border-radius:999px;font-size:15px;font-weight:600;"
    if kind == "gold":
        look = f"background:{t['gold']};color:{t['ongold']};border:1px solid {t['gold']};"
    elif kind == "line":
        look = f"background:transparent;color:{t['ink']};border:1px solid {t['line']};"
    else:
        look = f"background:transparent;color:{t['goldt']};border:0;padding:0 10px;"
    a = f' aria-label="{aria}"' if aria else ""
    return f'<button type="button"{a} style="{base}{look}{style}">{ic(icon, 20) if icon else ""}{label}</button>'


def card(inner, t, style="", pad=16):
    return f'<div style="background:{t["card"]};border:1px solid {t["line"]};border-radius:16px;padding:{pad}px;color:{t["ink"]};{style}">{inner}</div>'


def switch(on, t, label):
    track = t["gold"] if on else t["card2"]
    knob = t["ongold"] if on else t["muted"]
    x = 22 if on else 4
    return (f'<button type="button" role="switch" aria-checked="{"true" if on else "false"}" aria-label="{label}" style="flex:none;width:48px;height:30px;padding:0;border-radius:999px;border:1px solid {t["line"]};background:{track};position:relative">'
            f'<span style="position:absolute;top:4px;left:{x}px;width:20px;height:20px;border-radius:50%;background:{knob}"></span></button>')


def seg(options, sel, t, style=""):
    out = ""
    for i, o in enumerate(options):
        on = i == sel
        out += (f'<button type="button" style="flex:1 1 0;min-height:44px;padding:0 6px;border:0;border-radius:999px;font-size:14px;font-weight:{700 if on else 500};'
                f'background:{t["gold"] if on else "transparent"};color:{t["ongold"] if on else t["ink"]}">{o}</button>')
    return f'<div style="display:flex;gap:4px;padding:4px;border:1px solid {t["line"]};border-radius:999px;background:{t["card"]};{style}">{out}</div>'


def nav_bottom(sel, t):
    items = [("today", "Today"), ("compass", "Qibla"), ("gear", "Settings")]
    out = ""
    for i, (k, l) in enumerate(items):
        on = i == sel
        out += (f'<button type="button" style="flex:1 1 0;border:0;background:transparent;display:flex;flex-direction:column;align-items:center;gap:4px;padding:0;color:{t["ink"] if on else t["muted"]};font-size:12px;font-weight:{700 if on else 500}">'
                f'<span style="display:flex;align-items:center;justify-content:center;width:62px;height:30px;border-radius:999px;background:{t["soft"] if on else "transparent"}">{ic(k, 22, t["goldt"] if on else t["muted"])}</span>{l}</button>')
    return f'<div style="flex:none;margin-top:auto;height:80px;display:flex;align-items:center;background:{t["nav"]};border-top:1px solid {t["line"]}">{out}</div>'


def header(t, place="London", sub="Sun 6 December · 26 Jumada al-Akhirah 1448", extra="", times="Regent&#39;s Park Mosque (London Central Mosque)"):
    whose = txt("Times: " + times, 12, t["goldt"], 600) if times else ""
    sub = (f'<button type="button" aria-label="Whose times these are. Change calculation method" style="display:block;width:100%;min-height:44px;padding:2px 0;border:0;background:transparent;text-align:left;color:{t["muted"]}">'
           + txt(sub, 13, t["muted"]) + whose + "</button>")
    return col(
        row(f'<button type="button" aria-label="Change place" style="display:inline-flex;align-items:center;gap:8px;min-height:48px;padding:0 16px;border-radius:999px;border:1px solid {t["line"]};background:{t["card"]};color:{t["ink"]};font-size:17px;font-weight:600">{ic("pin", 20, t["goldt"])}{place}{ic("down", 18, t["muted"])}</button>'
            f'<div style="margin-left:auto;display:flex;align-items:center;gap:8px">{extra}<img src="{ICON}" alt="MuslimSalat" style="width:44px;height:44px;border-radius:12px"></div>')
        + sub, 8)


def prow(t, name, time, state="", mode="sound", note="", h=54):
    """state: past, now, next or ''."""
    fg, tf, bg, bd, w = t["ink"], t["ink"], "transparent", "transparent", 500
    if state == "past":
        fg = tf = t["dim"]
    if state == "now":
        fg = tf = t["goldt"]
        bg, bd, w = t["soft"], t["goldline"], 700
    tag = ""
    if state == "now":
        tag = f'<span style="font-size:11px;font-weight:700;letter-spacing:.06em;text-transform:uppercase;border:1px solid {t["goldline"]};border-radius:999px;padding:1px 8px">Now</span>'
    if state == "next":
        w = 700
        tag = f'<span style="font-size:11px;font-weight:700;letter-spacing:.06em;text-transform:uppercase;color:{t["muted"]};border:1px solid {t["line"]};border-radius:999px;padding:1px 8px">Next</span>'
    sub = f'<div style="font-size:12px;font-weight:400;color:{t["muted"] if state != "past" else t["dim"]}">{note}</div>' if note else ""
    modes = {"sound": "Adhan", "chime": "Chime", "vib": "Vibrate", "silent": "Silent", "off": "Off"}
    return (f'<div style="display:flex;align-items:center;gap:10px;min-height:{h}px;padding:0 12px;border-radius:12px;background:{bg};border:1px solid {bd};color:{fg}">'
            f'<div style="min-width:0"><div style="display:flex;align-items:center;gap:8px;font-size:17px;font-weight:{w}">{name}{tag}</div>{sub}</div>'
            f'<div style="margin-left:auto;font-size:18px;font-weight:{w};color:{tf};font-variant-numeric:tabular-nums;white-space:nowrap">{time}</div>'
            f'<button type="button" aria-label="{name} alert: {modes[mode]}" style="width:44px;height:44px;flex:none;border:0;background:transparent;padding:0;display:flex;align-items:center;justify-content:center">{ic(mode, 20, t["goldt"] if state == "now" else t["muted"])}</button></div>')


def day_list(t, h=54, mode_override=None):
    m = mode_override or {}
    r = prow(t, "Fajr", "6:05 am", "past", "sound", h=h)
    r += prow(t, "Sunrise", "7:47 am", "past", "off", h=h)
    r += prow(t, "Dhuhr", "11:57 am", "past", "sound", h=h)
    r += prow(t, "Asr", "1:37 pm", "now", "chime", h=h)
    r += prow(t, "Maghrib", "3:55 pm", "next", m.get("maghrib", "sound"), h=h)
    r += prow(t, "Isha", "5:33 pm", "", "sound", h=h)
    return card(col(r, 2), t, pad=6)


def arch(color, w, h, style=""):
    return (f'<svg width="{w}" height="{h}" viewBox="0 0 200 200" aria-hidden="true" style="{style}" fill="none" stroke="{color}" stroke-width="1.2">'
            '<path d="M20 200V108C20 62 70 52 100 14c30 38 80 48 80 94v92"/><path d="M36 200V112c0-36 40-48 64-76 24 28 64 40 64 76v88"/></svg>')


def hero(t, label, name, when, count, foot_l, foot_r, pct, big=62):
    return (f'<div style="position:relative;overflow:hidden;background:{t["card"]};border:1px solid {t["goldline"]};border-radius:16px;padding:18px 20px;color:{t["ink"]}">'
            + arch(t["goldline"], 170, 170, "position:absolute;right:-18px;bottom:-26px;opacity:.55")
            + f'<div style="position:relative"><div style="font-size:12px;font-weight:700;letter-spacing:.08em;text-transform:uppercase;color:{t["muted"]}">{label}</div>'
            f'<div style="display:flex;align-items:baseline;gap:12px;flex-wrap:wrap"><div style="{SERIF};font-size:32px;font-weight:600">{name}</div><div style="font-size:18px;color:{t["muted"]}">{when}</div></div>'
            f'<div role="timer" style="{SERIF};font-size:{big}px;line-height:1.15;font-weight:600;color:{t["goldt"]};font-variant-numeric:tabular-nums">{count}</div>'
            f'<div style="height:6px;border-radius:999px;background:{t["line"]};margin:8px 0 6px"><div style="width:{pct}%;height:6px;border-radius:999px;background:{t["gold"]}"></div></div>'
            f'<div style="display:flex;justify-content:space-between;font-size:12px;color:{t["muted"]}"><span>{foot_l}</span><span>{foot_r}</span></div></div></div>')


def phone(name, title, t, inner, nav=None, pad="40px 16px 0", gap=14):
    body = f'<div style="display:flex;flex-direction:column;gap:{gap}px;padding:{pad};color:{t["ink"]};flex:1 1 auto;min-height:0">{inner}</div>'
    if nav is not None:
        body += nav_bottom(nav, t)
    page(name, title, 412, 892, body, t["bg"])


def banner(t, icon, title, text, action=None, tone="gold"):
    bg, bd, fg = (t["soft"], t["goldline"], t["goldt"]) if tone == "gold" else (t["okbg"], t["okline"], t["ok"])
    a = f'<div style="margin-top:6px">{btn(action, t, "gold", style="min-height:44px;padding:0 18px;font-size:14px")}</div>' if action else ""
    return (f'<div role="status" style="display:flex;gap:12px;align-items:flex-start;background:{bg};border:1px solid {bd};border-radius:16px;padding:12px 14px">'
            f'{ic(icon, 22, fg)}<div style="min-width:0"><div style="font-weight:700;color:{fg};font-size:14px">{title}</div><div style="font-size:13px;color:{t["ink"]}">{text}</div>{a}</div></div>')


def topbar(t, title, back=True):
    if not title:
        return row(f'<button type="button" aria-label="Back" style="width:48px;height:48px;border:0;background:transparent;padding:0;display:flex;align-items:center;justify-content:center;margin-left:-10px">{ic("back", 24, t["ink"])}</button>', 4, "min-height:48px")
    b = f'<button type="button" aria-label="Back" style="width:48px;height:48px;border:0;background:transparent;padding:0;display:flex;align-items:center;justify-content:center;margin-left:-10px">{ic("back", 24, t["ink"])}</button>' if back else ""
    return row(b + f'<h1 style="margin:0;{SERIF};font-size:26px;font-weight:600">{title}</h1>', 4, "min-height:48px")


def line_item(t, title, sub="", right="", icon=None, h=60, last=False):
    i = ic(icon, 22, t["goldt"]) if icon else ""
    r = right if right else ic("chev", 18, t["muted"])
    s = f'<div style="font-size:13px;color:{t["muted"]}">{sub}</div>' if sub else ""
    border = "" if last else f"border-bottom:1px solid {t['line']};"
    return (f'<div style="display:flex;align-items:center;gap:14px;min-height:{h}px;padding:4px 14px;{border}">{i}'
            f'<div style="min-width:0;flex:1 1 auto"><div style="font-size:15px;font-weight:600">{title}</div>{s}</div>{r}</div>')


def label(t, s):
    return txt(s, 12, t["goldt"], 700, "letter-spacing:.08em;text-transform:uppercase;padding:0 4px")


def dial(size, heading, bearing, glow=False, marker=True):
    """The website's astrolabe finder: body turns against the heading, needle and Kaaba sit at bearing-heading."""
    rel = bearing - heading
    halo = "0 0 70px 30px rgba(255,208,100,.55)" if glow else "0 0 56px 8px rgba(120,150,255,.18)"
    def layer(src, deg=0):
        return f'<img src="{src}" alt="" style="position:absolute;left:0;top:0;width:{size}px;height:{size}px;transform:rotate({deg}deg)">'
    return (f'<div role="img" aria-label="Qibla dial, needle pointing to the Kaaba" style="position:relative;width:{size}px;height:{size}px;flex:none">'
            f'<div style="position:absolute;left:7%;top:7%;width:86%;height:86%;border-radius:50%;box-shadow:{halo}"></div>'
            + layer(THRONE) + layer(BODY, -heading) + layer(RETE, -heading) + layer(KAABA, rel) + layer(NEEDLE, rel) + layer(HUB)
            + '</div>')


def mark():
    return '<div aria-hidden="true" style="width:0;height:0;border-left:11px solid transparent;border-right:11px solid transparent;border-top:16px solid #F6D37E;margin:0 auto"></div>'


# ---------------------------------------------------------------- first run
def dots(t, n):
    return row("".join(f'<span style="width:{26 if i == n else 8}px;height:8px;border-radius:999px;background:{t["gold"] if i == n else t["line"]}"></span>' for i in range(3)), 6, "justify-content:center") + txt(f"Step {n+1} of 3", 12, t["muted"], 500, "text-align:center")


t = DARK
phone("First1Welcome", "First run: welcome", t,
      f'<div style="flex:1 1 auto;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:18px;text-align:center">'
      f'<img src="{ICON}" alt="MuslimSalat" style="width:168px;height:168px;border-radius:40px">'
      f'<h1 style="margin:0;{SERIF};font-size:38px;font-weight:600">Muslim<span style="color:{t["gold"]}">Salat</span></h1>'
      + txt("The adhan on time, today&#39;s prayer times and the Qibla. It works quietly in the background, even offline.", 16, t["muted"], 400, "max-width:300px")
      + txt("No account. No ads. No tracking.", 14, t["goldt"], 600) + '</div>'
      + col(dots(t, 0) + btn("Get started", t, style="width:100%;min-height:54px"), 10, "padding-bottom:28px"))

phone("First2Location", "First run: location", t,
      col(f'<h1 style="margin:0;{SERIF};font-size:32px;font-weight:600">Where are you?</h1>' + txt("So we can use your local mosque&#39;s timetable, where we know it.", 16, t["muted"]), 8, "padding-top:24px")
      + f'<div style="display:flex;justify-content:center;padding:26px 0">{arch(t["gold"], 220, 220)}</div>'
      + card(row(ic("pin", 26, t["goldt"]) + col(txt("Use my location", 16, t["ink"], 700) + txt("Approximate location is enough. It is read when you open the app, never tracked in the background.", 13, t["muted"]), 2)), t)
      + '<div style="flex:1 1 auto"></div>'
      + col(btn("Use my location", t, icon="pin", style="width:100%;min-height:54px") + btn("Search for a city", t, "line", "search", "width:100%;min-height:54px") + dots(t, 1), 12, "padding-bottom:28px"))


def perm(t, icon, title, text, state):
    if state == "done":
        r = row(ic("check", 18, t["ok"]) + txt("Allowed", 13, t["ok"], 700), 4)
    else:
        r = btn(state, t, "gold", style="min-height:44px;padding:0 16px;font-size:14px")
    return card(row(ic(icon, 24, t["goldt"]) + col(txt(title, 15, t["ink"], 700) + txt(text, 12, t["muted"]), 2, "flex:1 1 auto;min-width:0") + r, 12), t, pad=12)


phone("First3Alerts", "First run: alerts and permissions", t,
      col(f'<h1 style="margin:0;{SERIF};font-size:32px;font-weight:600">How should we call you?</h1>' + txt("Applies to all five prayers. You can change each one later.", 15, t["muted"]), 8, "padding-top:16px")
      + seg(["Adhan", "Chime", "Vibrate"], 0, t)
      + btn("Hear a sample", t, "line", "sound", "align-self:center")
      + label(t, "So it arrives on time")
      + perm(t, "chime", "Notifications", "Shows the prayer alert and the Stop button.", "done")
      + perm(t, "alarm", "Alarms &amp; reminders", "Lets the adhan start at the exact minute. Opens a system switch.", "Allow")
      + perm(t, "lock", "Full screen on lock screen", "Optional. Shows a large Stop button when the phone is locked.", "Allow")
      + '<div style="flex:1 1 auto"></div>'
      + col(btn("Continue", t, style="width:100%;min-height:54px") + dots(t, 2), 10, "padding-bottom:28px"))

phone("First4Done", "First run: ready", t,
      col(f'<h1 style="margin:0;{SERIF};font-size:34px;font-weight:600">You&#39;re set</h1>' + txt("Your next adhan is Maghrib at 3:55 pm.", 16, t["muted"]), 8, "padding-top:36px")
      + hero(t, "Next prayer", "Maghrib", "3:55 pm", "1:13:48", "Asr 1:37 pm", "Maghrib 3:55 pm", 46)
      + card(line_item(t, "Place", "London, UK", btn("Change", t, "text"), "pin")
             + line_item(t, "Calculation method", "Automatic: my local mosque<br>Times: Regent&#39;s Park Mosque (London Central Mosque)", btn("Change", t, "text"), "today")
             + line_item(t, "Asr", "Automatic: as my local mosque", btn("Change", t, "text"), "moon")
             + line_item(t, "Alerts", "Adhan for all five prayers", btn("Change", t, "text"), "sound", last=True), t, pad=0)
      + '<div style="flex:1 1 auto"></div>'
      + col(btn("Done", t, style="width:100%;min-height:54px"), 10, "padding-bottom:36px"))


# ---------------------------------------------------------------- today
def home(name, title, t):
    phone(name, title, t, header(t) + hero(t, "Next prayer", "Maghrib", "3:55 pm", "1:13:48", "Asr 1:37 pm", "Maghrib 3:55 pm", 46) + day_list(t, 60), 0)


home("Main", "Today (dark)", DARK)
home("TodayLight", "Today (light)", LIGHT)

t = DARK
rm = (prow(t, "Suhoor reminder", "4:53 am", "past", "chime", h=42)
      + prow(t, "Imsak", "5:23 am", "past", "chime", "Stop eating soon", h=46)
      + prow(t, "Fajr", "5:33 am", "past", "sound", "Fajr ends suhoor", h=46)
      + prow(t, "Sunrise", "6:48 am", "past", "off", h=42)
      + prow(t, "Jumu&#39;ah", "12:36 pm", "past", "sound", h=42)
      + prow(t, "Asr", "3:50 pm", "now", "sound", h=46)
      + prow(t, "Iftar — Maghrib", "6:18 pm", "next", "sound", h=46)
      + prow(t, "Isha", "7:33 pm", "", "sound", h=42))
ramban = row(ic("moon", 20, t["goldt"]) + txt("Ramadan 12", 15, t["goldt"], 700) + txt("Fast: 5:33 am to 6:18 pm", 12, t["muted"], 400, "margin-left:auto"), 8,
             f"background:{t['soft']};border:1px solid {t['goldline']};border-radius:12px;padding:10px 14px")
phone("Ramadan", "Today in Ramadan", t, header(t, "Dubai", "Fri 19 February · 12 Ramadan 1448", times="IACAD Dubai") + ramban
      + hero(t, "Next", "Iftar", "6:18 pm", "1:47:52", "Asr 3:50 pm", "Maghrib 6:18 pm", 27, 54) + card(col(rm, 1), t, pad=5), 0, gap=10)

# offline and permissions off
phone("StateOffline", "Offline, using saved times", t, header(t)
      + banner(t, "cloudoff", "Offline", "Using times saved on 1 December, good until 31 January. Alerts still work.", tone="ok")
      + hero(t, "Next prayer", "Maghrib", "3:55 pm", "1:13:48", "Asr 1:37 pm", "Maghrib 3:55 pm", 46, 56) + day_list(t, 50), 0, gap=12)

phone("StatePermissions", "Alarm permission off", t, header(t)
      + banner(t, "warn", "The adhan may be late", "Alarms &amp; reminders is off. Until you allow it, you get a notification with a short takbir, possibly some minutes late.", "Allow exact alarms")
      + hero(t, "Next prayer", "Maghrib", "3:55 pm", "1:13:48", "Asr 1:37 pm", "Maghrib 3:55 pm", 46, 48) + day_list(t, 44), 0, gap=10)

phone("StateError", "No times yet", t, header(t, "London", "Sun 6 December", times="")
      + '<div style="flex:1 1 auto;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:16px;text-align:center;padding:0 20px">'
      + ic("cloudoff", 64, t["goldt"]) + f'<h1 style="margin:0;{SERIF};font-size:28px;font-weight:600">Can&#39;t get prayer times yet</h1>'
      + txt("Connect to the internet once. After that, times and alerts work offline.", 15, t["muted"])
      + btn("Try again", t) + btn("Choose another place", t, "text") + '</div>', 0)

sk = "".join(f'<div style="height:44px;border-radius:10px;background:{t["card2"]};opacity:{0.9 - i * 0.09}"></div>' for i in range(6))
phone("StateLoading", "Loading", t, header(t, "London", "Getting times…", times="")
      + card(col(f'<div style="height:14px;width:35%;border-radius:6px;background:{t["card2"]}"></div><div style="height:60px;width:70%;border-radius:10px;background:{t["card2"]}"></div><div style="height:6px;border-radius:6px;background:{t["card2"]}"></div>', 14), t, pad=20)
      + card(col(sk, 10), t, pad=10), 0)

# ---------------------------------------------------------------- adhan
def adhan_screen(name, title, t, kicker, prayer, when, arabic, note):
    body = (f'<div style="flex:1 1 auto;display:flex;flex-direction:column;align-items:center;text-align:center;color:{t["ink"]};padding:56px 24px 40px;gap:10px;position:relative">'
            + arch(t["goldline"], 380, 380, "position:absolute;left:16px;top:96px;opacity:.8")
            + txt(kicker, 13, t["muted"], 700, "letter-spacing:.1em;text-transform:uppercase")
            + f'<div style="height:150px"></div><div lang="ar" dir="rtl" style="{ARAB};font-size:46px;color:{t["gold"]};line-height:1.5">{arabic}</div>'
            + f'<h1 style="margin:0;{SERIF};font-size:44px;font-weight:600">{prayer}</h1>'
            + txt(when, 18, t["muted"])
            + txt(note, 14, t["goldt"], 600)
            + '<div style="flex:1 1 auto"></div>'
            + f'<button type="button" aria-label="Stop the adhan" style="width:128px;height:128px;border-radius:50%;border:0;background:{t["gold"]};color:{t["ongold"]};display:flex;flex-direction:column;align-items:center;justify-content:center;gap:4px;font-size:17px;font-weight:700">{ic("stop", 34, t["ongold"])}Stop</button>'
            + txt("Tap anywhere or press a volume key to stop", 13, t["muted"], 500, "padding-top:8px")
            + f'<div style="width:100%;height:4px;border-radius:4px;background:{t["line"]};margin-top:14px"><div style="width:20%;height:4px;border-radius:4px;background:{t["gold"]}"></div></div>'
            + row(txt("0:42", 12, t["muted"]) + txt("3:33", 12, t["muted"], 400, "margin-left:auto"), 0, "width:100%")
            + '</div>')
    page(name, title, 412, 892, body, "#0A0F22")


adhan_screen("AdhanFull", "Adhan playing over the lock screen", DARK, "Adhan · London", "Maghrib", "3:55 pm", "اللهُ أَكْبَرُ", "Qibla 119° from north")
adhan_screen("AdhanIftar", "Iftar adhan in Ramadan", DARK, "Ramadan 12 · Dubai", "Iftar — Maghrib", "6:18 pm", "حَيَّ عَلَى الصَّلَاة", "One alert only: Iftar is the Maghrib adhan")


def note(t, title, text, actions=(), meta="now", extra="", icon_color=None, border=None):
    a = "".join(f'<button type="button" style="min-height:44px;padding:0 14px;border:0;border-radius:999px;background:{t["card2"]};color:{t["goldt"]};font-size:13px;font-weight:700">{x}</button>' for x in actions)
    a = row(a, 8, "margin-top:8px") if actions else ""
    return (f'<div style="background:{t["card"]};border:1px solid {border or t["line"]};border-radius:20px;padding:12px 16px;color:{t["ink"]}">'
            f'<div style="display:flex;align-items:center;gap:8px;font-size:12px;color:{t["muted"]}"><img src="{ICON}" alt="" style="width:18px;height:18px;border-radius:5px">MuslimSalat · {meta}</div>'
            f'<div style="font-size:15px;font-weight:700;margin-top:4px">{title}</div><div style="font-size:13px;color:{t["muted"]}">{text}</div>{extra}{a}</div>')


prog = f'<div style="height:5px;border-radius:5px;background:{t["line"]};margin-top:8px"><div style="width:46%;height:5px;border-radius:5px;background:{t["gold"]}"></div></div>'
notes1 = (txt("Notification shade", 14, "#C9CCD6", 600, "padding:0 4px")
          + note(t, "Maghrib · 3:55 pm", "Adhan playing in London", ("Stop", "Qibla"), border=t["goldline"])
          + note(t, "Maghrib in 1:13:48", "Asr now · then Isha 5:33 pm", (), "ongoing, optional", prog)
          + note(t, "Maghrib in 15 minutes", "Pre-prayer reminder (off unless you turn it on)", (), "3:40 pm")
          + note(t, "Isha · 5:33 pm", "Adhan not played: Do Not Disturb is on", ("Play now",), "silent")
          + note(t, "Dhuhr · 11:57 am", "Short takbir only. Tap to hear the full adhan.", ("Play adhan", "Allow exact alarms"), "without alarm permission")
          + note(t, "Your time zone changed", "Open to update your place and times.", ("Update",), "after travel"))
page("Notifications", "Notifications: adhan, countdown, reminder, fallbacks", 412, 1000, col(notes1, 10, "padding:28px 12px"), "#05070F")

notes2 = (txt("Ramadan notifications", 14, "#C9CCD6", 600, "padding:0 4px")
          + note(t, "Suhoor · 30 minutes left", "Imsak 5:23 am · Fajr 5:33 am", ("Dismiss",), "chime, 4:53 am")
          + note(t, "Imsak — stop eating soon", "Fajr ends suhoor at 5:33 am", (), "chime or vibrate, 5:23 am")
          + note(t, "Fajr · 5:33 am", "Adhan playing · suhoor has ended", ("Stop",), "adhan", border=t["goldline"])
          + note(t, "Iftar — Maghrib · 6:18 pm", "Adhan playing in Dubai", ("Stop",), "adhan, once", border=t["goldline"])
          + txt("Android notification categories", 14, "#C9CCD6", 600, "padding:14px 4px 0")
          + card("".join(line_item(t, a, b, switch(True, t, a), h=52, last=(i == 6)) for i, (a, b) in enumerate([
              ("Adhan", "Prayer time with the adhan"), ("Chime", "Prayer time with a short ring"), ("Vibrate", "Vibration only"),
              ("Silent notices", "Sunrise and silent prayers"), ("Reminders", "Before a prayer"), ("Ramadan", "Suhoor and Imsak"), ("Ongoing countdown", "Quiet, optional")])), t, pad=0))
page("NotificationsRamadan", "Ramadan notifications and categories", 412, 1100, col(notes2, 10, "padding:28px 12px"), "#05070F")


# ---------------------------------------------------------------- qibla
def qibla_phone(name, title, heading, status, hint, glow=False, extra="", foot="119° from true north · 4,794 km to Makkah"):
    t = DARK
    inner = (topbar(t, "Qibla", False) + txt("London · true north, magnetic declination corrected", 13, t["muted"])
             + extra + '<div style="flex:1 1 auto;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:8px">'
             + mark() + dial(366, heading, 119, glow) + '</div>'
             + f'<div aria-live="polite" style="text-align:center;{SERIF};font-size:30px;font-weight:600;color:{t["goldt"] if glow else t["ink"]}">{status}</div>'
             + txt(hint, 14, t["muted"], 400, "text-align:center")
             + txt(foot, 13, t["muted"], 600, "text-align:center;padding-bottom:12px"))
    phone(name, title, t, inner, 1, gap=10)


qibla_phone("Qibla", "Qibla: turn right", 82, "Turn right 37°", "Hold the phone flat, away from metal.")
qibla_phone("QiblaFacing", "Qibla: facing", 119, "You are facing the Qibla", "A short vibration confirms it.", True)
qibla_phone("QiblaCalibrate", "Qibla: low accuracy", 96, "Turn right 23°", "The reading may be off.",
            extra=banner(DARK, "warn", "Compass accuracy is low", "Move the phone in a figure of eight a few times."))


# ---------------------------------------------------------------- location
def field(t, value, focus=True):
    return (f'<div style="display:flex;gap:10px;align-items:center;min-height:54px;padding:0 6px 0 16px;border-radius:999px;border:2px solid {t["gold"] if focus else t["line"]};background:{t["card"]}">{ic("search", 20, t["muted"])}'
            f'<input aria-label="City" value="{value}" style="flex:1 1 auto;min-width:0;border:0;outline:0;background:transparent;color:{t["ink"]};font:inherit;font-size:16px">'
            f'{btn("Search", t, style="min-height:42px;padding:0 16px;font-size:14px")}</div>')


t = DARK
result = card(col(txt("Found", 12, t["goldt"], 700, "letter-spacing:.08em;text-transform:uppercase")
                  + txt("Manchester", 24, t["ink"], 600, SERIF) + txt("Greater Manchester, UK", 14, t["muted"]) + txt("Times: Manchester Central Mosque", 13, t["goldt"], 600)
                  + txt("Today: Fajr 6:00 am · Maghrib 3:51 pm", 13, t["muted"])
                  + row(btn("Use this place", t) + btn("Save", t, "line", "plus"), 10, "margin-top:8px"), 4), t, f"border-color:{t['goldline']}")
saved = card(line_item(t, "London", "England, UK · in use", ic("check", 20, t["ok"]), "pin") + line_item(t, "Makkah", "Saudi Arabia", icon="pin") + line_item(t, "Kuala Lumpur", "Malaysia", icon="pin", last=True), t, pad=0)
phone("Search", "Search a city: confirm", t, topbar(t, "Location") + field(t, "Manchester") + result
      + card(line_item(t, "Automatic", "Use the device location", switch(False, t, "Automatic location"), "pin", last=True), t, pad=0)
      + label(t, "Saved places") + saved, None)

phone("SearchNotFound", "Search: not found, location off", t, topbar(t, "Location")
      + banner(t, "pin", "Location is off", "No problem: search for your city instead.")
      + field(t, "Lndn")
      + card(col(txt("We couldn&#39;t find &#8220;Lndn&#8221;", 17, t["ink"], 700) + txt("Check the spelling, or try a nearby larger city. Adding the country helps: &#8220;London Ontario&#8221;.", 14, t["muted"]), 6), t)
      + label(t, "Saved places") + card(line_item(t, "London", "England, UK · in use", ic("check", 20, t["ok"]), "pin", last=True), t, pad=0), None)

# ---------------------------------------------------------------- settings
settings_rows = (label(t, "Prayer times")
                 + card(line_item(t, "Location", "London · automatic", icon="pin") + line_item(t, "Calculation method", "Automatic: my local mosque<br>Times: Regent&#39;s Park Mosque (London Central Mosque)", icon="today")
                        + f'<div style="padding:12px 14px">{txt("Asr", 15, t["ink"], 600)}{seg(["Automatic", "Standard", "Hanafi"], 0, t, "margin-top:8px")}{txt("Automatic: as my local mosque. Standard: Shafi&#39;i, Maliki, Hanbali.", 12, t["muted"], 400, "padding-top:6px")}</div>', t, pad=0)
                 + label(t, "Alerts and Ramadan")
                 + card(line_item(t, "Alerts", "Adhan 4 · Chime 1 · Sunrise off", icon="sound") + line_item(t, "Ramadan", "Suhoor 30 min before Imsak", icon="moon", last=True), t, pad=0)
                 + label(t, "App")
                 + card(line_item(t, "Display", "12-hour · System theme", icon="gear", h=52) + line_item(t, "Widgets and countdown", "Home screen, ongoing notification", icon="today", h=52)
                        + line_item(t, "Language", "Follow system (English)", icon="compass", h=52) + line_item(t, "About and privacy", "", icon="lock", last=True, h=52), t, pad=0))
phone("Settings", "Settings", t, topbar(t, "Settings", False) + settings_rows, 2, gap=8, pad="30px 16px 0")


def method(t, name, sub, on=False, last=False):
    radio = f'<span style="width:22px;height:22px;flex:none;border-radius:50%;border:2px solid {t["gold"] if on else t["muted"]};box-shadow:{"inset 0 0 0 4px " + t["card"] if on else "none"};background:{t["gold"] if on else "transparent"}"></span>'
    border = "" if last else f"border-bottom:1px solid {t['line']};"
    return f'<div style="display:flex;gap:14px;align-items:center;min-height:62px;padding:4px 14px;{border}">{radio}<div style="min-width:0">{txt(name, 15, t["ink"], 600)}{txt(sub, 12, t["muted"])}</div></div>'


phone("Method", "Calculation method", t, topbar(t, "Calculation method")
      + card(method(t, "Automatic: my local mosque", "Recommended. Now: Regent&#39;s Park Mosque (London Central Mosque)", True, True), t, f"border-color:{t['goldline']}", 0)
      + f'<div style="display:flex;gap:10px;align-items:center;min-height:50px;padding:0 16px;border-radius:999px;border:1px solid {t["line"]};background:{t["card"]}">{ic("search", 20, t["muted"])}<input aria-label="Filter methods" placeholder="Filter methods" style="flex:1 1 auto;min-width:0;border:0;background:transparent;color:{t["ink"]};font:inherit"></div>'
      + card("".join(method(t, a, b, last=(i == 6)) for i, (a, b) in enumerate([
          ("ADAMS Center, Sterling VA", "Fajr 15.2° · Isha 15° · verified"), ("All Ceylon Jamiyyathul Ulama", "Fajr 20.1° · Isha 18.8° · verified"),
          ("Egyptian General Authority", "From the methods list"), ("IACAD Dubai", "From the methods list"), ("JAKIM Malaysia", "From the methods list"),
          ("Muslim World League", "From the methods list"), ("Umm al-Qura, Makkah", "From the methods list")])), t, pad=0), None, gap=12, pad="30px 16px 0")

phone("MethodChosen", "Method chosen by the user", t, topbar(t, "Calculation method")
      + banner(t, "warn", "Replaces your local mosque&#39;s timetable", "You chose Muslim World League. Regent&#39;s Park Mosque times are no longer used, wherever you travel.", "Back to Automatic")
      + card(method(t, "Automatic: my local mosque", "Recommended", False, True), t, pad=0)
      + card("".join(method(t, a, b, on=(a == "Muslim World League"), last=(i == 3)) for i, (a, b) in enumerate([
          ("IACAD Dubai", "From the methods list"), ("JAKIM Malaysia", "From the methods list"), ("Muslim World League", "In use"), ("Umm al-Qura, Makkah", "From the methods list")])), t, pad=0), None, gap=12, pad="30px 16px 0")

phone("LocationTravel", "Location: follow me when travelling", t, topbar(t, "Location")
      + card(line_item(t, "Automatic", "London · checked each time you open the app", switch(True, t, "Automatic location"), "pin", last=True), t, pad=0)
      + card(line_item(t, "Follow me when travelling", "Optional, off by default. Switches to the new place&#39;s mosque even if you don&#39;t open the app.", switch(False, t, "Follow me when travelling"), "compass", h=84, last=True), t, f"border-color:{t['goldline']}", 0)
      + card(txt("Before you switch it on", 15, t["ink"], 700) + txt("Android will ask for location &#8220;Allow all the time&#8221;. MuslimSalat would read your approximate location in the background, only to notice a move of more than about 5 km, and send it to muslimsalat.com only to get times.", 13, t["muted"], 400, "padding-top:4px") + row(btn("Continue", t) + btn("Not now", t, "text"), 10, "margin-top:10px"), t)
      + card(line_item(t, "Times", "Regent&#39;s Park Mosque (London Central Mosque)", icon="today", last=True), t, pad=0), None, gap=12, pad="30px 16px 0")


def mode_chip(t, m):
    names = {"sound": "Adhan", "chime": "Chime", "vib": "Vibrate", "silent": "Silent", "off": "Off"}
    return f'<button type="button" style="display:inline-flex;align-items:center;gap:6px;min-height:40px;padding:0 10px 0 12px;border-radius:999px;border:1px solid {t["line"]};background:{t["card2"]};color:{t["ink"]};font-size:13px;font-weight:600">{ic(m, 16, t["goldt"])}{names[m]}{ic("down", 14, t["muted"])}</button>'


def slider(t, pct, name):
    return (f'<div role="slider" aria-label="{name}" aria-valuenow="{pct}" tabindex="0" style="position:relative;height:30px"><div style="position:absolute;top:12px;left:0;right:0;height:6px;border-radius:6px;background:{t["line"]}"></div>'
            f'<div style="position:absolute;top:12px;left:0;width:{pct}%;height:6px;border-radius:6px;background:{t["gold"]}"></div><div style="position:absolute;top:4px;left:calc({pct}% - 11px);width:22px;height:22px;border-radius:50%;background:{t["gold"]}"></div></div>')


prayers = [("Fajr", "sound"), ("Sunrise", "off"), ("Dhuhr", "sound"), ("Asr", "chime"), ("Maghrib", "sound"), ("Isha", "sound")]
phone("Alerts", "Alerts settings", t, topbar(t, "Alerts")
      + card(line_item(t, "Set all prayers", "Five prayers at once", mode_chip(t, "sound"), h=54)
             + "".join(line_item(t, p, "No adhan: off or a silent notice" if p == "Sunrise" else "", mode_chip(t, m), h=50, last=(p == "Isha")) for p, m in prayers), t, pad=0)
      + card(txt("Reminder before each prayer", 14, t["ink"], 600) + seg(["Off", "5", "10", "15", "20", "30"], 0, t, "margin-top:8px")
             + txt("Adhan volume", 14, t["ink"], 600, "margin-top:10px") + slider(t, 70, "Adhan volume"), t, pad=12)
      + card(line_item(t, "Play in silent and Do Not Disturb", "Off: the phone&#39;s quiet modes are honoured", switch(False, t, "Break through quiet modes"), h=56)
             + line_item(t, "Alert health", "All permissions allowed", ic("check", 20, t["ok"]), h=52)
             + line_item(t, "Test the adhan", "Rings in 10 seconds", h=52, last=True), t, pad=0), None, gap=8, pad="26px 14px 0")

opts = [("sound", "Adhan", "Full adhan, 3 min 33 s, with Stop", True), ("chime", "Chime", "A short ring", False), ("vib", "Vibrate only", "No sound", False), ("silent", "Silent notification", "Appears quietly", False), ("off", "Off", "Nothing for this prayer", False)]
sheet = "".join(f'<div style="display:flex;gap:14px;align-items:center;min-height:62px;padding:0 14px;border-radius:14px;background:{t["soft"] if on else "transparent"}">{ic(i, 22, t["goldt"])}<div style="flex:1 1 auto">{txt(a, 15, t["ink"], 700)}{txt(b, 12, t["muted"])}</div>{ic("check", 20, t["goldt"]) if on else ""}</div>' for i, a, b, on in opts)
page("AlertSheet", "Alert mode for one prayer", 412, 892,
     f'<div style="flex:1 1 auto;background:#070B18"></div><div style="background:{t["card"]};border-radius:28px 28px 0 0;border-top:1px solid {t["line"]};padding:12px 14px 28px;color:{t["ink"]}"><div style="width:40px;height:4px;border-radius:4px;background:{t["muted"]};margin:0 auto 12px"></div><h1 style="margin:0 6px 10px;{SERIF};font-size:24px">Maghrib alert</h1>{sheet}{row(btn("Preview", t, "line", "sound") + btn("Done", t, style="margin-left:auto"), 10, "padding:12px 6px 0")}</div>', t["bg"])

phone("RamadanSettings", "Ramadan settings", t, topbar(t, "Ramadan")
      + banner(t, "moon", "Turns on by itself", "Suhoor, Imsak and Iftar appear when the Hijri month is Ramadan.")
      + card(txt("Suhoor reminder, before Imsak", 15, t["ink"], 600) + seg(["Off", "15", "30", "45", "60"], 2, t, "margin-top:10px") + txt("A chime, never an adhan.", 12, t["muted"], 400, "padding-top:8px"), t)
      + card(line_item(t, "Imsak alert", "&#8220;Stop eating soon&#8221;. Fajr ends suhoor.", switch(True, t, "Imsak alert"))
             + f'<div style="padding:10px 14px">{seg(["Chime", "Vibrate"], 0, t)}{txt("Where local practice has no separate Imsak, it equals Fajr and only the Fajr alert sounds.", 12, t["muted"], 400, "padding-top:8px")}</div>', t, pad=0)
      + card(line_item(t, "Iftar", "The Maghrib adhan, labelled Iftar. Never two alerts.", ic("check", 20, t["ok"]), last=True), t, pad=0)
      + card(row(col(txt("Hijri date adjustment", 15, t["ink"], 600) + txt("Match your local moon sighting", 12, t["muted"]), 2, "flex:1 1 auto")
                 + btn("&#8722;", t, "line", style="width:48px;padding:0;font-size:22px", aria="One day earlier") + txt("0", 22, t["ink"], 700, "min-width:20px;text-align:center") + btn("+", t, "line", style="width:48px;padding:0;font-size:22px", aria="One day later"), 10), t, pad=14), None)

phone("DisplaySettings", "Display, widgets, general", t, topbar(t, "Display and general")
      + card(txt("Time format", 15, t["ink"], 600) + seg(["System", "12-hour", "24-hour"], 0, t, "margin-top:8px") + txt("Theme", 15, t["ink"], 600, "margin-top:12px") + seg(["System", "Light", "Dark"], 0, t, "margin-top:8px"), t, pad=14)
      + card(line_item(t, "Ongoing countdown notification", "Next prayer with a live timer", switch(False, t, "Ongoing countdown"))
             + line_item(t, "Add a home screen widget", "Three sizes", ic("plus", 20, t["goldt"]), last=True), t, pad=0)
      + card(line_item(t, "Language", "Follow system", icon="compass") + line_item(t, "Privacy", "Your place is sent to muslimsalat.com only to get times", icon="lock") + line_item(t, "About", "MuslimSalat 1.0.0 · muslimsalat.com", icon="today") + line_item(t, "Update available", "Version 1.1.0 · stays here after you dismiss the banner", btn("Update", t, "text"), "plus", last=True), t, pad=0), None)


# ---------------------------------------------------------------- widgets
def wbox(t, w, h, inner, pad=16):
    return f'<div style="width:{w}px;height:{h}px;box-sizing:border-box;border-radius:24px;background:{t["card"]};color:{t["ink"]};padding:{pad}px;display:flex;flex-direction:column;justify-content:center;gap:4px;overflow:hidden">{inner}</div>'


def w_small(t):
    return wbox(t, 180, 180, txt("London", 12, t["muted"], 600) + txt("Maghrib", 24, t["ink"], 600, SERIF) + txt("1:13:48", 36, t["goldt"], 600, SERIF + ";font-variant-numeric:tabular-nums") + txt("at 3:55 pm", 13, t["muted"]))


def w_wide(t):
    cells = ""
    for n, v, s in [("Fajr", "6:05", "past"), ("Dhuhr", "11:57", "past"), ("Asr", "1:37", "now"), ("Maghrib", "3:55", "next"), ("Isha", "5:33", "")]:
        c = t["dim"] if s == "past" else t["goldt"] if s == "now" else t["ink"]
        bg = t["soft"] if s == "now" else "transparent"
        cells += f'<div style="flex:1 1 0;text-align:center;padding:8px 0;border-radius:12px;background:{bg};color:{c}"><div style="font-size:12px">{n}</div><div style="font-size:16px;font-weight:700">{v}</div></div>'
    return wbox(t, 380, 180, row(txt("Maghrib in", 14, t["muted"], 600) + txt("1:13:48", 28, t["goldt"], 600, SERIF) + txt("London", 12, t["muted"], 600, "margin-left:auto"), 8) + row(cells, 2, "margin-top:8px"), 14)


def w_slim(t):
    return wbox(t, 380, 84, row(f'<img src="{ICON}" alt="" style="width:44px;height:44px;border-radius:12px">' + col(txt("Maghrib 3:55 pm", 17, t["ink"], 700) + txt("Asr now · London", 12, t["muted"]), 0, "flex:1 1 auto") + txt("1:13:48", 26, t["goldt"], 600, SERIF), 12), 14)


def w_ram(t):
    return wbox(t, 180, 180, row(ic("moon", 16, t["goldt"]) + txt("Ramadan 12", 12, t["goldt"], 700), 6) + txt("Iftar", 24, t["ink"], 600, SERIF) + txt("1:47:52", 36, t["goldt"], 600, SERIF) + txt("Suhoor ends 5:33 am", 12, t["muted"]))


def wp(t, bg, fg, title):
    return f'<div style="flex:1 1 0;background:{bg};border-radius:28px;padding:30px;display:flex;flex-direction:column;gap:18px;align-items:center">{txt(title, 15, fg, 700)}{row(w_small(t) + w_ram(t), 20)}{w_wide(t)}{w_slim(t)}</div>'


page("Widgets", "Home screen widgets", 960, 640, row(wp(DARK, "#3C4A63", "#FFFFFF", "Dark: 2×2 next prayer, 2×2 Ramadan, 4×2 today, 4×1 slim") + wp(LIGHT, "#B9C4CC", "#16202B", "Light theme, same four layouts"), 20, "padding:20px;align-items:stretch;flex:1 1 auto"), "#222831")


# ---------------------------------------------------------------- large screens
def rail(t, sel):
    items = [("today", "Today"), ("compass", "Qibla"), ("gear", "Settings")]
    out = f'<img src="{ICON}" alt="MuslimSalat" style="width:52px;height:52px;border-radius:14px;margin-bottom:18px">'
    for i, (k, l) in enumerate(items):
        on = i == sel
        out += f'<button type="button" style="width:80px;border:0;background:transparent;padding:6px 0;display:flex;flex-direction:column;align-items:center;gap:4px;color:{t["ink"] if on else t["muted"]};font-size:12px;font-weight:{700 if on else 500}"><span style="display:flex;align-items:center;justify-content:center;width:56px;height:32px;border-radius:999px;background:{t["soft"] if on else "transparent"}">{ic(k, 22, t["goldt"] if on else t["muted"])}</span>{l}</button>'
    return f'<div style="flex:none;width:96px;display:flex;flex-direction:column;align-items:center;gap:8px;padding-top:24px;background:{t["nav"]};border-right:1px solid {t["line"]}">{out}</div>'


def week(t, rows=5):
    data = [("Mon 7", "6:06", "11:57", "1:36", "3:55", "5:33"), ("Tue 8", "6:07", "11:58", "1:36", "3:54", "5:32"), ("Wed 9", "6:08", "11:58", "1:36", "3:54", "5:32"), ("Thu 10", "6:09", "11:59", "1:36", "3:53", "5:32"), ("Fri 11", "6:10", "11:59", "1:36", "3:53", "5:32")][:rows]
    head = ["", "Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"]
    th = "".join(f'<th style="text-align:{"left" if not h else "right"};padding:6px 4px;font-size:12px;color:{t["muted"]};font-weight:600">{h or "Next days"}</th>' for h in head)
    tr = ""
    for r in data:
        tr += "<tr>" + "".join(f'<td style="text-align:{"left" if i == 0 else "right"};padding:7px 4px;border-top:1px solid {t["line"]};font-size:14px;font-variant-numeric:tabular-nums">{v}</td>' for i, v in enumerate(r)) + "</tr>"
    return card(f'<table style="width:100%;border-collapse:collapse"><thead><tr>{th}</tr></thead><tbody>{tr}</tbody></table>', t, pad=12)


def qmini(t):
    return card(row(dial(132, 0, 119) + col(txt("Qibla", 18, t["ink"], 600, SERIF) + txt("119° from true north", 14, t["goldt"], 700) + txt("4,794 km to Makkah", 13, t["muted"]) + btn("Open compass", t, "line", style="min-height:44px;font-size:13px;margin-top:6px"), 3), 16), t, pad=12)


t = DARK
tab = rail(t, 0) + (f'<div style="flex:1 1 auto;min-width:0;display:flex;gap:20px;padding:24px;color:{t["ink"]}">'
                    + col(header(t) + hero(t, "Next prayer", "Maghrib", "3:55 pm", "1:13:48", "Asr 1:37 pm", "Maghrib 3:55 pm", 46, 96) + qmini(t), 16, "flex:1 1 0;min-width:0")
                    + col(day_list(t, 56) + week(t, 5), 16, "flex:1 1 0;min-width:0") + '</div>')
page("TabletToday", "Tablet: Today, two panes", 1280, 800, f'<div style="display:flex;flex:1 1 auto;min-height:0">{tab}</div>', t["bg"])


def window(title, inner, t):
    return (f'<div style="flex:none;height:36px;display:flex;align-items:center;gap:10px;padding:0 14px;background:#2B2F3A;color:#E8EAED;font-size:13px">{title}<span aria-hidden="true" style="margin-left:auto;display:flex;gap:18px">&#8722;<span>&#9723;</span><span>&#10005;</span></span></div>'
            f'<div style="display:flex;flex:1 1 auto;min-height:0">{inner}</div>')


playing = row(ic("sound", 22, t["ongold"]) + txt("Maghrib adhan playing · 0:42 / 3:33", 15, t["ongold"], 700) + txt("Space or Esc stops", 13, t["ongold"], 500, "margin-left:auto")
              + f'<button type="button" style="min-height:40px;padding:0 20px;border-radius:999px;border:0;background:#10172E;color:#F3F1EA;font-weight:700">Stop</button>', 12, f"background:{t['gold']};border-radius:14px;padding:8px 14px")
shortcuts = card(row(ic("key", 20, t["goldt"]) + txt("Keyboard", 15, t["ink"], 700), 8) + "".join(
    row(txt(f'<span style="border:1px solid {t["line"]};border-radius:6px;padding:1px 8px;background:{t["card2"]}">{k}</span>', 12, t["ink"], 600, "min-width:92px") + txt(v, 13, t["muted"]), 8, "margin-top:7px")
    for k, v in [("1 2 3", "Today, Qibla, Settings"), ("Ctrl F", "Search a city"), ("Space Esc", "Stop the adhan"), ("Tab Enter", "Move and choose"), ("Ctrl R", "Refresh times"), ("?", "This list")]), t, pad=14)
focused = (prow(t, "Fajr", "6:05 am", "past", "sound", h=48) + prow(t, "Sunrise", "7:47 am", "past", "off", h=48) + prow(t, "Dhuhr", "11:57 am", "past", "sound", h=48)
           + prow(t, "Asr", "1:37 pm", "past", "chime", h=48) + prow(t, "Maghrib", "3:55 pm", "now", "sound", h=48)
           + f'<div style="outline:3px solid #FFB000;outline-offset:1px;border-radius:12px;background:{t["card2"]}">{prow(t, "Isha", "5:33 pm", "next", "sound", "Enter to change the alert", h=52)}</div>')
cb = rail(t, 0) + (f'<div style="flex:1 1 auto;min-width:0;display:flex;flex-direction:column;gap:14px;padding:18px 22px;color:{t["ink"]}">' + playing
                   + row(col(header(t) + hero(t, "Next prayer", "Isha", "5:33 pm", "1:37:18", "Maghrib 3:55 pm", "Isha 5:33 pm", 1, 80) + shortcuts, 12, "flex:1 1 0;min-width:0")
                         + col(card(col(focused, 2), t, pad=6) + week(t, 5), 12, "flex:1 1 0;min-width:0"), 18, "align-items:flex-start") + '</div>')
page("Chromebook", "Chromebook window: adhan bar and keyboard focus", 1366, 800, window("MuslimSalat", cb, t), t["bg"])

nar = rail(t, 0) + f'<div style="flex:1 1 auto;min-width:0;display:flex;flex-direction:column;gap:14px;padding:18px;color:{t["ink"]}">{header(t)}{hero(t, "Next prayer", "Maghrib", "3:55 pm", "1:13:48", "Asr 1:37 pm", "Maghrib 3:55 pm", 46, 72)}{day_list(t, 52)}</div>'
page("WindowMedium", "Resized window: medium width", 640, 800, window("MuslimSalat", nar, t), t["bg"])

compact = f'<div style="flex:1 1 auto;display:flex;flex-direction:column;min-width:0"><div style="display:flex;flex-direction:column;gap:12px;padding:14px;color:{t["ink"]}">{header(t)}{hero(t, "Next prayer", "Maghrib", "3:55 pm", "1:13:48", "Asr 1:37 pm", "Maghrib 3:55 pm", 46, 48)}{day_list(t, 46)}</div>{nav_bottom(0, t)}</div>'
page("WindowSmall", "Resized window: small", 380, 800, window("MuslimSalat", compact, t), t["bg"])

cq = rail(t, 1) + (f'<div style="flex:1 1 auto;min-width:0;display:flex;gap:40px;align-items:center;justify-content:center;padding:24px;color:{t["ink"]}">'
                   + col(mark() + dial(560, 0, 119), 4, "align-items:center")
                   + col(f'<h1 style="margin:0;{SERIF};font-size:34px">Qibla from London</h1>' + txt("119°", 96, t["goldt"], 600, SERIF + ";line-height:1.1")
                         + txt("clockwise from true north (east-south-east)", 16, t["muted"]) + txt("4,794 km to Makkah", 22, t["ink"], 700, "margin-top:8px")
                         + card(txt("This device has no compass. Find north (a map or the building&#39;s plan), then turn 119° clockwise.", 14, t["muted"]), t, "margin-top:14px")
                         + btn("Change place", t, "line", "pin", "align-self:flex-start;margin-top:8px"), 6, "width:430px") + '</div>')
page("ChromebookQibla", "Chromebook Qibla without a compass", 1366, 800, window("MuslimSalat", cq, t), t["bg"])

lst = card("".join(line_item(t, a, b, ic("chev", 18, t["goldt"] if a == "Alerts" else t["muted"]), i, last=(a == "About and privacy")) for a, b, i in [
    ("Location", "London · automatic", "pin"), ("Calculation method", "Automatic: my local mosque", "today"), ("Asr", "Automatic", "moon"), ("Alerts", "Adhan 4 · Chime 1", "sound"),
    ("Ramadan", "Suhoor 30 min before", "moon"), ("Display", "12-hour · System", "gear"), ("About and privacy", "", "lock")]), t, pad=0)
detail = (card(line_item(t, "Set all prayers", "", mode_chip(t, "sound")) + "".join(line_item(t, p, "", mode_chip(t, m), h=52, last=(p == "Isha")) for p, m in prayers), t, pad=0)
          + card(txt("Reminder before each prayer", 14, t["ink"], 600) + seg(["Off", "5", "10", "15", "20", "30"], 0, t, "margin-top:8px") + txt("Adhan volume", 14, t["ink"], 600, "margin-top:12px") + slider(t, 70, "Adhan volume"), t, pad=14))
ts = rail(t, 2) + (f'<div style="flex:1 1 auto;min-width:0;display:flex;gap:20px;padding:24px;color:{t["ink"]}">' + col(topbar(t, "Settings", False) + lst, 12, "width:420px")
                   + col(topbar(t, "Alerts", False) + detail, 12, "flex:1 1 0;min-width:0;max-width:680px") + '</div>')
page("TabletSettings", "Tablet: settings, list and detail", 1280, 800, f'<div style="display:flex;flex:1 1 auto;min-height:0">{ts}</div>', t["bg"])

# ---------------------------------------------------------------- updates and notices
ICONS["update"] = '<path d="M12 4v10M7.5 10L12 14.5 16.5 10"/><path d="M5 19h14"/>'
ICONS["close"] = '<path d="M6 6l12 12M18 6L6 18"/>'
ICONS["info"] = '<circle cx="12" cy="12" r="8.5"/><path d="M12 11v5M12 8v.1"/>'


def upbanner(t, icon, title, text, actions, close=False, extra=""):
    x = f'<button type="button" aria-label="Dismiss" style="flex:none;width:44px;height:44px;margin:-8px -10px 0 0;border:0;background:transparent;padding:0;display:flex;align-items:center;justify-content:center">{ic("close", 18, t["muted"])}</button>' if close else ""
    a = "".join(btn(l, t, k, style="min-height:44px;padding:0 18px;font-size:14px") for l, k in actions)
    a = row(a, 8, "margin-top:8px;flex-wrap:wrap") if actions else ""
    return (f'<div role="status" style="display:flex;gap:12px;align-items:flex-start;background:{t["soft"]};border:1px solid {t["goldline"]};border-radius:16px;padding:12px 14px">'
            f'{ic(icon, 22, t["goldt"])}<div style="min-width:0;flex:1 1 auto"><div style="font-weight:700;color:{t["goldt"]};font-size:14px">{title}</div><div style="font-size:13px;color:{t["ink"]}">{text}</div>{extra}{a}</div>{x}</div>')


def uphome(name, title, banner_html):
    t = DARK
    phone(name, title, t, header(t) + banner_html + hero(t, "Next prayer", "Maghrib", "3:55 pm", "1:13:48", "Asr 1:37 pm", "Maghrib 3:55 pm", 46, 48) + day_list(t, 46), 0, gap=10)


t = DARK
uphome("UpdateAvailable", "Update available", upbanner(t, "update", "Update available", "Version 1.1.0. [Message from the server, if any]", [("Update", "gold")], True))
bar = f'<div role="progressbar" aria-label="Downloading update" aria-valuenow="42" aria-valuemin="0" aria-valuemax="100" style="height:6px;border-radius:6px;background:{t["line"]};margin-top:10px"><div style="width:42%;height:6px;border-radius:6px;background:{t["gold"]}"></div></div>'
uphome("UpdateDownloading", "Update downloading", upbanner(t, "update", "Downloading the update", "42% · keep using the app. Alerts carry on.", [], False, bar))
uphome("UpdateReady", "Update ready to install", upbanner(t, "check", "Update ready", "Restarting takes a few seconds. It never restarts by itself during an adhan.", [("Restart now", "gold"), ("Later", "text")]))
uphome("UpdateRequired", "Please update", upbanner(t, "warn", "Please update", "This version is too old to rely on. [Message from the server] Times and alerts keep working.", [("Update now", "gold")]))
uphome("Notice", "Notice from the server", upbanner(t, "info", "Notice", "[Notice text from the server, shown once]", [("Read more", "line"), ("Got it", "text")], True))


def playbox(t, h, title, text, actions):
    return (f'<div style="height:{h}px;box-sizing:border-box;border:2px dashed #9AA0AE;border-radius:20px;background:#F4F5F7;color:#1B1C1F;padding:24px;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:12px;text-align:center">'
            + txt("Google Play&#39;s own screen · placeholder", 12, "#4A4D55", 700, "letter-spacing:.06em;text-transform:uppercase")
            + f'<img src="{ICON}" alt="" style="width:72px;height:72px;border-radius:18px">' + txt(title, 21, "#1B1C1F", 700) + txt(text, 14, "#4A4D55", 400, "max-width:290px") + actions + '</div>')


def playbtn(label, solid=True):
    look = "background:#1B1C1F;color:#FFFFFF;border:1px solid #1B1C1F" if solid else "background:transparent;color:#1B1C1F;border:1px solid #9AA0AE"
    return f'<button type="button" style="min-height:48px;padding:0 26px;border-radius:999px;font-weight:700;{look}">{label}</button>'


page("UpdateFlexible", "Play flexible update prompt", 412, 892,
     '<div style="flex:1 1 auto;background:#070B18"></div><div style="padding:0 8px 8px">'
     + playbox(DARK, 400, "Update available", "Flexible update: it downloads in the background while you keep using MuslimSalat.", row(playbtn("No thanks", False) + playbtn("Update"), 10)) + '</div>', DARK["bg"])
page("UpdateImmediate", "Play immediate update", 412, 892,
     '<div style="flex:1 1 auto;display:flex;flex-direction:column;padding:40px 12px 16px;gap:14px">'
     + playbox(DARK, 700, "Update MuslimSalat", "Immediate update, for versions below the minimum. Back closes it and returns to the app with the &#8220;Please update&#8221; banner.", playbtn("Update"))
     + txt("Opened once per launch, never from an adhan alert or while the adhan plays.", 13, DARK["muted"], 500, "text-align:center;padding:0 12px") + '</div>', DARK["bg"])

tu = rail(t, 0) + (f'<div style="flex:1 1 auto;min-width:0;display:flex;flex-direction:column;gap:14px;padding:24px;color:{t["ink"]}">'
                   + upbanner(t, "warn", "Please update", "This version is too old to rely on. [Message from the server] Times and alerts keep working.", [("Update now", "gold")])
                   + row(col(header(t) + hero(t, "Next prayer", "Maghrib", "3:55 pm", "1:13:48", "Asr 1:37 pm", "Maghrib 3:55 pm", 46, 88), 14, "flex:1 1 0;min-width:0")
                         + col(day_list(t, 54), 0, "flex:1 1 0;min-width:0"), 20, "align-items:flex-start") + '</div>')
page("TabletUpdate", "Tablet and Chromebook: please update", 1280, 800, f'<div style="display:flex;flex:1 1 auto;min-height:0">{tu}</div>', t["bg"])

# ---------------------------------------------------------------- about and support (SPEC 8)
ICONS["heart"] = '<path d="M12 20s-8-4.8-8-11a4.5 4.5 0 018-2.8A4.5 4.5 0 0120 9c0 6.200-8 11-8 11z"/>'
t = DARK
phone("About", "About and privacy", t, topbar(t, "About")
      + col(f'<img src="{ICON}" alt="" style="width:88px;height:88px;border-radius:22px">' + txt("MuslimSalat", 24, t["ink"], 600, SERIF) + txt("Version 1.0.0", 13, t["muted"]), 6, "align-items:center;padding:8px 0")
      + card(line_item(t, "Support MuslimSalat", "Optional tips", icon="heart", last=True), t, f"border-color:{t['goldline']}", 0)
      + card(line_item(t, "Privacy", "Your place goes to muslimsalat.com only to get times", icon="lock", h=68)
             + line_item(t, "Website", "muslimsalat.com", icon="compass")
             + line_item(t, "Credits and licences", "Fonts, adhan recording, open-source libraries", icon="info", last=True), t, pad=0), None)


def tip(t, price, off=False):
    look = f"background:transparent;color:{t['dim']};border:1px dashed {t['line']}" if off else f"background:{t['card']};color:{t['ink']};border:1px solid {t['goldline']}"
    dis = " disabled" if off else ""
    return f'<button type="button" aria-label="Support with {price}"{dis} style="min-height:64px;border-radius:16px;font-size:20px;font-weight:700;{look}">{price}</button>'


def support(name, title, top="", off=None):
    heart = f'<svg width="68" height="68" viewBox="0 0 24 24" aria-hidden="true" fill="{t["gold"]}">{ICONS["heart"]}</svg>'
    tips = "".join(tip(t, p, p == off) for p in ("$2.99", "$9.99", "$24.99", "$49.99"))
    phone(name, title, t, topbar(t, "")
          + col(heart + f'<h1 style="margin:0;{SERIF};font-size:30px;font-weight:600">Support MuslimSalat</h1>'
                + txt("MuslimSalat is free, with no ads, and we hope to keep it that way.", 16, t["ink"], 400, "max-width:320px")
                + txt("If it helps you pray on time, you can optionally support its upkeep and improvement.", 15, t["muted"], 400, "max-width:320px"), 12, "align-items:center;text-align:center")
          + top
          + f'<div style="display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px;margin-top:8px">{tips}</div>'
          + txt("Your support is entirely optional. Every feature stays free whether or not you contribute.", 13, t["muted"], 400, "text-align:center;padding:4px 12px"), None)


support("Support", "Support MuslimSalat: tips")
support("SupportThanks", "Support: thank you", banner(t, "check", "Thank you", "Your support helps keep MuslimSalat free for everyone.", tone="ok"))
support("SupportPending", "Support: pending, one product unavailable", banner(t, "info", "Payment pending", "Google Play has not completed it yet. We&#39;ll thank you when it does."), "$49.99")

# ---------------------------------------------------------------- feature list
L = LIGHT


def block(title, items):
    return card(f'<h2 style="margin:0 0 8px;{SERIF};font-size:21px">{title}</h2><ul style="margin:0;padding-left:18px;display:flex;flex-direction:column;gap:5px;font-size:14px">' + "".join(f"<li>{i}</li>" for i in items) + "</ul>", L, pad=18)


cols = [
    block("Every day", ["Today&#39;s times, Hijri date, next prayer with a live countdown", "Current prayer in gold, past prayers dimmed, &#8220;Jumu&#39;ah&#8221; on Friday",
                        "Place from the device or city search; saved places", "Your local mosque&#39;s timetable by default, shown as &#8220;Times: …&#8221;; method and Asr replace it only if you choose", "A move of about 5 km or into another city brings that place&#39;s mosque",
                        "Works offline: month cached, next month and Ramadan fetched ahead", "System, light and dark; 12 or 24-hour; follows the system language, right-to-left included"])
    + block("Qibla", ["The website&#39;s astrolabe dial, live from the rotation sensor, corrected to true north", "Turn left or right guidance, glow and short vibration when facing", "Low-accuracy warning; bearing and distance on devices with no compass"]),
    block("Alerts", ["Per prayer: Adhan, Chime, Vibrate, Silent or Off; set all at once", "Optional reminder 5 to 30 minutes before", "Full adhan keeps playing with the app closed; Stop on the notification, any tap, or a volume key",
                     "Optional full screen over the lock screen", "Silent mode and Do Not Disturb honoured unless you allow break-through", "Separate Android categories for each alert type",
                     "Rescheduled after restart, time or time-zone change and app update; fires in battery saving"])
    + block("Ramadan", ["Turns on by itself from the Hijri date; adjustment of 2 days either way", "Suhoor reminder and Imsak are never an adhan", "Iftar is the Maghrib adhan, relabelled, sounded once", "Where Imsak equals Fajr, no second alert"]),
    block("Android extras", ["Home screen widgets in four layouts with a live countdown", "Optional ongoing countdown notification", "Tablets and Chromebooks: side rail, two panes, resizable windows, keyboard and mouse",
                             "Android 8.0 and newer", "No account, ads or analytics"])
    + block("Honest limits", ["Without &#8220;Alarms &amp; reminders&#8221; the full adhan cannot start by itself: short takbir, possibly late", "Android 14+ may not allow the lock-screen view until you switch it on",
                              "Android 14+ lets you swipe away the ongoing countdown", "After travel, open the app once to update an automatic place", "Some phone makers stop background apps; Alert health links to the fix"]),
    block("Updates", ["Checks on launch and daily; silent when offline", "New methods and timetables arrive without an app update: times are refetched and alerts rescheduled", "Newer version: a banner you can dismiss, once per version; Google Play updates in the background", "Too old: &#8220;Please update&#8221; on every launch, never blocking times or alerts", "Server notices shown once"])
    + block("Support", ["Settings &#8250; About &#8250; Support MuslimSalat: four optional tips through Google Play, shown in your currency", "They unlock nothing; nothing else in the app asks for money", "Section hidden if Google Play offers no products; nothing on the watch"])]
page("Features", "Feature list", 1560, 860, f'<div style="padding:32px;color:{L["ink"]};display:flex;flex-direction:column;gap:18px">' + row(f'<img src="{ICON}" alt="" style="width:56px;height:56px;border-radius:14px"><h1 style="margin:0;{SERIF};font-size:34px">MuslimSalat for Android: features</h1>', 14)
     + '<div style="display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:16px;align-items:start">' + "".join(col(c, 16) for c in cols) + '</div></div>', L["bg"])

# ---------------------------------------------------------------- canvas
rows = [
    ("Start here", [("Features", 1560, 860)]),
    ("First run (3 steps, then done)", [("First1Welcome", 412, 892), ("First2Location", 412, 892), ("First3Alerts", 412, 892), ("First4Done", 412, 892)]),
    ("Today, Ramadan and adhan", [("Main", 412, 892), ("TodayLight", 412, 892), ("Ramadan", 412, 892), ("AdhanFull", 412, 892), ("AdhanIftar", 412, 892)]),
    ("Notifications", [("Notifications", 412, 1000), ("NotificationsRamadan", 412, 1100)]),
    ("Qibla and location", [("Qibla", 412, 892), ("QiblaFacing", 412, 892), ("QiblaCalibrate", 412, 892), ("Search", 412, 892), ("SearchNotFound", 412, 892)]),
    ("Settings", [("Settings", 412, 892), ("Method", 412, 892), ("Alerts", 412, 892), ("AlertSheet", 412, 892), ("RamadanSettings", 412, 892), ("DisplaySettings", 412, 892), ("MethodChosen", 412, 892), ("LocationTravel", 412, 892)]),
    ("Offline, errors and permissions", [("StateOffline", 412, 892), ("StatePermissions", 412, 892), ("StateError", 412, 892), ("StateLoading", 412, 892)]),
    ("Home screen widgets", [("Widgets", 960, 640)]),
    ("Tablet", [("TabletToday", 1280, 800), ("TabletSettings", 1280, 800)]),
    ("Chromebook and resizable windows", [("Chromebook", 1366, 800), ("ChromebookQibla", 1366, 800), ("WindowMedium", 640, 800), ("WindowSmall", 380, 800)]),
    ("Updates and notices", [("UpdateAvailable", 412, 892), ("UpdateFlexible", 412, 892), ("UpdateDownloading", 412, 892), ("UpdateReady", 412, 892), ("UpdateRequired", 412, 892), ("UpdateImmediate", 412, 892), ("Notice", 412, 892), ("TabletUpdate", 1280, 800)]),
    ("About and support", [("About", 412, 892), ("Support", 412, 892), ("SupportThanks", 412, 892), ("SupportPending", 412, 892)]),
]
boards, order, notes = {}, [], {}
y = 0
for n, (title, items) in enumerate(rows):
    x = 0
    for name, w, h in items:
        f = name + ".dc.html"
        boards[f] = {"x": x, "y": y, "w": w, "h": h}
        order.append(f)
        x += w + 80
    notes[f"t{n}"] = {"x": 0, "y": y - 250, "text": title, "kind": "title1", "maxW": max(x - 80, 1200)}
    y += max(h for _, _, h in items) + 380
json.dump({"v": 3, "createdOnFiles": {"v": 1, "at": "2026-12-06T01:00:00Z"}, "title": "MuslimSalat Android — app design",
           "launch": {"view": "canvas"}, "pages": [], "boards": boards, "order": order, "notes": notes, "designSystems": []},
          open(os.path.join(OUT, "canvas.json"), "w"), indent=1)
print(len(order), "artboards")
