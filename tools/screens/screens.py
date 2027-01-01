# Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
# SPDX-License-Identifier: Apache-2.0
"""Draws screens of the app on a PC, with its real classes, and lays them beside the samples of the design.

    python tools/screens/screens.py OUT --samples FOLDER --fonts FOLDER --only "1-.*"

It uses the classes of the last debug build (:launcher:testDebugUnitTest or :launcher:assembleDebug). See README.md in this folder.
"""
import argparse
import hashlib
import os
import shutil
import subprocess
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
DRIVE = HERE.parent.parent
ASM = "--add-exports=java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED"


def run(*command):
    done = subprocess.run([str(c) for c in command], capture_output=True, text=True, encoding="utf-8", errors="replace")
    if done.returncode:
        sys.exit(f"{Path(str(command[0])).name} failed:\n{done.stdout[-3000:]}{done.stderr[-9000:]}")


def path(*parts):
    return os.pathsep.join(map(str, parts))


def android(work, java, javac, jar, app):
    """An Android for the PC. Made again only when a shim has changed."""
    sources = sorted((HERE / "shim").rglob("*.java"))
    tool = sorted((HERE / "java/screens").glob("*.java"))
    mark = hashlib.sha256(b"".join(f.read_bytes() for f in sources + tool)).hexdigest()
    done, pc, classes = work / "mark", work / "android.jar", work / "tool"
    if done.is_file() and done.read_text() == mark and pc.is_file():
        return pc, classes
    shutil.rmtree(work, ignore_errors=True)
    fill, shims, empty = work / "fill", work / "shims", work / "empty"
    for f in (fill, shims, empty, classes):
        f.mkdir(parents=True)
    options = ["-nowarn", "-proc:none", "-encoding", "UTF-8"]
    run(javac, *options, ASM, "-d", fill, HERE / "java/screens/Fill.java")
    make = [java, ASM, "-cp", fill, "screens.Fill", jar]
    run(*make, empty, work / "plain.jar")
    both = [f for f in sources + tool if f.name != "Fill.java"]
    # Shims stand in the place of classes of Android, so the compiler must take them first.
    run(javac, *options, "-d", shims, "-cp", path(work / "plain.jar", *app), *both)
    shutil.move(shims / "screens", classes / "screens")
    run(*make, shims, pc)
    done.write_text(mark)
    return pc, classes


def compare(out, samples):
    """Sample, picture and difference side by side, and how far they are apart."""
    from PIL import Image, ImageChops, ImageStat
    for f in sorted(out.glob("*.png")):
        sample = samples / f.name
        if not sample.is_file() or f.name.startswith("beside-"):
            continue
        a, b = Image.open(sample).convert("RGB"), Image.open(f).convert("RGB")
        if a.size != b.size:
            print(f"{f.stem}: sample {a.size}, picture {b.size}")
            continue
        apart = ImageChops.difference(a, b)
        sheet = Image.new("RGB", (a.width * 2, a.height * 2))
        sheet.paste(a, (0, 0))
        sheet.paste(b, (a.width, 0))
        sheet.paste(apart.point(lambda v: min(255, v * 4)), (0, a.height))
        sheet.save(out / f"beside-{f.name}")
        print(f"{f.stem}: mean difference {sum(ImageStat.Stat(apart).mean) / 3:.2f} of 255")


def main():
    home = os.environ.get("JAVA_HOME")
    a = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    a.add_argument("out", type=Path)
    a.add_argument("--only", default=".*", help="pattern of the names")
    a.add_argument("--samples", type=Path, help="pictures with the same names")
    a.add_argument("--fonts", type=Path, help="folder with Roboto-Regular.ttf and Roboto-Medium.ttf")
    a.add_argument("--radar", type=Path, default=DRIVE.parent / "nexus-radar")
    a.add_argument("--android", type=Path, help="android.jar; else platforms/android-35 below ANDROID_HOME")
    a.add_argument("--jdk", type=Path, default=home and Path(home), help="JDK 17 to 23; else JAVA_HOME or the search path")
    o = a.parse_args()
    jar = o.android or Path(os.environ.get("ANDROID_HOME", "")) / "platforms/android-35/android.jar"
    if not jar.is_file():
        sys.exit("android.jar not found. Set ANDROID_HOME or use --android.")
    java, javac = (o.jdk / "bin" / n if o.jdk else n for n in ("java", "javac"))
    built = DRIVE / "launcher/build/intermediates"
    app = [*built.glob("runtime_app_classes_jar/debug/*/classes.jar"),
           *built.glob("compile_and_runtime_not_namespaced_r_class_jar/debug/*/R.jar"),
           *(DRIVE / "build/nexus-radar").glob("*/intermediates/runtime_library_classes_jar/debug/*/classes.jar")]
    if len(app) < 5:
        sys.exit("No debug build found. Run :launcher:testDebugUnitTest first.")
    work = DRIVE / "build/screens"
    pc, tool = android(work, java, javac, jar.resolve(), app)
    shots = work / "shots"
    shutil.rmtree(shots, ignore_errors=True)
    shots.mkdir()
    sources = sorted((HERE / "java/com").rglob("*.java"))
    # A writer of map files that the tests have too.
    sources.append(DRIVE / "launcher/src/test/java/com/hadesvault/nexusdrive/map/MapEncoder.java")
    # What Radar sees, shared with the pictures of the README.
    radar = DRIVE / "tools/pictures/java/com/hadesvault/radar"
    sources += [radar / "PictureWords.java", radar / "car/Examples.java", radar / "car/Loop.java"]
    run(javac, "-nowarn", "-proc:none", "-encoding", "UTF-8", "-d", shots, "-cp", path(pc, tool, *app), *sources)
    names = ";".join(str(f.relative_to(HERE / "java").with_suffix("")).replace(os.sep, ".") for f in sources if f.stem.endswith("Shots") and HERE in f.parents)
    o.out.mkdir(parents=True, exist_ok=True)
    folders = [DRIVE / "launcher/src/main/res", *(o.radar / m / "src/main/res" for m in ("radar-host", "radar-client", "radar-core"))]
    done = subprocess.run([str(java), "-Djava.awt.headless=true", f"-Dfonts={o.fonts or ''}", f"-Donly={o.only}", f"-Dwords={o.radar / 'radar-host/src/main/res/values'}", "-cp", path(shots, tool, *app, pc), "screens.Shots",
                           str(o.out), "com.hadesvault.nexusdrive.R;com.hadesvault.radar.host.R;com.hadesvault.radar.core.R",
                           ";".join(str(f) for f in folders if f.is_dir()), names])
    if o.samples:
        compare(o.out, o.samples)
    sys.exit(done.returncode)


if __name__ == "__main__":
    main()
