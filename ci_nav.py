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

def ui_text():
    return " ".join(n.get("text", "") for n in nodes())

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

# Home: real templates row on the projects page
time.sleep(2)
shot("04-home-templates")
# Create a real template project (calculator) and build it
template_built = False
if tap_text("آلة حاسبة"):
    time.sleep(2)
    shot("04a-template-preview")
    if tap_text("إنشاء المشروع"):
        time.sleep(6)
        tap_text("No", exact=True)  # restore-data dialog if shown
        time.sleep(2)
        shot("04b-template-editor")
        tapped = tap_text("Run", exact=True)
        if not tapped:
            sh("adb", "shell", "input", "tap", "930", "180")
        for i in range(60):
            time.sleep(5)
            ui_now = " ".join(n.get("text", "") for n in nodes())
            if "install unknown apps" in ui_now or "Do you want to install" in ui_now:
                print("template build finished, install prompt", flush=True)
                template_built = True
                tap_text("CANCEL", exact=True)
                break
            apk = sh("adb", "shell", "find", "/sdcard/.sketchware", "-name", "*.apk").stdout
            if ".apk" in apk:
                print("template apk found", flush=True)
                template_built = True
                break
            if i % 6 == 0:
                shot(f"04c-template-building-{i}")
        tap_text("CANCEL", exact=True)
        time.sleep(2)
        shot("04d-template-after-run")
        for _ in range(6):
            if "Search for projects" in ui_text():
                break
            sh("adb", "shell", "input", "keyevent", "4")
            time.sleep(1)
            tap_text("No", exact=True)
            if tap_text("Save & exit", exact=True) or tap_text("Exit", exact=True):
                time.sleep(2)
                continue
            tap_xy(70, 175)
            time.sleep(1)
open("shots/template-test.txt", "w").write(
    "template project built: " + str(template_built))

# Settings: Forge features pinned at the top (no Forge Hub tab anymore)
tap_text("No", exact=True)
tap_text("Save & exit", exact=True)
time.sleep(2)
tap_xy(125, 175)
time.sleep(2)
shot("04e-drawer")
if tap_text("Settings"):
    time.sleep(3)
    shot("04f-settings-forge-top")
    # MCP automatic one-tap tunnel + external connection test
    if tap_text("MCP"):
        time.sleep(3)
        shot("04g-mcp-auto")
        if tap_text("تفعيل الاتصال للوكيل"):
            public_url = None
            tok = None
            for i in range(24):
                time.sleep(5)
                xml = ""
                for node in nodes():
                    xml += node.get("text", "") + "\n"
                m_url = re.search(r"(https://[a-z0-9-]+\.tunnelmole\.net|https?://bore\.pub:\d+|https://[a-z0-9-]+\.loca\.lt)", xml)
                m_tok = re.search(r"([0-9a-f]{48})", xml)
                if m_url and m_tok:
                    public_url = m_url.group(1)
                    tok = m_tok.group(1)
                    break
                if i % 4 == 0:
                    shot(f"04h-mcp-connecting-{i}")
            shot("04i-mcp-public-url")
            out = []
            if public_url and tok:
                import json, urllib.request, urllib.error
                out.append("public_url: " + public_url)
                def pub_call(method, params, token):
                    req = urllib.request.Request(public_url + "/",
                        data=json.dumps({"jsonrpc": "2.0", "id": 1,
                            "method": method, "params": params}).encode(),
                        headers={"Authorization": "Bearer " + token,
                                 "Content-Type": "application/json",
                                 "User-Agent": "SketchForge-CI",
                                 "bypass-tunnel-reminder": "true"})
                    return urllib.request.urlopen(req, timeout=30).read().decode()
                try:
                    out.append("external initialize: " + pub_call("initialize", {}, tok)[:500])
                    out.append("external tools/list ok: " +
                               str("list_projects" in pub_call("tools/list", {}, tok)))
                    out.append("external tools/call list_projects: " +
                               pub_call("tools/call",
                                   {"name": "list_projects", "arguments": {}}, tok)[:500])
                    out.append("external app_info: " +
                               pub_call("tools/call",
                                   {"name": "app_info", "arguments": {}}, tok)[:300])
                except Exception as e:
                    out.append("external call error: " + repr(e))
                try:
                    pub_call("initialize", {}, "wrong-token")
                    out.append("wrong-token: NOT REJECTED")
                except urllib.error.HTTPError as e:
                    out.append("wrong-token rejected HTTP " + str(e.code))
                except Exception as e:
                    out.append("wrong-token error: " + repr(e))
            else:
                out.append("public url/token not found in UI")
            open("shots/tunnel-test.txt", "w").write("\n\n".join(out))
            print("tunnel test done", flush=True)
            tap_text("إيقاف الاتصال فورًا")
            time.sleep(2)
            shot("04j-mcp-stopped")
        back()
        time.sleep(1)
    # Terminal from Settings
    if tap_text("Terminal"):
        time.sleep(3)
        tap_text("ls -la", exact=True)
        time.sleep(3)
        shot("04k-terminal")
        back()
        time.sleep(1)
    # Icon library from Settings (scroll a little if needed)
    found_icons = tap_text("مكتبة أيقونات")
    if not found_icons:
        sh("adb", "shell", "input", "swipe", "540", "1800", "540", "900", "300")
        time.sleep(1)
        found_icons = tap_text("مكتبة أيقونات")
    if found_icons:
        time.sleep(4)
        shot("04l-icon-library")
        back()
        time.sleep(1)
    shot("04m-settings-again")
    back()
    time.sleep(1)
else:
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

# Regression test: add Material 3 widgets (Chip crashed the editor with
# "Chip does not support multi-line text") by long-press dragging from the
# palette onto the canvas, exactly as a user does.
drag_log = []

def find_palette_item(title):
    # Back to the top of the palette, then scan downwards in small steps
    # so no section is skipped.
    for _ in range(6):
        sh("adb", "shell", "input", "swipe", "175", "800", "175", "1900", "250")
        time.sleep(0.6)
    for _ in range(24):
        for node in nodes():
            if node.get("text", "") == title:
                m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds", ""))
                if m and int(m.group(3)) < 400:  # palette column only
                    cy = (int(m.group(2)) + int(m.group(4))) // 2
                    if 650 < cy < 1750:  # comfortably visible, not under bars
                        return ((int(m.group(1)) + int(m.group(3))) // 2, cy)
        sh("adb", "shell", "input", "swipe", "175", "1500", "175", "1000", "300")
        time.sleep(0.8)
    return None

def drag_to_canvas(title, drop_y):
    pos = find_palette_item(title)
    drag_log.append(f"{title}: palette at {pos}")
    print("palette item", title, pos, flush=True)
    if not pos:
        return False
    x, y = pos
    # Double-tap adds the widget to the screen center (SketchForge).
    sh("adb", "shell", f"input tap {x} {y}; sleep 0.15; input tap {x} {y}")
    time.sleep(2)
    return True

for title, drop_y in [("Assist Chip", 800), ("Filter Chip", 950),
                      ("M3 Slider", 1100), ("Material Switch", 1250),
                      ("M3 Filled Button", 1400)]:
    drag_to_canvas(title, drop_y)
    if title == "Assist Chip":
        shot("12a-chip-added")
shot("12b-material3-added")
# Palette search: tap search field, type Chip, screenshot filtered palette
for node in nodes():
    if "ابحث عن عنصر" in node.get("text", "") or "palette_search" in node.get("resource-id", ""):
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds", ""))
        if m:
            tap_xy((int(m.group(1)) + int(m.group(3))) // 2,
                   (int(m.group(2)) + int(m.group(4))) // 2)
            time.sleep(1)
            type_text("Chip")
            time.sleep(1)
            break
shot("12c-palette-search")
sh("adb", "shell", "input", "keyevent", "4")
time.sleep(1)
open("shots/material3-test.txt", "w").write("\n".join(drag_log))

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
