# Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
# SPDX-License-Identifier: Apache-2.0
"""Which pictures there are, and in which project each of them stands."""
from home import Home
from live import Live
from recorder import Recorder


def all(drive, radar, parts, numbers):
    """Name of the file: project and SVG."""
    home, live = Home(drive, parts, numbers), Live(radar, parts)
    return {
        "car-view": ("radar", live.running()),
        "car-alert": ("radar", live.careful()),
        "car-reversing": ("radar", live.reversing()),
        "live-boxes": ("radar", live.pictures()),
        "set-up": ("radar", Recorder(radar, parts).division(True)),
        "home-dark": ("drive", home.draw("dark")),
        "home-map": ("drive", home.draw("dark", seen=None)),
        "home-reversing": ("drive", home.draw("dark", seen="reversing", kmh=4)),
        "home-light": ("drive", home.draw("light")),
        "home-360-window": ("drive", home.draw("dark", window=True)),
    }
