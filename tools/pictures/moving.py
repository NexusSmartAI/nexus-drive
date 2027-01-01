# Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
# SPDX-License-Identifier: Apache-2.0
"""Makes the WebP pictures of the README files, moving and still, from a folder of raw frames:

    python tools/pictures/moving.py FRAMES

FRAMES holds home/0000.png, 0001.png ... and radar/0000.png ... (one loop each, in order) and still/NAME.png for each name in STILL.
Whoever draws them, they have the names and shapes of FRAME. See README.md in this folder.
"""
import argparse
import io
import sys
from pathlib import Path

DRIVE = Path(__file__).resolve().parent.parent.parent
RATE = 12                                       # Pictures a second in the folders of frames.
MOST = 3_000_000                                # Bytes of one moving picture: a README must open fast, also on a phone.
BLOCK, SAME = 16, 2                              # Points that differ by no more than SAME steps of 255 count as the same.
# The raw frames of a kind: the shape of the picture, and the radius of its corners, both in points of the screen.
FRAME = {"home": (1280, 720, 20), "radar": (720, 488, 12)}
# Moving picture: project, width, quality.
MOVING = {"home": ("drive", 1280, 70), "radar": ("radar", 960, 68)}
# Still picture: projects, width.
STILL = {
    "home-still": ("drive", 1280), "home-map-danger": ("drive", 1280), "home-phone": ("drive", 1280),
    "home-dusk": ("drive", 1280), "home-teal": ("drive", 1280),
    "radar-careful": ("drive radar", 960), "radar-danger": ("drive radar", 960), "radar-not-watched": ("drive radar", 960),
    "radar-normal": ("radar", 960),
}


def picture(path, kind, width):
    """One raw frame in its size for the README, with round corners that are really empty: it stands on a light and on a dark page."""
    from PIL import Image, ImageDraw
    w, h, radius = FRAME[kind]
    raw = Image.open(path).convert("RGB")
    if abs(raw.width / raw.height - w / h) > .01:
        sys.exit(f"{path.name} has the wrong shape: {raw.width}x{raw.height}, not like {w}x{h}")
    size = width, round(width * h / w)
    mask = Image.new("L", (size[0] * 4, size[1] * 4))
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, size[0] * 4 - 1, size[1] * 4 - 1), radius * size[0] * 4 // w, fill=255)
    out = raw.resize(size, Image.LANCZOS)
    out.putalpha(mask.resize(size, Image.LANCZOS))
    return out


def chunk(name, data):
    return name + len(data).to_bytes(4, "little") + data + b"\0" * (len(data) % 2)


def parts(image, quality):
    """The chunks of one still WebP that belong into a frame of a moving one: its picture, and what is empty in it."""
    buffer = io.BytesIO()
    image.save(buffer, "WEBP", quality=quality, method=4, exact=True)
    data, at, out = buffer.getvalue(), 12, b""
    while at < len(data):
        size = int.from_bytes(data[at + 4:at + 8], "little")
        if data[at:at + 4] in (b"ALPH", b"VP8 ", b"VP8L"):
            out += chunk(data[at:at + 4], data[at + 8:at + 8 + size])
        at += 8 + size + size % 2
    return out


def animation(frames, times, quality):
    """A moving WebP. Each frame holds only the blocks that differ from what the page shows already.

    The encoder of Pillow compares with the frame before only, so a soft shadow that moves slowly leaves a dark trail behind.
    """
    from PIL import Image, ImageChops, ImageFilter
    number = lambda value: value.to_bytes(3, "little")
    w, h = frames[0].size
    out, sent = b"", None
    for frame, time in zip(frames, times):
        x, y, piece, keep = 0, 0, frame, 2              # The first one is whole and replaces everything.
        if sent:
            r, g, b = ImageChops.difference(frame.convert("RGB"), sent.convert("RGB")).split()
            other = ImageChops.lighter(ImageChops.lighter(r, g), b).point(lambda v: 255 if v > SAME else 0)
            # A block counts as soon as one point in it differs.
            full = -(-w // BLOCK) * BLOCK, -(-h // BLOCK) * BLOCK
            whole = Image.new("L", full)
            whole.paste(other)
            # In two steps, because the mean of one bright point in a large block would be rounded to nothing.
            for step in (BLOCK // 4, 4):
                whole = whole.reduce(step).point(lambda v: 255 if v else 0)
            mask = whole.resize(full, Image.NEAREST).crop((0, 0, w, h))
            box = mask.getbbox() or (0, 0, 2, 2)
            x, y, keep = box[0], box[1], 0
            # One block more than needed stays in the picture, though empty: else the edges of the blocks would show as thin lines.
            around = whole.filter(ImageFilter.MaxFilter(3)).resize(full, Image.NEAREST).crop((0, 0, w, h))
            piece = Image.composite(frame, Image.new("RGBA", (w, h), (40, 40, 42, 255)), around).crop(box)
            piece.putalpha(ImageChops.multiply(frame.getchannel("A"), mask).crop(box))
            sent.paste(frame, (0, 0), mask)
        else:
            sent = frame.copy()
        place = number(x // 2) + number(y // 2) + number(piece.width - 1) + number(piece.height - 1)
        out += chunk(b"ANMF", place + number(time) + bytes([keep]) + parts(piece, quality))
    head = chunk(b"VP8X", bytes([0x12, 0, 0, 0]) + number(w - 1) + number(h - 1)) + chunk(b"ANIM", bytes(6))
    body = b"WEBP" + head + out
    return b"RIFF" + len(body).to_bytes(4, "little") + body


def moving(folder, kind, target):
    _, width, quality = MOVING[kind]
    files = sorted(folder.glob("*.png"))
    if not files:
        sys.exit(f"No frames in {folder}")
    frames = [picture(f, kind, width) for f in files]
    ends = [round(1000 * (i + 1) / RATE) for i in range(len(frames))]
    data = animation(frames, [b - a for a, b in zip([0, *ends], ends)], quality)
    if len(data) > MOST:
        sys.exit(f"{target.name} is too large: {len(data)} bytes. Lower its width or quality in MOVING.")
    target.write_bytes(data)
    return frames[0].size, ends[-1] / 1000


def main():
    a = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    a.add_argument("frames", type=Path)
    a.add_argument("--only", nargs="*", help="names of pictures; else all")
    a.add_argument("--drive-pictures", type=Path, default=DRIVE / "docs/pictures")
    a.add_argument("--radar-pictures", type=Path, default=DRIVE.parent / "nexus-radar/docs/pictures")
    o = a.parse_args()
    to = {"drive": o.drive_pictures, "radar": o.radar_pictures}
    wished = lambda name: not o.only or name in o.only
    tell = lambda p, size, more="": print(f"{p.parent.parent.parent.name}/{p.name}: {size[0]}x{size[1]}, {p.stat().st_size // 1024} KB{more}")
    for kind, (project, *_) in MOVING.items():
        if wished(kind):
            target = to[project] / f"{kind}.webp"
            size, seconds = moving(o.frames / kind, kind, target)
            tell(target, size, f", {seconds:g} s")
    for name, (projects, width) in STILL.items():
        if wished(name):
            for project in projects.split():
                target = to[project] / f"{name}.webp"
                out = picture(o.frames / "still" / f"{name}.png", name.split("-")[0], width)
                out.save(target, quality=86, method=4)
                tell(target, out.size)


if __name__ == "__main__":
    main()
