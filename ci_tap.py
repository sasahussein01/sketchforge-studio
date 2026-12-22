#!/usr/bin/env python3
"""Tap the first UI element whose text/content-desc contains the argument."""
import re
import subprocess
import sys
import xml.etree.ElementTree as ET

needle = sys.argv[1].lower()
subprocess.run(["adb", "shell", "uiautomator", "dump", "/sdcard/ui.xml"],
               capture_output=True)
subprocess.run(["adb", "pull", "/sdcard/ui.xml", "/tmp/ui.xml"],
               capture_output=True)
try:
    tree = ET.parse("/tmp/ui.xml")
except Exception as e:
    print("no ui dump:", e)
    sys.exit(1)
for node in tree.iter("node"):
    label = (node.get("text", "") + " " + node.get("content-desc", "")).lower()
    if needle in label:
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds", ""))
        if m:
            x = (int(m.group(1)) + int(m.group(3))) // 2
            y = (int(m.group(2)) + int(m.group(4))) // 2
            print(f"tapping '{label.strip()}' at {x},{y}")
            subprocess.run(["adb", "shell", "input", "tap", str(x), str(y)])
            sys.exit(0)
print("not found:", needle)
sys.exit(1)
