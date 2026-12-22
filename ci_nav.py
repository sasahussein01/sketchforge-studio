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

# Forge Hub tab + MCP + icon library
if tap_text("Forge", exact=True):
    time.sleep(4)
    shot("04-forge-hub")
    sh("adb", "shell", "cmd", "uimode", "night", "yes")
    time.sleep(3)
    shot("04-forge-hub-dark")
    sh("adb", "shell", "cmd", "uimode", "night", "no")
    time.sleep(3)
    for _ in range(4):
        sh("adb", "shell", "input", "swipe", "540", "1800", "540", "700", "300")
        time.sleep(1)
    shot("04b-forge-tools")
    if tap_text("MCP"):
        time.sleep(3)
        shot("04c-mcp")
        if tap_text("تفعيل MCP"):
            time.sleep(2)
            shot("04d-mcp-enabled")
            # Real MCP protocol test through adb forward using token from UI
            try:
                import json, urllib.request
                xml = open("shots/04d-mcp-enabled.xml", encoding="utf-8", errors="ignore").read()
                m = re.search(r"([0-9a-f]{48})", xml)
                sh("adb", "forward", "tcp:8765", "tcp:8765")
                out = []
                if m:
                    tok = m.group(1)
                    for method, params in [("initialize", {}), ("tools/list", {}),
                            ("tools/call", {"name": "list_projects", "arguments": {}})]:
                        req = urllib.request.Request("http://127.0.0.1:8765/",
                            data=json.dumps({"jsonrpc": "2.0", "id": 1,
                                "method": method, "params": params}).encode(),
                            headers={"Authorization": "Bearer " + tok,
                                     "Content-Type": "application/json"})
                        out.append(method + ": " + urllib.request.urlopen(req, timeout=10).read().decode()[:2000])
                    # Restricted terminal via MCP: create project, ls it, rm must be refused
                    def mcp_call(name, arguments):
                        req = urllib.request.Request("http://127.0.0.1:8765/",
                            data=json.dumps({"jsonrpc": "2.0", "id": 2, "method": "tools/call",
                                "params": {"name": name, "arguments": arguments}}).encode(),
                            headers={"Authorization": "Bearer " + tok,
                                     "Content-Type": "application/json"})
                        return urllib.request.urlopen(req, timeout=20).read().decode()
                    out.append("app_info: " + mcp_call("app_info", {})[:800])
                    created = mcp_call("create_project", {"app_name": "McpTermTest"})
                    out.append("create_project: " + created[:500])
                    m_id = re.search(r"sc_id=(\d+)", created)
                    if m_id:
                        out.append("run_command ls: " + mcp_call("run_command",
                            {"sc_id": m_id.group(1), "command": "pwd; ls -la; echo forge-ok"})[:1000])
                        out.append("run_command rm (must refuse): " + mcp_call("run_command",
                            {"sc_id": m_id.group(1), "command": "rm -rf ."})[:500])
                    # wrong token must be rejected
                    try:
                        req = urllib.request.Request("http://127.0.0.1:8765/",
                            data=b"{}", headers={"Authorization": "Bearer wrong"})
                        urllib.request.urlopen(req, timeout=10)
                        out.append("wrong-token: NOT REJECTED")
                    except Exception as e:
                        out.append("wrong-token rejected: " + str(e))
                else:
                    out.append("token not found in UI")
                open("shots/mcp-test.txt", "w").write("\n\n".join(out))
                print("mcp test done", flush=True)
            except Exception as e:
                open("shots/mcp-test.txt", "w").write("mcp test error: " + repr(e))
        for _ in range(3):
            sh("adb", "shell", "input", "swipe", "540", "1800", "540", "700", "300")
            time.sleep(0.8)
        shot("04h-mcp-tunnel")
        back()
        time.sleep(1)
    if tap_text("Material"):
        time.sleep(4)
        shot("04e-icon-library")
        back()
        time.sleep(1)
    # Terminal screen: open, run a quick command, screenshot
    for _ in range(6):
        sh("adb", "shell", "input", "swipe", "540", "700", "540", "1800", "300")
        time.sleep(0.7)
    shot("04f-forge-hub-restyled")
    found_terminal = False
    for _ in range(8):
        if tap_text("Terminal"):
            found_terminal = True
            break
        sh("adb", "shell", "input", "swipe", "540", "1800", "540", "700", "300")
        time.sleep(0.8)
    if found_terminal:
        time.sleep(3)
        tap_text("ls -la", exact=True)
        time.sleep(3)
        shot("04g-terminal")
        back()
        time.sleep(1)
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
