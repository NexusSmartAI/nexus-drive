# Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
# SPDX-License-Identifier: Apache-2.0
"""Small helpers that write SVG the way Android's own views place text, icons and areas."""
import html
import re
from pathlib import Path

from PIL import ImageFont

FAMILY = "Roboto, Arial, Liberation Sans, Helvetica, sans-serif"
LINE = 1.172                                    # height of a line of Android's font, as a share of its size
MIDDLE = .3415                                  # from the middle of a line to its base


def colours(radar):
    """Those of the pages of Radar in the first theme: the plain ones, and the class Skin has the two ends of each area."""
    host = Path(radar) / "radar-host/src/main"
    p = dict(re.findall(r'<color name="([^"]+)">(#\w{6})<', (host / "res/values/colors.xml").read_text(encoding="utf-8")))
    skin = (host / "java/com/hadesvault/radar/ui/Skin.java").read_text(encoding="utf-8")
    ends = re.findall(r"0xFF(\w{6})", re.search(r"GRAPHITE\(.*?new int.*?new int\[\]\{(.*?)\}", skin, re.S).group(1))
    for i, name in enumerate(("ground", "tile", "key", "chosen_key", "main", "well")):
        p[name + "0"], p[name + "1"] = "#" + ends[2 * i], "#" + ends[2 * i + 1]
    return p


def _font():
    for f in ("C:/Windows/Fonts/arial.ttf", "/Library/Fonts/Arial.ttf", "/System/Library/Fonts/Supplemental/Arial.ttf",
              "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf", "/usr/share/fonts/liberation/LiberationSans-Regular.ttf"):
        if Path(f).exists():
            return ImageFont.truetype(f, 200)
    raise SystemExit("No Arial or Liberation Sans found to measure the words with.")


FONT = _font()


def width(s, size):
    return FONT.getlength(s) * size / 200


def words(values):
    """All texts of one app. A name that is missing later is a KeyError: then the code has changed, and scenes.py must follow."""
    found = {}
    for f in sorted(Path(values).glob("strings_*.xml")):
        for name, s in re.findall(r'<string name="([^"]+)"[^>]*>(.*?)</string>', f.read_text(encoding="utf-8"), re.S):
            found[name] = html.unescape(s).replace("\\'", "'").replace('\\"', '"')
    return found


def fill(s, *values):
    for i, v in enumerate(values, 1):
        s = re.sub(rf"%{i}\$[sd]", str(v), s)
    return s


def big(s):
    return s[0].upper() + s[1:]


def text(s, x, y, size, color, anchor="start", medium=False, scale=1):
    place = f' transform="translate({x:.1f} {y:.1f}) scale({scale:.3f} 1)"' if scale != 1 else f' x="{x:.1f}" y="{y:.1f}"'
    bold = f' font-weight="500" stroke="{color}" stroke-width="{size * .022:.2f}" stroke-linejoin="round"' if medium else ""
    return f'<text{place} font-size="{size:.1f}" fill="{color}" text-anchor="{anchor}"{bold}>{html.escape(s)}</text>\n'


def rect(x, y, w, h, color, r=0, opacity=1):
    o = f' fill-opacity="{opacity:g}"' if opacity != 1 else ""
    return f'<rect x="{x:.1f}" y="{y:.1f}" width="{w:.1f}" height="{h:.1f}" rx="{r:g}" fill="{color}"{o}/>\n'


def area(x, y, w, h, p, name, r):
    """A raised area with a light edge, as Look makes it. name: one of those of colours()"""
    key = f"{name}{x:.0f}-{y:.0f}"
    return (f'<linearGradient id="{key}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="{p[name + "0"]}"/>'
            f'<stop offset="1" stop-color="{p[name + "1"]}"/></linearGradient>\n'
            + rect(x, y, w, h, f"url(#{key})", r) + frame(x, y, w, h, "#FFFFFF", 1, .1, r))


def frame(x, y, w, h, color, wide, opacity=1, r=0):
    return (f'<rect x="{x + wide / 2:.1f}" y="{y + wide / 2:.1f}" width="{w - wide:.1f}" height="{h - wide:.1f}" rx="{r:g}" fill="none" '
            f'stroke="{color}" stroke-width="{wide:g}" stroke-opacity="{opacity:g}"/>\n')


def lines(s, size, room):
    out = []
    for part in s.split("\\n"):
        now = ""
        for w in part.split():
            t = (now + " " + w).strip()
            if width(t, size) <= room or not now:
                now = t
            else:
                out.append(now)
                now = w
        out.append(now)
    return out


def tall(n, size):
    """Height of a text of n lines, with the space that Android puts above and below."""
    return n * size * LINE + size * .156


def block(ls, middle, top, size, color, medium=False):
    y = top + size * .129 + size * .927
    return "".join(text(l, middle, y + i * size * LINE, size, color, "middle", medium) for i, l in enumerate(ls))


def cut(s, size, room):
    if width(s, size) <= room:
        return s
    while s and width(s + "…", size) > room:
        s = s[:-1]
    return s + "…"


class Icons:
    """The drawables of one app, in one colour as the app tints them."""

    def __init__(self, res):
        self.folder = Path(res) / "drawable"

    def __call__(self, name, x, y, size, color):
        s = (self.folder / f"{name}.xml").read_text(encoding="utf-8")
        scale = size / float(re.search(r'viewportWidth="([\d.]+)"', s).group(1))
        out = ""
        for p in re.findall(r"<path(.*?)/>", s, re.S):
            def get(key, other=None):
                found = re.search(rf'android:{key}="([^"]+)"', p)
                return found.group(1) if found else other
            line = ""
            if get("strokeColor"):
                line = (f' stroke="{color}" stroke-width="{get("strokeWidth")}" stroke-linecap="{get("strokeLineCap", "butt")}"'
                        f' stroke-linejoin="{get("strokeLineJoin", "miter")}"')
            rule = ' fill-rule="evenodd"' if get("fillType") == "evenOdd" else ""
            out += f'<path d="{get("pathData")}" fill="{color if get("fillColor") else "none"}"{line}{rule}/>'
        return f'<g transform="translate({x:.1f} {y:.1f}) scale({scale:.4f})">{out}</g>\n'


def page(body, background, wide=1280, high=720):
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {wide} {high}" font-family="{FAMILY}">\n'
            + rect(0, 0, wide, high, background) + body + "</svg>\n")
