#!/usr/bin/env python3
"""Acceptance test: MCP add_element/add_block must apply REAL project data.

Creates the «سما AI» chat project through MCP tools only, including legacy
queued specs (forge_elements.json / forge_blocks.json / forge_permissions.json
as written by the old MCP version), opens it in the editor, builds with Run,
installs the built app and screenshots it non-empty.
"""
import json, os, re, subprocess, sys, time, urllib.request
import xml.etree.ElementTree as ET

os.makedirs("shots", exist_ok=True)
results = []
failures = []

def log(msg):
    print(msg, flush=True)
    results.append(msg)

def check(name, cond):
    log(("PASS " if cond else "FAIL ") + name)
    if not cond:
        failures.append(name)

def sh(*args):
    return subprocess.run(args, capture_output=True, text=True)

def shot(name):
    data = subprocess.run(["adb", "exec-out", "screencap", "-p"],
                          capture_output=True).stdout
    open(f"shots/{name}.png", "wb").write(data)
    sh("adb", "shell", "uiautomator", "dump", "/sdcard/ui.xml")
    sh("adb", "pull", "/sdcard/ui.xml", f"shots/{name}.xml")
    log(f"shot {name} {len(data)}")

def nodes():
    sh("adb", "shell", "uiautomator", "dump", "/sdcard/ui.xml")
    sh("adb", "pull", "/sdcard/ui.xml", "/tmp/ui.xml")
    try:
        return list(ET.parse("/tmp/ui.xml").iter("node"))
    except Exception:
        return []

def ui_text():
    return " ".join((n.get("text", "") + " " + n.get("content-desc", ""))
                    for n in nodes())

def tap_text(needle, exact=False):
    for node in nodes():
        label = (node.get("text", "") + " " + node.get("content-desc", "")).strip()
        if (label.lower() == needle.lower()) if exact else (needle.lower() in label.lower()):
            m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds", ""))
            if m:
                x = (int(m.group(1)) + int(m.group(3))) // 2
                y = (int(m.group(2)) + int(m.group(4))) // 2
                log(f"tap {label} {x} {y}")
                sh("adb", "shell", "input", "tap", str(x), str(y))
                return True
    log("not found " + needle)
    return False

def tap_xy(x, y):
    sh("adb", "shell", "input", "tap", str(x), str(y))

def back():
    sh("adb", "shell", "input", "keyevent", "4")
    time.sleep(2)

# ---- launch ----
sh("adb", "shell", "wm", "size", "1080x2400")
log(sh("adb", "install", "-r", "sketchforge.apk").stdout.strip())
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
shot("mcp01-welcome")
if tap_text("View changes"):
    time.sleep(4)
    back()
time.sleep(2)
tap_text("OK", exact=True)
time.sleep(1)
tap_text("ALLOW", exact=True)
time.sleep(2)
shot("mcp02-home")

# ---- Settings -> MCP -> activate ----
tap_xy(125, 175)
time.sleep(2)
check("settings opens", tap_text("Settings"))
time.sleep(3)
shot("mcp03-settings")
check("mcp page opens", tap_text("MCP"))
time.sleep(3)
shot("mcp04-mcp-page")
check("activate tapped", tap_text("تفعيل الاتصال للوكيل"))
tok = None
for i in range(36):
    time.sleep(5)
    m = re.search(r"([0-9a-f]{48})", ui_text())
    if m:
        tok = m.group(1)
        break
check("token shown", tok is not None)
shot("mcp05-mcp-active")

sh("adb", "forward", "tcp:8765", "tcp:8765")

def call(name, args):
    req = urllib.request.Request(
        "http://127.0.0.1:8765/",
        data=json.dumps({"jsonrpc": "2.0", "id": 1, "method": "tools/call",
                         "params": {"name": name, "arguments": args}}).encode(),
        headers={"Authorization": "Bearer " + tok,
                 "Content-Type": "application/json"})
    with urllib.request.urlopen(req, timeout=60) as r:
        d = json.loads(r.read())
    if "error" in d:
        raise RuntimeError(name + ": " + json.dumps(d["error"]))
    return d["result"]["content"][0]["text"]

sc_id = None
if tok:
    out = call("create_project", {"app_name": "سما AI",
                                  "package_name": "com.john.samaai",
                                  "workspace_name": "SamaAI"})
    log(out)
    m = re.search(r"sc_id=(\d+)", out)
    sc_id = m.group(1) if m else None
check("project created via MCP", sc_id is not None)

if sc_id:
    # Legacy queued specs exactly as the old MCP version wrote them for John.
    legacy_elements = [
        ("m3topappbar", "topbar", {"title": "سما AI", "background": "#101114", "textColor": "#F2F2F5"}),
        ("textview", "welcomeTitle", {"text": "مرحبًا، كيف يمكنني مساعدتك؟", "textSize": 24, "textColor": "#F2F2F5", "gravity": "center"}),
        ("textview", "welcomeSub", {"text": "اسألني عن أي شيء، أو جرّب أحد الاقتراحات", "textSize": 14, "textColor": "#9BA0A8", "gravity": "center"}),
        ("m3assistchip", "chip1", {"text": "اشرح لي فكرة ببساطة", "cornerRadius": 16}),
        ("m3assistchip", "chip2", {"text": "اكتب لي قصة قصيرة", "cornerRadius": 16}),
        ("m3assistchip", "chip3", {"text": "ساعدني في التخطيط ليومي", "cornerRadius": 16}),
        ("m3assistchip", "chip4", {"text": "ترجم جملة للإنجليزية", "cornerRadius": 16}),
        ("listview", "messages", {"background": "#101114"}),
        ("m3card", "composerCard", {"background": "#1C1D21", "cornerRadius": 28}),
        ("m3outlinedtextfield", "input", {"hint": "رسالة إلى سما…", "text": "رسالة إلى سما…", "cornerRadius": 24}),
        ("m3fab", "send", {"icon": "send", "background": "#C9A86A", "cornerRadius": 20}),
        ("m3iconbutton", "attach", {"icon": "attach_file"}),
        ("m3iconbutton", "voice", {"icon": "mic"}),
        ("m3iconbutton", "newChat", {"icon": "edit_square"}),
        ("m3switch", "deepThink", {"text": "تفكير عميق"}),
        ("m3progresscircular", "typing", {"visibility": "gone"}),
    ]
    specs = [{"sc_id": sc_id, "screen": "main", "type": t, "id": i,
              "properties": p} for t, i, p in legacy_elements]
    log(call("write_project_file", {"sc_id": sc_id, "path": "forge_elements.json",
                                    "content": json.dumps(specs, ensure_ascii=False)}))
    legacy_blocks = [
        {"sc_id": sc_id, "screen": "main",
         "block": "on send click: add user bubble, clear input, show typing, fakeReply after delay, add assistant bubble, hide typing"},
        {"sc_id": sc_id, "screen": "main",
         "block": "on chip click: set input text to chip text and send"},
        {"sc_id": sc_id, "screen": "main",
         "block": "on newChat click: clear messages and show welcome"},
    ]
    log(call("write_project_file", {"sc_id": sc_id, "path": "forge_blocks.json",
                                    "content": json.dumps(legacy_blocks, ensure_ascii=False)}))
    log(call("write_project_file", {"sc_id": sc_id, "path": "forge_permissions.json",
                                    "content": json.dumps({"permissions": [
                                        "android.permission.INTERNET",
                                        "android.permission.RECORD_AUDIO"]})}))
    # New real tools on top of the legacy queue.
    out = call("add_element", {"sc_id": sc_id, "screen": "main", "type": "textview",
                               "id": "statusLabel",
                               "properties": {"text": "سما جاهزة — ردود محلية تجريبية",
                                              "textSize": 12, "textColor": "#C9A86A",
                                              "gravity": "center"}})
    log(out)
    check("add_element applies real element", "added element statusLabel" in out)
    out = call("add_block", {"sc_id": sc_id, "screen": "main",
                             "event": "initializeLogic",
                             "code": "welcomeSub.setText(\"اسألني عن أي شيء — سما جاهزة\");"})
    log(out)
    check("add_block applies real block", "real block" in out)
    log(call("create_custom_block", {"sc_id": sc_id, "name": "fakeReply",
                                     "spec": "fakeReply %s.question",
                                     "code": "// local demo reply"}))
    out = call("build_project", {"sc_id": sc_id})
    log(out)
    check("pending specs applied", "pending spec(s) applied" in out
          and "(0 pending" not in out)
    files = call("list_project_files", {"sc_id": sc_id})
    log(files)
    check("legacy queue consumed", "forge_elements.json.applied" in files)

# ---- open the project in the editor ----
# Relaunch the main activity directly (back navigation can leave the app).
sh("adb", "shell", "am", "force-stop", "pro.sketchware")
time.sleep(2)
sh("adb", "shell", "am", "start", "-n",
   "pro.sketchware/pro.sketchware.activities.main.activities.MainActivity")
time.sleep(12)
tap_text("Wait", exact=True)
time.sleep(2)
tap_text("OK", exact=True)
time.sleep(1)
tap_text("Projects", exact=True)
time.sleep(2)
shot("mcp06-home-projects")
opened = tap_text("سما AI")
if not opened:
    sh("adb", "shell", "input", "swipe", "540", "1800", "540", "800", "300")
    time.sleep(2)
    shot("mcp06b-home-scrolled")
    opened = tap_text("سما AI")
time.sleep(8)
tap_text("No", exact=True)  # restore-data dialog if shown
time.sleep(3)
shot("mcp07-editor-elements")
text = ui_text()
check("editor opened project", opened)
check("elements visible in editor",
      ("مرحبًا" in text) or ("chip1" in text) or ("welcomeTitle" in text)
      or ("سما" in text))

# ---- build with Run, install, open built app ----
tapped = tap_text("Run", exact=True)
if not tapped:
    tap_xy(930, 180)
installed = False
for i in range(72):
    time.sleep(5)
    text = ui_text()
    if "Do you want to install" in text or "install unknown apps" in text:
        log("install prompt shown")
        shot("mcp08-install-prompt")
        if tap_text("Install", exact=True) or tap_text("INSTALL", exact=True):
            time.sleep(10)
            installed = True
        break
    if i % 6 == 0:
        shot(f"mcp08-building-{i}")
    apk = sh("adb", "shell", "find", "/sdcard/.sketchware", "-name", "*.apk").stdout
    if ".apk" in apk and i > 6:
        log("built apk found: " + apk.strip()[:200])
        # give the installer a chance to appear
        time.sleep(5)
        text = ui_text()
        if "Do you want to install" in text:
            shot("mcp08-install-prompt")
            if tap_text("Install", exact=True) or tap_text("INSTALL", exact=True):
                time.sleep(10)
                installed = True
            break
shot("mcp09-after-run")
if tap_text("Show compile log") or tap_text("Show", exact=True):
    time.sleep(4)
    shot("mcp09b-compile-log")
    log("compile log UI: " + ui_text()[:3000])
log("compile_log file: " + sh("adb", "shell", "cat",
        f"/sdcard/.sketchware/data/{sc_id}/compile_log").stdout[:6000])
log("data dir: " + sh("adb", "shell", "ls", "-la",
        f"/sdcard/.sketchware/data/{sc_id}").stdout[:1000])
pkg = sh("adb", "shell", "pm", "list", "packages", "com.john.samaai").stdout
log("package check: " + pkg.strip())
if "com.john.samaai" not in pkg:
    # Fallback: install the built APK directly.
    apk = sh("adb", "shell", "find", "/sdcard/.sketchware", "-name", "*.apk").stdout
    for line in apk.splitlines():
        line = line.strip()
        if line.endswith(".apk"):
            sh("adb", "pull", line, "/tmp/sama.apk")
            log(sh("adb", "install", "-r", "/tmp/sama.apk").stdout.strip())
            break
    pkg = sh("adb", "shell", "pm", "list", "packages", "com.john.samaai").stdout
check("built app installed", "com.john.samaai" in pkg)

sh("adb", "shell", "am", "start", "-n", "com.john.samaai/.MainActivity")
time.sleep(6)
shot("mcp10-built-app")
text = ui_text()
check("built app page non-empty",
      ("مرحبًا" in text) or ("سما" in text) or ("رسالة" in text))

open("shots/mcp-apply-test.txt", "w").write("\n".join(results))
log("FAILURES: " + json.dumps(failures, ensure_ascii=False))
open("shots/mcp-apply-test.txt", "w").write("\n".join(results))
sys.exit(1 if failures else 0)
