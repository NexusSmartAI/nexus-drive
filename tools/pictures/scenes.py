# Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
# SPDX-License-Identifier: Apache-2.0
"""Which pictures there are, and in which project each of them stands."""
from home import Home
from live import Live


def all(drive, radar, parts, numbers):
    """Name of the file: project and SVG."""
    home, live = Home(drive, parts, numbers), Live(radar, parts)
    return {
        "car-view": ("radar", live.running()),
        "car-alert": ("radar", live.alert()),
        "live-boxes": ("radar", live.pictures()),
        "home-dark": ("drive", home.draw("dark", False)),
        "home-light": ("drive", home.draw("light", False)),
        "home-360-window": ("drive", home.draw("dark", True)),
    }
