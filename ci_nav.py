#!/usr/bin/env python3
import os, re, subprocess, time
import xml.etree.ElementTree as ET

os.makedirs("shots", exist_ok=True)

def sh(*args):
    return subprocess.run(args, capture_output=True, text=True)

def shot(name):
    data = subprocess.run(["adb", "exec-out", "screencap", "-p"],
                          capture_output=True).stdout
    open(f"shots/{name}.png", "wb").write(data)
    sh("adb", "shell", "uiautomator", "dump", "/sdcard/ui.xml")
    sh("adb", "pull", "/sdcard/ui.xml", f"shots/{name}.xml")
    print("shot", name, len(data), flush=True)

def nodes():
    sh("adb", "shell", "uiautomator", "dump", "/sdcard/ui.xml")
    sh("adb", "pull", "/sdcard/ui.xml", "/tmp/ui.xml")
    try:
        return list(ET.parse("/tmp/ui.xml").iter("node"))
    except Exception:
        return []

def tap_text(needle, exact=False):
    for node in nodes():
        label = (node.get("text", "") + " " + node.get("content-desc", "")).strip()
        if (label.lower() == needle.lower()) if exact else (needle.lower() in label.lower()):
            m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds", ""))
            if m:
                x = (int(m.group(1)) + int(m.group(3))) // 2
                y = (int(m.group(2)) + int(m.group(4))) // 2
                print("tap", label, x, y, flush=True)
                sh("adb", "shell", "input", "tap", str(x), str(y))
                return True
    print("not found", needle, flush=True)
    return False

def tap_xy(x, y):
    sh("adb", "shell", "input", "tap", str(x), str(y))

def back():
    sh("adb", "shell", "input", "keyevent", "4")
    time.sleep(2)

def type_text(t):
    sh("adb", "shell", "input", "text", t.replace(" ", "%s"))
    time.sleep(1)

# Launch
sh("adb", "shell", "wm", "size", "1080x2400")
print(sh("adb", "install", "-r", "sketchforge.apk").stdout)
for perm in ["POST_NOTIFICATIONS", "READ_EXTERNAL_STORAGE",
             "WRITE_EXTERNAL_STORAGE", "READ_MEDIA_IMAGES",
             "READ_MEDIA_VIDEO", "READ_MEDIA_AUDIO"]:
    sh("adb", "shell", "pm", "grant", "pro.sketchware",
       f"android.permission.{perm}")
sh("adb", "shell", "appops", "set", "--uid", "pro.sketchware",
   "MANAGE_EXTERNAL_STORAGE", "allow")
sh("adb", "shell", "am", "start", "-n",
   "pro.sketchware/pro.sketchware.activities.main.activities.MainActivity")
time.sleep(16)
tap_text("Wait", exact=True)
time.sleep(2)
shot("01-welcome-sheet")

# Dismiss major-changes sheet (countdown finished by now)
if tap_text("View changes"):
    time.sleep(4)
    shot("02-about-changelog")
    back()
time.sleep(2)
tap_text("OK", exact=True)
time.sleep(1)
tap_text("ALLOW", exact=True)
time.sleep(2)
shot("03-home-projects")

# Forge Hub tab
if tap_text("Forge", exact=True):
    time.sleep(4)
    shot("04-forge-hub")
    back()
time.sleep(1)

# Store tab
if tap_text("Store", exact=True):
    time.sleep(5)
    shot("05-store")
    tap_text("Projects", exact=True)
    time.sleep(2)

# Drawer + settings
tap_xy(125, 175)
time.sleep(2)
shot("06-drawer")
if tap_text("Settings"):
    time.sleep(3)
    shot("07-settings")
    back()
else:
    back()
time.sleep(1)
back()
tap_text("Projects", exact=True)
time.sleep(2)
shot("08-home-again")

# Create a project: FAB bottom-right area, then fill name if a form appears
tap_text("New project")
time.sleep(3)
shot("09-create-project")
# Try typing a project name into first text field
for node in nodes():
    if "EditText" in node.get("class", ""):
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds", ""))
        if m:
            tap_xy((int(m.group(1)) + int(m.group(3))) // 2,
                   (int(m.group(2)) + int(m.group(4))) // 2)
            time.sleep(1)
            type_text("ForgeTest")
            break
shot("10-create-filled")
for label in ["Create", "CREATE", "Save", "Done", "OK"]:
    if tap_text(label, exact=True):
        break
time.sleep(5)
shot("11-after-create")

shot("12-design-editor")
if tap_text("Event", exact=True):
    time.sleep(3)
    shot("13-event-tab")
    # open first event (usually onCreate) to reach logic blocks
    for label in ["onCreate", "onStart", "onResume"]:
        if tap_text(label):
            time.sleep(5)
            shot("14-logic-blocks")
            break
    shot("15-logic-again")
if tap_text("Component", exact=True):
    time.sleep(3)
    shot("16-component-tab")

pid = sh("adb", "shell", "pidof", "pro.sketchware").stdout.strip()
open("shots/pid.txt", "w").write(pid or "NOT RUNNING")
log = sh("adb", "logcat", "-d").stdout
open("shots/logcat.txt", "w").write(log)
crashes = [l for l in log.splitlines() if "FATAL EXCEPTION" in l]
open("shots/crashes.txt", "w").write("\n".join(crashes) or "no crashes found")
print("pid", pid, "crashes", len(crashes))
print(os.listdir("shots"))
