# Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
# SPDX-License-Identifier: Apache-2.0
"""The home screen of NexusDrive. Each function follows the class that is named beside it."""
from paint import *

GAP = 12
# Apps in the dock. The icons are drawables of this project, because the real ones belong to others.
DOCK = [("info_media", "#8E3B6E"), ("home_app", "#2E6B4F"), ("home_wifi", "#37577D"), ("obd_gauge", "#7A5A24")]


class Home:
    def __init__(self, drive, parts, numbers):
        res = drive / "launcher/src/main/res"
        self.icon = Icons(res)
        self.words = words(res / "values")
        self.directions = re.findall("<item>(.*?)</item>", re.search(r'name="obd_directions">(.*?)</string-array>',
                                     (res / "values/strings_obd.xml").read_text(encoding="utf-8"), re.S).group(1))
        self.parts = parts
        self.numbers = numbers

    def draw(self, colors, window=False, seen="road", kmh=48):
        """window: a 360 app is on the player, and its floating window stands on the camera card. seen: a part of CarParts.java, or None for the map."""
        self.p, self.m = self.numbers[colors], self.numbers["map"][colors]
        plan = self.numbers["window" if window else "plain"]
        p = self.p
        o = self.strip(*plan["strip"], "2027-01-01 09:41:00", ("home_gps", "home_wifi", "home_bluetooth")) + self.dock(*plan["dock"])
        for card in ("WEATHER", "SPEED", "OBD", "PHONE", "CAMERA"):
            o += rect(*plan[card], p["surface"], 16)
        x, y, w, h = plan["BIG"]
        o += self.names(x, y, w, seen is None) + (self.radar(seen, x, y + 64, w, h - 64) if seen else self.map(x, y + 64, w, h - 64))
        o += self.weather(*plan["WEATHER"], "24°", 5) + self.speed(*plan["SPEED"], kmh) + self.trip(*plan["OBD"])
        o += self.phone(*plan["PHONE"]) + self.camera(*plan["CAMERA"], window)
        if window:
            x, y, w, h = plan["CAMERA"]
            o += window360(x + (w - 364) / 2, y + h - 486, 364, 486)
        return page(o, p["background"])

    def strip(self, x, y, w, h, clock, icons):                  # StripView
        p = self.p
        size = min(32, h * .7)
        digit = max(width(c, size) for c in "0123456789")
        o, at = "", x
        for i, c in enumerate(clock):
            wide = digit if c.isdigit() else digit * .8 if c == " " else width(c, size)
            if c != " ":
                o += text(c, at + wide / 2, y + h / 2 + size * .36, size, p["dim"] if i < 11 else p["text"], "middle", True)
            at += wide
        for i, name in enumerate(reversed(icons)):
            o += self.icon(name, x + w - 28 - 42 * i, y + (h - 28) / 2, 28, p["text"])
        return o

    def dock(self, x, y, w, h):                                 # DockView
        p, c = self.p, x + w / 2
        o = rect(c - 32, y + 8, 64, 64, p["accent"], 16) + self.icon("home_apps", c - 14, y + 26, 28, p["onAccent"])
        top = y + 80 + (h - 160 - 64 * len(DOCK)) / 2
        for i, (name, color) in enumerate(DOCK):
            o += rect(c - 24, top + 64 * i + 8, 48, 48, color, 12) + self.icon(name, c - 14, top + 64 * i + 18, 28, "#FFFFFF")
        return o + self.icon("home_settings", c - 14, y + h - 54, 28, p["text"])

    def names(self, x, y, w, chosen):                                # BigPlace: 64 high, the lowest 8 are free
        p, o, wide = self.p, "", (w - 8) / 2
        for i, name in enumerate(("info_radar_title", "map_title")):
            left, on = x + i * (wide + 8), i == chosen
            o += rect(left, y, wide, 56, p["raised"] if on else p["surface"], 16)
            o += text(self.words[name], left + wide / 2, y + 28 + 20 * MIDDLE, 20, p["text"] if on else p["dim"], "middle", on)
            if on:
                o += rect(left + wide / 2 - 28, y + 48, 56, 4, p["accent"], 2)
        return o

    def radar(self, seen, x, y, w, h):                          # RadarView shows what Radar draws, see CarParts.java
        part = (self.parts / f"{seen}-{w:g}x{h:g}.part").read_text(encoding="utf-8")
        return (f'<clipPath id="big"><rect x="{x}" y="{y}" width="{w}" height="{h}" rx="16"/></clipPath>'
                f'<g clip-path="url(#big)"><g transform="translate({x} {y})">{part}</g></g>\n')

    def map(self, x, y, w, h):                                  # MapPanel and MapView. The land is made up, its colours are real
        p, m, s = self.p, self.m, self.words
        shape = lambda d, kind: f'<path d="{d}" fill="{m[kind]}"/>'
        o = rect(x, y, w, h, m["LAND"]) + f'<g transform="translate({x + w / 2:.1f} {y + h * .66:.1f})">'
        o += shape("M-400 -400 L-90 -400 C-70 -330 -150 -300 -165 -230 C-180 -160 -260 -150 -400 -140Z", "WATER")
        o += shape("M60 -330 L190 -350 L215 -215 L70 -200Z", "GREEN") + shape("M-290 20 L-130 35 L-140 200 L-300 200Z", "FOREST")
        o += shape("M20 -170 H330 V200 H20Z", "TOWN_AREA")
        for left, top, wide, high in ((38, -150, 26, 18), (80, -148, 34, 16), (150, -152, 22, 24), (40, 60, 30, 20), (90, 66, 24, 26), (150, 58, 40, 18),
                                      (-100, -60, 24, 18), (-62, -120, 22, 26), (-110, 70, 28, 18), (200, 60, 30, 24)):
            o += rect(left, top, wide, high, m["BUILDING"])
        for kind, wide, roads in (
                ("MINOR", 6, ("M-330 100 L20 104 L330 96", "M110 -400 L112 -20 L108 200", "M210 -190 L212 200", "M-130 -20 L-126 200", "M20 -92 L330 -96",
                              "M-225 -8 L-60 -90 L0 -96", "M-210 -20 L-232 200")),
                ("SECONDARY", 9, ("M-400 -10 L-120 -22 L0 -20 L330 -34",)),
                ("PRIMARY", 13, ("M-20 220 C0 120 0 60 0 0 C0 -90 -10 -130 40 -210 C80 -270 40 -330 60 -420",))):
            for d in roads:
                for color, extra in ((m[kind + "_EDGE"], 3), (m[kind], 0)):
                    o += f'<path d="{d}" fill="none" stroke="{color}" stroke-width="{wide + extra}" stroke-linejoin="round"/>'
        for name, left, base in (("Example Street", 112, -24), ("Lake", -205, -210)):
            o += (f'<text x="{left}" y="{base}" font-size="15" text-anchor="middle" fill="{m["label"]}" stroke="{m["halo"]}" stroke-width="3" '
                  f'paint-order="stroke">{name}</text>')
        o += (f'<path d="M0 -17 L12 14 L0 7 L-12 14Z" fill="{p["accent"]}" stroke="{p["surface"]}" stroke-width="5" stroke-linejoin="round" '
              f'paint-order="stroke"/></g>\n')
        credit, top = s["map_credit"], y + h - 14 * LINE - 12
        o += rect(x, top - 3, width(credit, 14) + 18, h, m["halo"], 0, .84) + text(credit, x + 9, top + 3 + 14 * .927, 14, m["label"])
        google = s["map_google"].split("\\n")
        wide, high = max(64, max(width(l, 18) for l in google) + 12), 40 + tall(len(google), 18)
        right, below = x + w - 9, y + h - 9 - high
        o += rect(right - wide, below, wide, high, p["surface"], 16) + self.icon("map_open", right - wide / 2 - 14, below + 6, 28, p["text"])
        o += block(google, right - wide / 2, below + 34, 18, p["text"])
        for i, icon in enumerate(("map_minus", "map_plus"), 1):
            o += rect(right - 64, below - 70 * i, 64, 64, p["surface"], 16) + self.icon(icon, right - 46, below - 70 * i + 18, 28, p["text"])
        return f'<clipPath id="big"><rect x="{x}" y="{y}" width="{w}" height="{h}" rx="16"/></clipPath><g clip-path="url(#big)">{o}</g>\n'

    def weather(self, x, y, w, h, degrees, minutes):            # WeatherView
        p, line, inner = self.p, 18 * LINE, w - 2 * GAP
        sky = self.words["info_sky_partly"]
        foot = fill(self.words["info_weather_footer_short"], fill(self.words["info_age_minutes"], minutes))
        bottom = h - GAP * .7 - line
        room, top = bottom - GAP * .5, GAP * .5
        head = max(line, min(room - top, 220))
        top += max(0, (room - top - head) / 2)
        figure = max(28, min(head - line, inner * .24))
        both = figure * .78 + line
        size = min(head, both * 1.1, inner * .3)
        names = max(width(degrees, figure), width(sky, 18))
        lack = names - (inner - size - GAP)
        if lack > 0:
            size = max(min(size, 30), size - lack)
        left = GAP + size + GAP
        narrow = min(1, max(.8, (inner - size - GAP) / names))
        base = y + top + (head - both) / 2 + figure * .74
        return (self.icon("info_sky_partly", x + GAP, y + top + (head - size) / 2, size, p["accent"])
                + text(degrees, x + left, base, figure, p["text"], medium=True)
                + text(cut(sky, 18, (w - GAP - left) / narrow), x + left, base + line, 18, p["dim"], scale=narrow)
                + text(foot, x + GAP, y + h - GAP * .7 - 18 * .244, 18, p["dim"], scale=min(1, inner / width(foot, 18))))

    def speed(self, x, y, w, h, kmh):                           # SpeedView
        p, c = self.p, x + w / 2
        label = max(18, min(h * .1, 30))
        room = h - 2 * GAP - label * 1.3 - GAP
        size = max(24, min(room / .76, (w - 2 * GAP) / 1.85))
        digits = size * .72
        base = GAP + max(0, (room - digits) / 2) + digits
        unit = min(base + label * 1.35, h - GAP * 1.6)
        bar = y + min(unit + label * .35 + GAP * .7, h - GAP * .5)
        half = min(w / 2 - 2 * GAP, size * .95)
        line = '<path d="M%.1f %.1f H%.1f" stroke="%s" stroke-width="4" stroke-linecap="round"/>\n'
        return (text(str(kmh), c, y + base, size, p["text"], "middle", True) + text(self.words["core_unit_kmh"], c, y + unit, label, p["dim"], "middle")
                + line % (c - half, bar, c + half, p["line"]) + line % (c - half, bar, c - half + 2 * half * kmh / 140, p["accent"]))

    def trip(self, x, y, w, h):                                 # TripView: no adapter is there
        p, s = self.p, self.words
        low = tall(1, 18) + 6
        values = [(s["obd_trip_time"], "1:05", s["obd_unit_hours"]), (s["obd_trip_distance"], "52.0", s["core_unit_km"]),
                  (s["obd_trip_average"], "48", s["core_unit_kmh"]), (s["obd_trip_direction"], self.directions[6], "")]
        return self.values(x, y, w, h - low, values) + block([s["obd_no_adapter"]], x + w / 2, y + h - low, 18, p["dim"])

    def values(self, x, y, w, h, values):                       # ValuesView
        p, inner, high = self.p, w - 2 * GAP, h - GAP
        each = inner / len(values)
        narrow = max(.7, min(1, (each - GAP / 2) / max(width(t, 18) for t, _, _ in values)))
        want = max(18, min(56, high - 18 * 1.6))
        size = want
        space = GAP / 4 if each < 110 else GAP / 2
        for _, value, unit in values:
            room = each - (3 if each < 110 else 4) * space - width(unit, 18)
            need = max(width("0000", want), width(value, want))
            if need > room:
                size = min(size, want * room / need)
        o = ""
        for i, (title, value, unit) in enumerate(values):
            left = x + GAP + each * i
            top = y + GAP / 2 + high / 2 - (22.5 + size * .85) / 2
            base = top + 22.5 + size * .78
            o += (text(title, left, top + 16.2, 18, p["dim"], scale=narrow) + text(value, left, base, size, p["text"], medium=True)
                  + text(unit, left + width(value, size) + space, base, 18, p["dim"]))
        return o

    def phone(self, x, y, w, h):                                # PhoneWidget.Card and PhoneFit, without music
        p, s, c = self.p, self.words, x + w / 2
        size = min(104, w - 2 * GAP, h - 2 * GAP - 72 - GAP - 26)
        title = lines(s["info_phone_title"], 20, w - 2 * GAP)
        top = y + GAP + (h - 2 * GAP - size - GAP - len(title) * 20 * LINE - 2 * 18 * LINE) / 2
        o, at = self.icon("info_phone", c - size / 2, top, size, p["accent"]), top + size + GAP
        for l, big_, color in [(l, 20, p["text"]) for l in title] + [("Phone app", 18, p["dim"]), (s["info_camera_tap"], 18, p["accent"])]:
            o += text(l, c, at + big_ * .927, big_, color, "middle")
            at += big_ * LINE
        return o

    def camera(self, x, y, w, h, window):                       # CameraWidget.Card
        p, s, c = self.p, self.words, x + w / 2
        low = tall(1, 18) if window else 0
        top = y + GAP + (h - 2 * GAP - low - 56 - GAP - tall(1, 20) - tall(1, 18)) / 2
        o = self.icon("info_camera", c - 28, top, 56, p["accent"]) + block(["Camera app"], c, top + 68, 20, p["text"])
        o += block([s["info_camera_tap"]], c, top + 68 + tall(1, 20), 18, p["dim"])
        return o + (block([s["info_camera_place"]], c, y + h - GAP - low, 18, p["dim"]) if window else "")


def window360(x, y, w, h):
    """A plain stand-in for the window of another app: only its size and its two buttons are known here."""
    c, m = x + w / 2, y + h / 2
    o = rect(x, y, w, h, "#30373B")
    o += f'<path d="M{x} {y} h{w} l-70 130 h{140 - w} Z" fill="#4A5357"/><path d="M{x} {y + h} h{w} l-70 -130 h{140 - w} Z" fill="#454D50"/>'
    o += (f'<path d="M{x} {y} L{x + 70} {y + 130} V{y + h - 130} L{x} {y + h}Z" fill="#3C4447"/>'
          f'<path d="M{x + w} {y} L{x + w - 70} {y + 130} V{y + h - 130} L{x + w} {y + h}Z" fill="#3C4447"/>')
    o += rect(c - 58, m - 112, 116, 224, "#8C979D", 32) + rect(c - 44, m - 62, 88, 124, "#5C666C", 14) + rect(c - 38, m - 30, 76, 62, "#A7B1B6", 8)
    for left, path in ((x + 8, "M16 10 h-6 v6 M24 10 h6 v6 M16 30 h-6 v-6 M24 30 h6 v-6"), (x + w - 48, "M12 12 l16 16 m0 -16 l-16 16")):
        o += rect(left, y + 8, 40, 40, "#101416", 6, .7)
        o += f'<path transform="translate({left} {y + 8})" d="{path}" fill="none" stroke="#FFFFFF" stroke-width="2.4"/>'
    return o + "\n"
