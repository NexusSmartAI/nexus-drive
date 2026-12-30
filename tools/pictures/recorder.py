# Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
# SPDX-License-Identifier: Apache-2.0
"""The set-up of another recorder on a screen of 1280x720, as RecorderSetUp, WholePane, Look and Rows lay it out."""
import base64
import html
import re

from live import END, TOP, Live
from paint import *

LEFT = 853                                      # The picture has two parts of three, the question one
PAD = GAP = 12
LIGHT, DARK, PLATE, BLUE = "#EEF1F2", "#101416", "#101416", "#7AB8FF"
GRIDS = ((1, 1), (2, 1), (1, 2), (2, 2), (3, 1), (1, 3), (4, 1), (1, 4))


def grid(columns, rows):
    return [(x / columns, y / rows, (x + 1) / columns, (y + 1) / rows) for y in range(rows) for x in range(columns)]


class Recorder(Live):
    def __init__(self, radar, parts):
        super().__init__(radar, parts)
        core = (radar / "radar-core/src/main/res/values/radar_pictures.xml").read_text(encoding="utf-8")
        for name, s in re.findall(r'<string name="([^"]+)"[^>]*>(.*?)</string>', core, re.S):
            self.words[name] = html.unescape(s).replace("\\'", "'").replace('\\"', '"')
        self.y, self.o = 0, ""

    # ---- The column with the question

    def begin(self, left=LEFT):
        self.y, self.o = TOP + PAD, ""
        self.x, self.w = left + PAD, 1280 - left - 2 * PAD

    def space(self, high):
        y = self.y
        self.y += high + GAP
        return y

    def words_at(self, s, size, color, x, y, medium=False):
        return "".join(text(l, x, y + size * 1.056 + i * size * LINE, size, color, "start", medium) for i, l in enumerate(lines(s, size, self.w)))

    def say(self, s, color="text", size=18, medium=False):
        n = len(lines(s, size, self.w))
        self.o += self.words_at(s, size, self.p[color], self.x, self.space(tall(n, size)), medium)

    def title(self, name):
        self.say(self.words[name], size=23, medium=True)

    def button(self, s, main=False, icon=None):
        ls = lines(s, 18, self.w - 32)
        h = max(64, 16 + tall(len(ls), 18))
        y = self.space(h)
        color = self.p["on_accent" if main else "text"]
        self.o += rect(self.x, y, self.w, h, self.p["accent" if main else "raised"], 14)
        if icon:
            self.o += self.icon(icon, self.x + 16, y + 18, 28, color) + text(s, self.x + 56, y + 32 + 18 * MIDDLE, 18, color, medium=True)
        else:
            self.o += block(ls, self.x + self.w / 2, y + (h - tall(len(ls), 18)) / 2, 18, color, True)

    def row(self, icon, name, detail="", end="", switch=None):
        room = self.w - 28 - 42 - (width(end, 18) + 14 if end else 0) - (60 if switch is not None else 0)
        below = lines(detail, 15, room) if detail else []
        high = tall(1, 18) + (tall(len(below), 15) if below else 0)
        h = max(64, 14 + high)
        y = self.space(h)
        x, top = self.x, y + (h - high) / 2
        self.o += rect(x, y, self.w, h, self.p["surface"], 14) + self.icon(icon, x + 14, y + h / 2 - 14, 28, self.p["text_dim"])
        self.o += text(name, x + 56, top + 18 * 1.056, 18, self.p["text"])
        for i, l in enumerate(below):
            self.o += text(l, x + 56, top + tall(1, 18) + 15 * 1.056 + i * 15 * LINE, 15, self.p["text_dim"])
        if end:
            self.o += text(end, x + self.w - 14, y + h / 2 + 18 * MIDDLE, 18, self.p["accent"], "end")
        if switch is not None:
            sx, sy = x + self.w - 14 - 44, y + h / 2
            self.o += rect(sx, sy - 7, 40, 14, self.p["accent" if switch else "text_dim"], 7, .5)
            self.o += f'<circle cx="{sx + (32 if switch else 8)}" cy="{sy}" r="10" fill="{self.p["accent" if switch else "text_dim"]}"/>'

    def cells(self, n, h, across):
        w = (self.w - 8 * (across - 1)) / across
        y = self.space(h)
        return [(self.x + i * (w + 8), y, w, h) for i in range(n)]

    def divisions(self, marked=None):
        for start in (0, 4):
            for (x, y, w, h), g in zip(self.cells(4, 64, 4), GRIDS[start:start + 4]):
                on = g == marked
                self.o += rect(x, y, w, h, self.p["accent" if on else "raised"], 14)
                sh = min(h - 16, (w - 16) * 9 / 16)
                sw = sh * 16 / 9
                sx, sy = x + (w - sw) / 2, y + (h - sh) / 2
                for l, t, r, b in grid(*g):
                    self.o += frame(sx + l * sw + .5, sy + t * sh + .5, (r - l) * sw - 1, (b - t) * sh - 1, self.p["on_accent" if on else "text"], 2, r=2)

    def side_tiles(self, chosen=None):
        for pair in (("front", "rear"), ("left", "right")):
            high = 16 + 52 + tall(1, 15)
            for (x, y, w, h), place in zip(self.cells(2, high, 2), pair):
                on = place == chosen
                self.o += rect(x, y, w, h, self.p["accent" if on else "raised"], 14)
                self.o += (f'<g transform="translate({x + w / 2 - 26} {y + 8}) scale({52 / 60:.4f})">'
                           + self.sign(0, 0, place, self.p["on_accent" if on else "accent"]) + "</g>")
                self.o += block([self.words["place_" + place]], x + w / 2, y + 60, 15, self.p["on_accent" if on else "text"])

    def back(self):
        self.button(self.words["back"], icon="ui_ic_back")

    def folder(self):
        self.row("ui_ic_settings", self.words["access_folder"], self.words["access_folder_text"])

    # ---- The picture

    def image(self, name, x, y, w, h, mirror=False):
        data = base64.b64encode((self.parts / name).read_bytes()).decode()
        turn = f' transform="translate({2 * x + w:.1f} 0) scale(-1 1)"' if mirror else ""
        return f'<image x="{x:.1f}" y="{y:.1f}" width="{w:.1f}" height="{h:.1f}" preserveAspectRatio="none"{turn} href="data:image/png;base64,{data}"/>\n'

    def picture(self, views, marked=None, asked=True, frames=True):
        """views: box as shares, name of the drawing, what was said ("?", a side or None), mirrored"""
        w, h = LEFT, LEFT * 9 / 16
        x, y = 0, TOP + (END - TOP - h) / 2
        o = rect(0, TOP, LEFT, END - TOP, self.p["background"])
        boxes = [(x + l * w, y + t * h, (r - l) * w, (b - t) * h) for (l, t, r, b), *_ in views]
        order = sorted(range(len(views)), key=lambda i: -boxes[i][2] * boxes[i][3])
        for i in order:
            o += self.image(views[i][1], *boxes[i], mirror=views[i][3])
            if views[i][2] == "":
                o += rect(*boxes[i], DARK, 0, .55)
        if frames:
            for i in order:
                o += frame(*boxes[i], DARK, 5, .7) + frame(*boxes[i], LIGHT, 2)
        if marked is not None and len(views) > 1:
            o += frame(*boxes[marked], DARK, 10, .7) + frame(*boxes[marked], BLUE, 7)
        if asked:
            for (bx, by, bw, bh), (_, _, said, _) in zip(boxes, views):
                name = "?" if said == "?" else self.words["rec_not_used"] if said == "" else big(self.words["place_" + said])
                wide = width(name, 23) + 24
                cx, cy = bx + bw / 2, by + 12 + 22
                o += rect(cx - wide / 2, cy - 22, wide, 44, PLATE, 10, .85) + text(name, cx, cy + 23 * MIDDLE, 23, LIGHT, "middle")
        return o

    def grips(self, box):
        w, h = LEFT, LEFT * 9 / 16
        y = TOP + (END - TOP - h) / 2
        l, t, r, b = [v * s for v, s in zip(box, (w, h, w, h))]
        o = "".join(rect(a, y + c, d, e, DARK, 0, .55) for a, c, d, e in ((0, 0, w, t), (0, b, w, h - b), (0, t, l, b - t), (r, t, w - r, b - t)))
        o += frame(l - 3, y + t - 3, r - l + 6, b - t + 6, DARK, 6, .7) + frame(l - 1.25, y + t - 1.25, r - l + 2.5, b - t + 2.5, LIGHT, 2.5)
        for cx, cy in ((l, t), (r, b)):
            o += f'<circle cx="{cx}" cy="{y + cy}" r="15" fill="{DARK}" fill-opacity=".7"/><circle cx="{cx}" cy="{y + cy}" r="11" fill="{LIGHT}"/>'
        return o

    def cover(self, s):
        ls = lines(s, 18, LEFT - 48)
        return rect(0, TOP, LEFT, END - TOP, self.p["surface"]) + block(ls, LEFT / 2, (TOP + END - tall(len(ls), 18)) / 2, 18, self.p["text"])

    def whole(self, picture, name=""):
        over = self.y - GAP + PAD - END
        if over > 0:
            print(f"  {name}: the column is {over:.0f} higher than the screen, so it can be moved")
        p = self.p
        o = rect(0, TOP, 1280, END - TOP, p["background"]) + picture + self.o
        o += rect(0, 0, 1280, TOP, "#000000") + rect(0, END, 1280, 720 - END, "#000000")
        o += text("9:41", 24, 30 + 22 * MIDDLE, 22, "#FFFFFF") + text("Example. The camera pictures are made up.", 640, 36, 18, p["text_dim"], "middle")
        return page(o, p["background"])

    # ---- The pages

    FOUR = (("large.png", "front"), ("quarter1.png", "rear"), ("quarter2.png", "left"), ("quarter3.png", "right"))

    def four(self, said, mirror=False):
        return [(b, d, s, mirror and s == "rear") for b, (d, _), s in zip(grid(2, 2), self.FOUR, said)]

    def files(self):
        self.begin(0)
        self.title("access_recorder")
        self.say(self.words["access_files"])
        self.button(self.words["permission_files_allow"], True)
        self.folder()
        self.back()
        return self.whole("", "files")

    def waiting(self, word):
        self.begin()
        self.title("rec_title")
        self.say(self.words["rec_parked"])
        self.folder()
        self.back()
        return self.whole(self.cover(self.words[word]), word)

    def alike(self):
        self.begin()
        self.title("rec_title")
        self.say(self.words["radar_look_alike"], "warning")
        self.folder()
        self.back()
        return self.whole(self.picture([((0, 0, 1, 1), "large.png", "?", False)], None, False, False), "alike")

    def division(self, found, usual=False):
        self.begin()
        self.title("rec_division_title")
        if usual:
            self.say(self.words["rec_usual_text"])
            self.button(self.words["rec_usual"], True)
        self.say(self.words["rec_usual_else" if usual else "rec_division_found" if found else "rec_division_text"])
        self.divisions((2, 2) if found else None)
        self.row("ui_ic_view_two", self.words["rec_other"], self.words["rec_other_text"])
        if not usual:
            self.folder()
        self.back()
        return self.whole(self.picture(self.four("????"), None, False, found), "division")

    def sides(self):
        self.begin()
        self.title("rec_side_title")
        self.say(fill(self.words["rec_side_text"], 2, 4))
        self.side_tiles()
        self.button(self.words["rec_not_used"])
        self.back()
        return self.whole(self.picture(self.four(["front", "?", "?", "?"]), 1), "sides")

    def video(self):
        self.begin()
        self.say(fill(self.words["rec_video"], 2, 2), "text_dim", 15)
        self.title("rec_side_title")
        self.say(self.words["rec_side_one"])
        self.say(fill(self.words["rec_side_hint"], self.words["place_rear"]), "text_dim")
        self.side_tiles()
        self.button(self.words["rec_not_used"])
        self.button(self.words["rec_leave_out"])
        self.back()
        return self.whole(self.picture([((0, 0, 1, 1), "quarter1.png", "?", False)], 0), "video")

    def check(self, said, marked, button="setup_confirm"):
        views = self.four(said, True)
        missing = [self.words["place_" + s] for s in ("front", "rear", "left", "right") if s not in said]
        self.begin()
        self.title("setup_check_title")
        self.say(self.words["rec_check_text"])
        if missing:
            self.say(fill(self.words["radar_look_not_watched"], ", ".join(missing)), "warning")
        self.button(self.words[button], True)
        now = said[marked]
        self.row("ui_ic_cameras", self.words["rec_side"], end=self.words["place_" + now] if now else self.words["rec_not_used"])
        if now:
            self.row("ui_ic_mirror", self.words["setup_mirror"], switch=now == "rear")
            self.row("ui_ic_view_one", self.words["rec_lens"], self.words["radar_lens_fisheye"])
        self.back()
        return self.whole(self.picture(views, marked), "check")

    def borders(self):
        views = [((0, 0, 1, 1), "large.png", "front", False), ((.66, .05, .97, .36), "quarter1.png", "rear", False)]
        box = (0, 0, .64, 1)
        self.begin()
        self.title("rec_borders_title")
        self.say(self.words["rec_borders_text"])
        for (x, y, w, h), (name, main) in zip(self.cells(3, 64, 4), (("1", True), ("2", False), ("+", False))):
            self.o += rect(x, y, w, h, self.p["accent" if main else "raised"], 14)
            self.o += text(name, x + w / 2, y + 32 + 18 * MIDDLE, 18, self.p["on_accent" if main else "text"], "middle", True)
        self.button(self.words["rec_borders_done"], True)
        for name, v in zip(("left", "top", "right", "bottom"), box):
            y = self.space(64)
            self.o += text(fill(self.words["setup_part_" + name], round(v * 100)).replace("%%", "%"), self.x, y + 32 + 18 * MIDDLE, 18, self.p["text"])
            for i, icon in enumerate(("ui_ic_less", "ui_ic_more")):
                x = self.x + self.w - 136 + i * 72
                self.o += rect(x, y, 64, 64, self.p["raised"], 14) + self.icon(icon, x + 18, y + 18, 28, self.p["text"])
        self.button(self.words["rec_frame_remove"], icon="ui_ic_remove")
        self.back()
        w, h = LEFT, LEFT * 9 / 16
        y = TOP + (END - TOP - h) / 2
        other = frame(.66 * w, y + .05 * h, .31 * w, .31 * h, DARK, 5, .7) + frame(.66 * w, y + .05 * h, .31 * w, .31 * h, LIGHT, 2)
        return self.whole(self.picture(views, None, False, False) + other + self.grips(box), "borders")

    def all(self):
        return {
            "1-files": self.files(),
            "2-no-video": self.waiting("radar_look_none"),
            "3-divided-looking": self.division(False),
            "4-divided-found": self.division(True),
            "5-sides": self.sides(),
            "6-check": self.check(["front", "rear", "left", "right"], 1),
            "7-check-three-cameras": self.check(["front", "rear", "", "right"], 0),
            "8-one-video-for-each-camera": self.video(),
            "9-other-sizes": self.borders(),
            "10-names-alike": self.alike(),
            "11-the-known-recorder": self.division(True, True),
        }
