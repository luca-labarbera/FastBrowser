"""Check a playing 16:9 test video against the TV's actual compositor bounds."""
import re
import subprocess
import sys

adb = ["adb", "-s", sys.argv[1]]
size = subprocess.check_output(adb + ["shell", "wm", "size"], text=True)
width, height = map(int, re.findall(r"(\d+)x(\d+)", size)[-1])
surfaces = subprocess.check_output(adb + ["shell", "dumpsys", "SurfaceFlinger"], text=True)
layer = re.search(r"\+ BufferLayer \(SurfaceView - dev\.labarbera\.fastbrowser[^\n]*\)(.*?)(?=\n\+ |\Z)", surfaces, re.S)
assert layer, "No video surface: start playback and enter fullscreen first"
bounds = re.search(r"Region VisibleRegion[^\n]*\n\s*\[\s*(\d+),\s*(\d+),\s*(\d+),\s*(\d+)\]", layer[1])
assert bounds, "Video surface bounds missing"
actual = tuple(map(int, bounds.groups()))
assert actual == (0, 0, width, height), f"Video occupies {actual}; expected {(0, 0, width, height)}"
print(f"PASS: video surface covers {width}×{height}")
