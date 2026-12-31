# Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
# SPDX-License-Identifier: Apache-2.0
"""Which drawn pictures there are, and in which project each of them stands. Those of NexusDrive: see HOME in make.py."""
from live import Live
from recorder import Recorder


def all(radar, parts):
    """Name of the file: project and SVG."""
    live = Live(radar, parts)
    return {
        "car-view": ("radar", live.running()),
        "car-alert": ("radar", live.careful()),
        "car-reversing": ("radar", live.reversing()),
        "live-boxes": ("radar", live.pictures()),
        "set-up": ("radar", Recorder(radar, parts).division(True)),
    }
