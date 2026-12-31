# Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
# SPDX-License-Identifier: Apache-2.0
"""The live page of Radar on a screen of 1280x720, as LivePage, LivePane, Tile and CarSign lay it out."""
import base64
import json
import math

from paint import *

# The bars of the player are made up: 60 above, 48 below.
TOP, END = 60, 672
STRIP = 72
RAIL, TOOLS = 88, 96
PLACES = ("front", "rear", "left", "right")


class Live:
    def __init__(self, radar, parts):
        res = radar / "radar-host/src/main/res"
        self.icon = Icons(res)
        self.words = words(res / "values")
        found = re.findall(r'<color name="([^"]+)">(#\w{6})<', (res / "values-night/colors.xml").read_text(encoding="utf-8"))
        self.p = dict(found)
        self.parts = parts
        self.marks = json.loads((parts / "live.json").read_text(encoding="utf-8"))

    # ---- The two forms of the page

    def pictures(self):
        """The large picture with a box and a name for each thing, and the four small ones."""
        s, warning = self.words, self.p["warning"]
        room = END - TOP - STRIP
        o = self.pane(RAIL, TOP, 928, room, "large.png", self.marks["large"], big(s["place_front"]), True, (8, warning), self.marks["lane"])
        for i, place in enumerate(PLACES):
            o += self.pane(1019, TOP + i * room / 4 + 3, 162, room / 4 - 6, f"small{i}.png", self.marks["small"][i], big(s["place_" + place]),
                           False, (4, warning) if i == 0 else None)
        alert = fill(s["alert_warning"], fill(s["alert_at"], s["kind_vehicle"], s["place_front"]))
        return self.whole(o + self.foot(alert, "front", warning), False)

    def car(self, seen, title, side=None, color="text"):
        """The car from above. seen: a part of CarParts.java. side: of the alert"""
        part = (self.parts / f"{seen}-1096x540.part").read_text(encoding="utf-8")
        o = (f'<clipPath id="car"><rect x="{RAIL}" y="{TOP}" width="1096" height="540"/></clipPath>'
             f'<g clip-path="url(#car)"><g transform="translate({RAIL} {TOP})">{part}</g></g>\n')
        return self.whole(o + self.foot(title, side, self.p[color]), True)

    def running(self):
        return self.car("waiting", self.words["title_running"])

    def careful(self):
        s = self.words
        return self.car("warning", fill(s["alert_warning"], fill(s["alert_at"], s["kind_person"], s["place_front"])), "front", "warning")

    def reversing(self):
        s = self.words
        return self.car("reversing", fill(s["alert_danger"], fill(s["alert_at"], s["kind_person"], s["place_rear"])), "rear", "danger")

    # ---- What both have

    def whole(self, body, car):
        p, s = self.p, self.words
        o = body + self.rail() + self.tools(car) + rect(0, 0, 1280, TOP, "#000000") + rect(0, END, 1280, 720 - END, "#000000")
        o += text("9:41", 24, 30 + 22 * MIDDLE, 22, "#FFFFFF") + text("Example. What Radar sees here is made up.", 640, 36, 18, p["text_dim"], "middle")
        o += ('<g fill="none" stroke="#FFFFFF" stroke-width="2.4" stroke-linejoin="round"><path d="M392 686 L374 696 L392 706Z"/>'
              '<circle cx="640" cy="696" r="10"/><rect x="887" y="687" width="18" height="18" rx="2"/></g>\n')
        return page(o, p["background"])

    def rail(self):                                             # Shell
        p, o, each = self.p, rect(0, TOP, RAIL, END - TOP, self.p["surface"]), (END - TOP) / 6
        names = [("ui_ic_back", "back")] + [("ui_ic_" + n, "nav_" + n) for n in ("live", "cameras", "features", "alerts", "settings")]
        for i, (icon, name) in enumerate(names):
            on = name == "nav_live"
            o += self.tile(0, TOP + i * each, RAIL, each, icon, self.words[name], "accent" if on else "surface", "on_accent" if on else "text_dim")
        return o

    def tools(self, car):                                       # LivePage: Stop stands apart
        s = self.words
        tools = [("ui_ic_sound_on", s["sound"], True)] + ([] if car else [("ui_ic_by_itself", s["view_auto"], True)])
        tools += [("ui_ic_view_one", s["view_show_pictures"], None) if car else ("ui_ic_view_car", s["view_show_car"], None),
                  ("ui_ic_view_four", s["view_show_all"], None), ("ui_ic_parking", s["move_parking"], False),
                  ("ui_ic_reversing", s["move_reversing"], False)]
        each = (END - TOP - 6 * len(tools) - 27) / (len(tools) + 1)
        o, x, w = "", 1280 - TOOLS + 3, TOOLS - 6
        for i, (icon, name, on) in enumerate(tools):
            o += self.tile(x, TOP + 3 + i * (each + 6), w, each, icon, name, "raised", "text", on)
        return o + self.tile(x, END - 3 - each, w, each, "ui_ic_stop", s["stop"], "surface", "text")

    def tile(self, x, y, w, h, icon, name, area, color, on=None):   # Tile, with a small switch when it has two states
        p, ls = self.p, lines(name, 15, w - 8)
        top = y + (h - 28 - tall(len(ls), 15)) / 2
        left = x + (w - (28 if on is None else 68)) / 2
        o = rect(x, y, w, h, p[area], 14) + self.icon(icon, left, top, 28, p[color])
        if on is not None:
            sx, sy = left + 34, top + 4
            o += rect(sx, sy, 34, 20, p["accent"], 10) if on else frame(sx, sy, 34, 20, p["text_dim"], 2, r=9)
            o += f'<circle cx="{sx + (24 if on else 10)}" cy="{sy + 10}" r="6" fill="{p["on_accent" if on else "text_dim"]}"/>'
        return o + block(ls, x + w / 2, top + 28, 15, p[color])

    def foot(self, title, side, color):                         # The strip below the pictures
        p, y = self.p, END - STRIP
        top = y + (STRIP - tall(1, 23) - tall(1, 15)) / 2
        return (self.sign(RAIL + 12, y + 6, side, color) + text(title, 172, top + 23 * 1.056, 23, color, medium=True)
                + text(self.words["aid_only"], 172, top + tall(1, 23) + 15 * 1.056, 15, p["text_dim"]))

    def sign(self, x, y, side, color):                          # CarSign, 60 wide
        p, u, c, m = self.p, 60 / 48, x + 30, y + 30
        o = ""
        for place, begin in (("front", 234), ("right", 324), ("rear", 54), ("left", 144)):
            (x1, y1), (x2, y2) = [(c + 20 * u * math.cos(math.radians(d)), m + 20 * u * math.sin(math.radians(d))) for d in (begin, begin + 72)]
            on = place == side
            o += (f'<path d="M{x1:.1f} {y1:.1f} A{20 * u} {20 * u} 0 0 1 {x2:.1f} {y2:.1f}" fill="none" stroke="{color if on else p["text_dim"]}" '
                  f'stroke-width="{(5 if on else 2.5) * u}" stroke-linecap="round" stroke-opacity="{1 if on else .333}"/>')
        return o + (f'<path transform="translate({c} {m}) scale({u})" d="M-6 -7Q-6 -12 0 -12Q6 -12 6 -7L6 8Q6 12 0 12Q-6 12 -6 8ZM-3.5 -3.5Q0 -6 3.5 -3.5" '
                    f'fill="none" stroke="{p["text_dim"]}" stroke-width="2" stroke-linejoin="round" stroke-linecap="round"/>\n')

    def pane(self, x, y, w, h, picture, marks, name, large, border=None, lane=()):  # LivePane, BoxPainter, LanePainter
        p = self.p
        pw = min(w, h * 16 / 9)
        ph = pw * 9 / 16
        px, py = x + (w - pw) / 2, y + (h - ph) / 2
        data = base64.b64encode((self.parts / picture).read_bytes()).decode()
        o = rect(x, y, w, h, p["surface"])
        o += (f'<image x="{px:.1f}" y="{py:.1f}" width="{pw:.1f}" height="{ph:.1f}" preserveAspectRatio="none" href="data:image/png;base64,{data}"/>\n')
        for wide, color, strength in ((4, "#101416", .69), (2, "#EDF1F4", 1)):
            for line in lane:
                points = " ".join(f"{px + a:.1f},{py + b:.1f}" for a, b in line)
                o += f'<polyline points="{points}" fill="none" stroke="{color}" stroke-opacity="{strength}" stroke-width="{wide}" stroke-linecap="round"/>'
        for m in marks:
            for wide, color, strength in ((m["wide"] + 2, "#101416", .667), (m["wide"], m["color"], 1)):
                half = wide / 2
                l, t = max(half, m["box"][0]), max(half, m["box"][1])
                r, b = min(pw - half, m["box"][2]), min(ph - half, m["box"][3])
                o += frame(px + l - half, py + t - half, r - l + wide, b - t + wide, color, wide, strength)
        for m in marks:
            if m["name"]:
                l, t, wide = m["plate"]
                o += rect(px + l, py + t, wide, 28, m["color"]) + text(m["name"], px + l + wide / 2, py + t + 1 + 22 * .927, 22, "#101416", "middle", True)
        size, inset = (18, 14) if large else (15, 0)
        o += rect(px + inset, py + inset, width(name, size) + .8 * size, size * 1.5, "#101416", 0, .85)
        o += text(name, px + inset + .4 * size, py + inset + 1.1 * size, size, p["text"])
        return o + (frame(x, y, w, h, border[1], border[0]) if border else "")
