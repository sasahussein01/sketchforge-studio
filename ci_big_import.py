#!/usr/bin/env python3
"""Acceptance test: download a big real Android Studio project ZIP
(Fossify Calendar, open source, many activities/XML layouts/Kotlin),
import it inside SketchForge on the emulator, open it, verify page
navigation + non-empty preview + blocks without crash, build with Run,
and capture real in-app screenshots of every step."""
import os
import re
import subprocess
import time
import urllib.request
import zipfile
import xml.etree.ElementTree as ET

os.makedirs("shots", exist_ok=True)
FAIL = []
ZIP_URL = "https://codeload.github.com/FossifyOrg/Calendar/zip/refs/heads/main"
ZIP_PATH = "big-android-studio.zip"


def sh(*args):
    return subprocess.run(args, capture_output=True, text=True)


def shot(name):
    data = subprocess.run(["adb", "exec-out", "screencap", "-p"],
                          capture_output=True).stdout
    open(f"shots/{name}.png", "wb").write(data)
    sh("adb", "shell", "uiautomator", "dump", "/sdcard/ui.xml")
    sh("adb", "pull", "/sdcard/ui.xml", f"shots/{name}.xml")
    print("shot", name, len(data), flush=True)
    return data


def nodes():
    sh("adb", "shell", "uiautomator", "dump", "/sdcard/ui.xml")
    sh("adb", "pull", "/sdcard/ui.xml", "/tmp/ui.xml")
    try:
        return list(ET.parse("/tmp/ui.xml").iter("node"))
    except Exception:
        return []


def ui_text():
    return "\n".join((n.get("text", "") + " " + n.get("content-desc", ""))
                     for n in nodes())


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


def check(name, cond, detail=""):
    print(("PASS " if cond else "FAIL ") + name + (" " + detail if detail else ""),
          flush=True)
    if not cond:
        FAIL.append(name)


# ------------------------------------------------------------ download
print("downloading", ZIP_URL, flush=True)
urllib.request.urlretrieve(ZIP_URL, ZIP_PATH)
size_mb = os.path.getsize(ZIP_PATH) / 1048576
with zipfile.ZipFile(ZIP_PATH) as z:
    names = z.namelist()
    manifests = [n for n in names if n.endswith("src/main/AndroidManifest.xml")]
    layouts = [n for n in names if "/res/layout/" in n and n.endswith(".xml")]
    sources = [n for n in names if n.endswith((".kt", ".java"))
               and "/src/main/" in n]
    activities = []
    for mf in manifests:
        text = z.read(mf).decode("utf-8", "ignore")
        activities += re.findall(r'<activity[^>]*android:name="([^"]+)"', text)
info = (f"project=FossifyOrg/Calendar zip={size_mb:.1f}MB files={len(names)} "
        f"activities={len(activities)} layouts={len(layouts)} sources={len(sources)}\n"
        f"activities list: {activities}\n")
print(info, flush=True)
open("shots/big-project-info.txt", "w").write(info)
check("big project downloaded", size_mb > 1 and len(activities) >= 3,
      f"{size_mb:.1f}MB activities={len(activities)}")

# ------------------------------------------------------------ device
sh("adb", "shell", "wm", "size", "1080x2400")
print(sh("adb", "install", "-r", "sketchforge.apk").stdout, flush=True)
for perm in ["POST_NOTIFICATIONS", "READ_EXTERNAL_STORAGE",
             "WRITE_EXTERNAL_STORAGE", "READ_MEDIA_IMAGES",
             "READ_MEDIA_VIDEO", "READ_MEDIA_AUDIO"]:
    sh("adb", "shell", "pm", "grant", "pro.sketchware",
       f"android.permission.{perm}")
sh("adb", "shell", "appops", "set", "--uid", "pro.sketchware",
   "MANAGE_EXTERNAL_STORAGE", "allow")
sh("adb", "shell", "appops", "set", "--uid", "pro.sketchware",
   "REQUEST_INSTALL_PACKAGES", "allow")
sh("adb", "push", ZIP_PATH, "/sdcard/Download/big-android-studio.zip")

# Import inside SketchForge
sh("adb", "shell", "am", "start", "-n",
   "pro.sketchware/pro.sketchware.convert.ConvertActivity",
   "--es", "autotest_import", "/sdcard/Download/big-android-studio.zip",
   "--es", "autotest_open", "1")
sc_id = ""
result = ""
for _ in range(90):
    time.sleep(2)
    result = sh("adb", "shell", "cat",
                "/sdcard/SketchForgeExports/convert_import_result.txt").stdout
    if "ok=" in result:
        print(result, flush=True)
        break
check("big import ok", "ok=true" in result)
m = re.search(r"sc_id=(\d+)", result)
sc_id = m.group(1) if m else ""
pages = re.findall(r"صفحة (\S+) ←", result)
print("imported pages:", pages, flush=True)
check("multiple pages imported", len(pages) >= 3, str(pages))
shot("30-big-import")

# Open imported project in design editor (autotest_open)
time.sleep(10)
tap_text("No", exact=True)
time.sleep(3)
shot("31-big-editor-main")
ui = open("shots/31-big-editor-main.xml", encoding="utf-8", errors="ignore").read()
check("preview not empty (main page views visible)",
      ("main.xml" in ui) and len(ui) > 3000)

# Page navigation: open the design drawer (END side) and switch page
navigated = False
for attempt in range(3):
    # bottom page selector (main.xml dropdown) next to Run
    sh("adb", "shell", "input", "tap", "330", "2200")
    time.sleep(2)
    shot("32-big-page-list")
    listing = ui_text()
    print("page list ui:", listing[:1500], flush=True)
    for page in pages[1:]:
        if (page + ".xml") in listing and tap_text(page + ".xml"):
            time.sleep(3)
            shot("33-big-editor-page2")
            navigated = True
            break
        if page in listing and tap_text(page):
            time.sleep(3)
            shot("33-big-editor-page2")
            navigated = True
            break
    if navigated:
        break
    # try tapping the project title / drawer opener at the top
    sh("adb", "shell", "input", "tap", "540", "175")
    time.sleep(2)
check("page navigation to another page", navigated)
# richer preview: open the event page if present
if "event" in pages:
    sh("adb", "shell", "input", "tap", "330", "2200")
    time.sleep(2)
    for _ in range(4):
        if tap_text("event.xml"):
            break
        sh("adb", "shell", "input", "swipe", "540", "1800", "540", "600", "350")
        time.sleep(1)
    time.sleep(3)
    shot("33b-big-editor-event")

# Blocks: Event tab -> onCreate -> logic blocks, must not crash
blocks_ok = False
if tap_text("Event", exact=True):
    time.sleep(3)
    shot("34-big-event-tab")
    for label in ["onCreate", "onStart", "initializeLogic"]:
        if tap_text(label):
            time.sleep(5)
            shot("35-big-blocks")
            pid = sh("adb", "shell", "pidof", "pro.sketchware").stdout.strip()
            blocks_ok = bool(pid)
            break
check("blocks open without crash", blocks_ok)
for _ in range(2):
    sh("adb", "shell", "input", "keyevent", "4")
    time.sleep(1)

# Build imported project with Run
built = False
tap_text("View", exact=True)
time.sleep(2)
shot("36-big-before-run")
if not tap_text("Run", exact=True):
    sh("adb", "shell", "input", "tap", "930", "180")
for i in range(72):
    time.sleep(5)
    ui_now = ui_text()
    if "install unknown apps" in ui_now or "Do you want to install" in ui_now:
        print("build finished, install prompt shown", flush=True)
        built = True
        shot("37-big-build-success")
        tap_text("CANCEL", exact=True)
        break
    if "Show compile log" in ui_now:
        shot("37-big-build-error")
        if tap_text("Show", exact=True):
            time.sleep(3)
            shot("37b-big-compile-log")
            open("shots/big-compile-log.txt", "w").write(ui_text())
            print("compile log:", ui_text()[:3000], flush=True)
        break
    if i % 6 == 0:
        shot(f"37-big-building-{i}")
        print("waiting build...", i, flush=True)
check("imported big project builds", built)
time.sleep(2)
shot("38-big-after-run")

pid = sh("adb", "shell", "pidof", "pro.sketchware").stdout.strip()
log = sh("adb", "logcat", "-d").stdout
open("shots/big-logcat.txt", "w").write(log)
crashes = [l for l in log.splitlines() if "FATAL EXCEPTION" in l]
open("shots/big-crashes.txt", "w").write("\n".join(crashes) or "no crashes found")
check("no crashes", not crashes, "; ".join(crashes[:3]))
check("app still running", bool(pid), pid)

summary = info + f"imported pages={pages}\nFAIL={FAIL}\n"
open("shots/big-import-test.txt", "w").write(summary)
print(summary, flush=True)
raise SystemExit(1 if FAIL else 0)
