# Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
# SPDX-License-Identifier: Apache-2.0
"""Makes the pictures of the documents that come from the present code. One command, after a debug build of :launcher:

    python tools/pictures/make.py

The home screens are the real ones, drawn by tools/screens. For the pages of Radar the words, colours, icons and the road from
above come from its sources; their places are drawn after its classes.
What Radar has seen, the camera pictures and all values are made up here. See README.md in this folder.
"""
import argparse
import os
import re
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
DRIVE = HERE.parent.parent
EDGE = ["C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe", "C:/Program Files/Microsoft/Edge/Application/msedge.exe",
        "C:/Program Files/Google/Chrome/Application/chrome.exe", "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"]
WIDE, HIGH = 1280, 720
# Drawn by ReadmeShots in tools/screens, under the same names.
HOME = ("home-dark", "home-map", "home-reversing", "home-360-window")
# What the documents show. The others come only with --svg; the large pictures of the README files are made by moving.py.
IN_DOCS = ("home-360-window", "live-boxes", "set-up")


def run(*command, **more):
    done = subprocess.run([str(c) for c in command], capture_output=True, text=True, encoding="utf-8", errors="replace", **more)
    if done.returncode:
        sys.exit(f"{Path(str(command[0])).name} failed:\n{done.stdout[-3000:]}{done.stderr[-6000:]}")
    return done.stdout


def browser(wished):
    for b in [wished, *EDGE]:
        if b and Path(b).exists():
            return b
    for name in ("microsoft-edge", "google-chrome", "chromium", "chromium-browser", "msedge", "chrome"):
        if shutil.which(name):
            return shutil.which(name)
    sys.exit("No Edge, Chrome or Chromium found. Name it with --browser.")


def names_of_resources(res):
    """R.java with only the names, so that the classes of Radar compile without an Android build."""
    kinds = {"drawable": {f.stem for f in (res / "drawable").iterdir()}}
    for f in sorted((res / "values").glob("*.xml")):
        for kind, name in re.findall(r'<(string|color|bool|dimen|integer|style)\s+name="([^"]+)"', f.read_text(encoding="utf-8")):
            kinds.setdefault(kind, set()).add(name.replace(".", "_"))
    for folder in ("layout", "xml"):
        if (res / folder).is_dir():
            kinds[folder] = {f.stem for f in (res / folder).iterdir()}
    body = "".join(f"public static class {k} {{ public static int {', '.join(sorted(v))}; }}\n" for k, v in kinds.items())
    return "package com.hadesvault.radar.host;\npublic class R {\n" + body + "}\n"


def compile_and_run(radar, work, java, javac, android):
    host, core = radar / "radar-host/src/main", radar / "radar-core/src/main/java"
    out, parts = work / "classes", work / "parts"
    out.mkdir()
    parts.mkdir()
    (work / "R.java").write_text(names_of_resources(host / "res"), encoding="utf-8")
    options = ["-nowarn", "-proc:none", "-encoding", "UTF-8", "-d", out, "-cp", android]
    path = os.pathsep.join(map(str, (host / "java", core)))
    # The pen that writes SVG belongs to the tests of Radar, so it knows all that its drawing asks for.
    pen = radar / "radar-host/src/test/java/com/hadesvault/radar/car/SvgPen.java"
    run(javac, *options, "-sourcepath", path, work / "R.java", pen, *sorted((HERE / "java").rglob("*.java")))
    classes = os.pathsep.join(map(str, (out, android)))
    run(java, "-Djava.awt.headless=true", "-cp", classes, "com.hadesvault.radar.car.CarParts",
        host / "res/values", parts, 1088, 528)
    run(java, "-Djava.awt.headless=true", "-cp", classes, "com.hadesvault.radar.ui.LiveParts", host / "res/values", parts, 920, 518, 162, 91, 78, 41)


def screens(o, android, work, names):
    """The home screens with the real classes of the last debug build."""
    from PIL import Image
    out = work / "screens"
    command = [sys.executable, DRIVE / "tools/screens/screens.py", out, "--only", "|".join(names), "--radar", o.radar, "--android", android]
    for name, value in (("--jdk", o.jdk), ("--fonts", o.fonts)):
        command += [name, value] if value else []
    run(*command)
    return {n: Image.open(out / f"{n}.png").convert("RGB") for n in names}


def photograph(folder, names, program):
    """One start of the browser for all drawings, one below the other."""
    from PIL import Image
    page = "".join(f'<img src="{n}.svg" style="display:block;width:{WIDE}px;height:{HIGH}px">' for n in names)
    (folder / "all.html").write_text('<body style="margin:0;background:#000">' + page, encoding="utf-8")
    shot = folder / "all.png"
    command = [program, "--headless=new", "--disable-gpu", "--no-first-run", f"--user-data-dir={folder / 'browser'}", "--hide-scrollbars",
               f"--window-size={WIDE},{HIGH * len(names)}", "--force-device-scale-factor=1", f"--screenshot={shot}", (folder / "all.html").as_uri()]
    try:
        subprocess.run(command, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=60)
    except subprocess.TimeoutExpired:
        pass                                    # It sometimes stays after the picture is written.
    if not shot.exists():
        sys.exit("The browser wrote no picture.")
    whole = Image.open(shot).convert("RGB")
    if whole.size != (WIDE, HIGH * len(names)):
        sys.exit(f"The browser made a picture of the wrong size: {whole.size}")
    return {n: whole.crop((0, HIGH * i, WIDE, HIGH * (i + 1))) for i, n in enumerate(names)}


def main():
    home = os.environ.get("JAVA_HOME")
    a = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    a.add_argument("--radar", type=Path, default=DRIVE.parent / "nexus-radar", help="folder of NexusRadar, only read")
    a.add_argument("--radar-pictures", type=Path, help="where its pictures go; else docs/pictures of that folder")
    a.add_argument("--drive-pictures", type=Path, default=DRIVE / "docs/pictures")
    a.add_argument("--android", type=Path, help="android.jar; else platforms/android-35 below ANDROID_HOME")
    a.add_argument("--jdk", type=Path, default=home and Path(home), help="JDK 17 or newer; else JAVA_HOME or the search path")
    a.add_argument("--fonts", type=Path, help="folder with Roboto-Regular.ttf and Roboto-Medium.ttf for the home screens, see tools/screens")
    a.add_argument("--browser", help="Edge, Chrome or Chromium")
    a.add_argument("--recorder", type=Path, help="only the pages for the set-up of another recorder, into this folder")
    a.add_argument("--svg", type=Path, help="write the pages of Radar as SVG and the home screens as PNG into this folder instead. For the website")
    o = a.parse_args()
    android = o.android or Path(os.environ.get("ANDROID_HOME", "")) / "platforms/android-35/android.jar"
    if not android.is_file():
        sys.exit("android.jar not found. Set ANDROID_HOME or use --android.")
    tool = lambda name: o.jdk / "bin" / name if o.jdk else name
    program = None if o.svg else browser(o.browser)
    targets = {"radar": o.radar_pictures or o.radar / "docs/pictures", "drive": o.drive_pictures}
    with tempfile.TemporaryDirectory(prefix="nexus-pictures-", ignore_cleanup_errors=True) as t:
        work = Path(t)
        compile_and_run(o.radar.resolve(), work, tool("java"), tool("javac"), android.resolve())
        if o.recorder:
            from recorder import Recorder
            targets["recorder"] = o.recorder
            drawings = {n: ("recorder", svg) for n, svg in Recorder(o.radar.resolve(), work / "parts").all().items()}
        else:
            import scenes
            drawings = scenes.all(o.radar.resolve(), work / "parts")
            if not o.svg:
                drawings = {n: d for n, d in drawings.items() if n in IN_DOCS}
        to = o.svg or work
        to.mkdir(parents=True, exist_ok=True)
        for name, (_, svg) in drawings.items():
            (to / f"{name}.svg").write_text(svg, encoding="utf-8", newline="\n")
        homes = {} if o.recorder else screens(o, android.resolve(), work, [n for n in HOME if o.svg or n in IN_DOCS])
        for name, picture in homes.items():
            # In all their colours: with fewer of them the soft areas get stripes.
            folder = o.svg or targets["drive"]
            folder.mkdir(parents=True, exist_ok=True)
            picture.save(folder / f"{name}.png", optimize=True)
            print(f"drive: {name}.png")
        if o.svg:
            return print(f"{len(drawings)} drawings")
        for name, picture in photograph(work, list(drawings), program).items():
            to = targets[drawings[name][0]]
            to.mkdir(parents=True, exist_ok=True)
            picture.quantize(256, dither=0).save(to / f"{name}.png", optimize=True)
            print(f"{drawings[name][0]}: {name}.png")


if __name__ == "__main__":
    main()
