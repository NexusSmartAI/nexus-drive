# Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
# SPDX-License-Identifier: Apache-2.0
"""Makes all pictures of the two README files again, from the present code. One command, no build before it:

    python tools/pictures/make.py

Places, words, colours, icons and the drawing of Radar come from the sources and from the compiled classes of the apps.
What Radar has seen, the camera pictures and all values are made up here. See README.md in this folder.
"""
import argparse
import json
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
    drive_java = DRIVE / "launcher/src/main/java"
    host, core = radar / "radar-host/src/main", radar / "radar-core/src/main/java"
    out, parts = work / "classes", work / "parts"
    out.mkdir()
    parts.mkdir()
    (work / "R.java").write_text(names_of_resources(host / "res"), encoding="utf-8")
    options = ["-nowarn", "-proc:none", "-encoding", "UTF-8", "-d", out, "-cp", android]
    here = HERE / "java/com/hadesvault"
    run(javac, *options, "-sourcepath", drive_java, *sorted((here / "nexusdrive").rglob("*.java")))
    path = os.pathsep.join(map(str, (host / "java", core)))
    run(javac, *options, "-sourcepath", path, work / "R.java", *sorted((here / "radar").rglob("*.java")))
    classes = os.pathsep.join(map(str, (out, android)))
    numbers = json.loads(run(java, "-cp", classes, "com.hadesvault.nexusdrive.home.HomeNumbers", WIDE, HIGH))
    numbers["map"] = json.loads(run(java, "-cp", classes, "com.hadesvault.nexusdrive.map.MapNumbers"))
    big = numbers["window"]["BIG"]
    card = [big[2], big[3] - 64]                # below the names of the two pages
    plain = numbers["plain"]["BIG"]
    card += [plain[2], plain[3] - 64] if plain[2:] != big[2:] else []
    run(java, "-Djava.awt.headless=true", "-cp", classes, "com.hadesvault.radar.car.CarParts",
        host / "res/values", parts, 1096, 540, *card)
    run(java, "-Djava.awt.headless=true", "-cp", classes, "com.hadesvault.radar.ui.LiveParts", host / "res/values", parts, 928, 522, 162, 91, 78, 41)
    return numbers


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
    a.add_argument("--browser", help="Edge, Chrome or Chromium")
    a.add_argument("--recorder", type=Path, help="only the pages for the set-up of another recorder, into this folder")
    a.add_argument("--svg", type=Path, help="write the drawings as SVG into this folder instead, and no pictures. For the website")
    o = a.parse_args()
    android = o.android or Path(os.environ.get("ANDROID_HOME", "")) / "platforms/android-35/android.jar"
    if not android.is_file():
        sys.exit("android.jar not found. Set ANDROID_HOME or use --android.")
    tool = lambda name: o.jdk / "bin" / name if o.jdk else name
    program = None if o.svg else browser(o.browser)
    targets = {"radar": o.radar_pictures or o.radar / "docs/pictures", "drive": o.drive_pictures}
    with tempfile.TemporaryDirectory(prefix="nexus-pictures-", ignore_cleanup_errors=True) as t:
        work = Path(t)
        numbers = compile_and_run(o.radar.resolve(), work, tool("java"), tool("javac"), android.resolve())
        if o.recorder:
            from recorder import Recorder
            targets["recorder"] = o.recorder
            drawings = {n: ("recorder", svg) for n, svg in Recorder(o.radar.resolve(), work / "parts").all().items()}
        else:
            import scenes
            drawings = scenes.all(DRIVE, o.radar.resolve(), work / "parts", numbers)
        to = o.svg or work
        to.mkdir(parents=True, exist_ok=True)
        for name, (_, svg) in drawings.items():
            (to / f"{name}.svg").write_text(svg, encoding="utf-8", newline="\n")
        if o.svg:
            return print(f"{len(drawings)} drawings")
        for name, picture in photograph(work, list(drawings), program).items():
            to = targets[drawings[name][0]]
            to.mkdir(parents=True, exist_ok=True)
            picture.quantize(256, dither=0).save(to / f"{name}.png", optimize=True)
            print(f"{drawings[name][0]}: {name}.png")


if __name__ == "__main__":
    main()
