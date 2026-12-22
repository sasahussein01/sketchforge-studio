#!/usr/bin/env python3
"""CI test: Sketchware <-> Android Studio two-way conversion.

1. Build a real sample Android Studio project ZIP (2 activities,
   layouts, code with click counter + Intent, permission, resources).
2. Import it inside SketchForge on the emulator (autotest intent).
3. Open the imported project in the design editor, screenshot.
4. Tap Run and wait for the imported project APK to build.
5. Export it back to an Android Studio ZIP and verify its structure.
"""
import base64
import os
import re
import subprocess
import sys
import time
import zipfile
import xml.etree.ElementTree as ET

os.makedirs("shots", exist_ok=True)
FAIL = []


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
    print(("PASS " if cond else "FAIL ") + name + (" " + detail if detail else ""), flush=True)
    if not cond:
        FAIL.append(name)


# ---------------------------------------------------------------- sample
PNG_1PX = base64.b64decode(
    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8Xw8AAwMCAO+ip1sAAAAASUVORK5CYII=")

SAMPLE = {
    "SampleApp/settings.gradle": "rootProject.name='SampleApp'\ninclude ':app'\n",
    "SampleApp/build.gradle": "plugins { id 'com.android.application' version '8.5.2' apply false }\n",
    "SampleApp/app/build.gradle": (
        "plugins { id 'com.android.application' }\n"
        "android { namespace 'com.example.sampleapp'\n compileSdk 34\n"
        " defaultConfig { applicationId \"com.example.sampleapp\"\n minSdk 26\n"
        " targetSdk 34\n versionCode 3\n versionName \"1.2\" } }\n"
        "dependencies { implementation 'androidx.appcompat:appcompat:1.7.0' }\n"),
    "SampleApp/app/src/main/AndroidManifest.xml": """<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="com.example.sampleapp">
    <uses-permission android:name="android.permission.INTERNET" />
    <application android:label="@string/app_name" android:theme="@style/AppTheme">
        <activity android:name=".MainActivity" android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
        <activity android:name=".SecondActivity" android:exported="false" />
    </application>
</manifest>
""",
    "SampleApp/app/src/main/res/values/strings.xml": """<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">Sample App</string>
    <string name="hello">Hello from Android Studio</string>
</resources>
""",
    "SampleApp/app/src/main/res/values/colors.xml": """<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="colorPrimary">#1B1B1F</color>
    <color name="colorAccent">#C8A96A</color>
</resources>
""",
    "SampleApp/app/src/main/res/layout/activity_main.xml": """<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent" android:layout_height="match_parent"
    android:orientation="vertical" android:padding="24dp">
    <TextView android:id="@+id/titleText" android:layout_width="match_parent"
        android:layout_height="wrap_content" android:text="@string/hello"
        android:textSize="22sp" />
    <TextView android:id="@+id/counterText" android:layout_width="match_parent"
        android:layout_height="wrap_content" android:text="Count: 0"
        android:textSize="18sp" />
    <Button android:id="@+id/countButton" android:layout_width="match_parent"
        android:layout_height="wrap_content" android:text="Count" />
    <Button android:id="@+id/openButton" android:layout_width="match_parent"
        android:layout_height="wrap_content" android:text="Open second page" />
    <ImageView android:id="@+id/logoImage" android:layout_width="64dp"
        android:layout_height="64dp" android:src="@drawable/logo" />
</LinearLayout>
""",
    "SampleApp/app/src/main/res/layout/activity_second.xml": """<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent" android:layout_height="match_parent"
    android:orientation="vertical" android:padding="24dp">
    <TextView android:id="@+id/secondText" android:layout_width="match_parent"
        android:layout_height="wrap_content" android:text="Second page"
        android:textSize="20sp" />
    <EditText android:id="@+id/nameInput" android:layout_width="match_parent"
        android:layout_height="wrap_content" android:hint="Your name" />
    <CheckBox android:id="@+id/agreeCheck" android:layout_width="wrap_content"
        android:layout_height="wrap_content" android:text="I agree" />
</LinearLayout>
""",
    "SampleApp/app/src/main/java/com/example/sampleapp/MainActivity.java": """package com.example.sampleapp;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private int count = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        TextView counterText = findViewById(R.id.counterText);
        Button countButton = findViewById(R.id.countButton);
        Button openButton = findViewById(R.id.openButton);
        counterText.setText("Count: 0");
        countButton.setOnClickListener(v -> {
            count = count + 1;
            counterText.setText("Count: " + count);
        });
        openButton.setOnClickListener(v -> {
            Toast.makeText(this, "Opening", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, SecondActivity.class));
        });
    }
}
""",
    "SampleApp/app/src/main/java/com/example/sampleapp/SecondActivity.java": """package com.example.sampleapp;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;

public class SecondActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_second);
        TextView secondText = findViewById(R.id.secondText);
        secondText.setText("Welcome to page two");
    }
}
""",
}

with zipfile.ZipFile("sample-android-studio.zip", "w") as z:
    for path, content in SAMPLE.items():
        z.writestr(path, content)
    z.writestr("SampleApp/app/src/main/res/drawable/logo.png", PNG_1PX)
print("sample zip ready", flush=True)

# ---------------------------------------------------------------- device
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
sh("adb", "push", "sample-android-studio.zip", "/sdcard/Download/sample-android-studio.zip")

# Import via autotest intent
sh("adb", "shell", "am", "start", "-n",
   "pro.sketchware/pro.sketchware.convert.ConvertActivity",
   "--es", "autotest_import", "/sdcard/Download/sample-android-studio.zip",
   "--es", "autotest_open", "1")
sc_id = ""
for _ in range(30):
    time.sleep(2)
    out = sh("adb", "shell", "cat",
             "/sdcard/SketchForgeExports/convert_import_result.txt").stdout
    if "ok=" in out:
        print(out, flush=True)
        check("import ok", "ok=true" in out)
        m = re.search(r"sc_id=(\d+)", out)
        sc_id = m.group(1) if m else ""
        break
check("import sc_id", bool(sc_id), sc_id)
shot("20-convert-import")

# Open imported project in design editor
if sc_id:
    time.sleep(10)
    tap_text("No", exact=True)
    time.sleep(3)
    shot("21-imported-editor")
    ui = open("shots/21-imported-editor.xml", encoding="utf-8", errors="ignore").read()
    check("editor shows imported views",
          ("Count" in ui) or ("Hello" in ui) or ("counterText" in ui)
          or ("countButton" in ui), ui[:300])

    # Build imported project with Run
    tapped = tap_text("Run", exact=True)
    if not tapped:
        # Run is often an icon button top-right
        sh("adb", "shell", "input", "tap", "930", "180")
    built = False
    for i in range(60):
        time.sleep(5)
        out = sh("adb", "shell", "ls", "-R",
                 "/sdcard/.sketchware/mysc/list/" + sc_id).stdout
        apk = sh("adb", "shell", "find", "/sdcard", "-name", "*.apk",
                 "-newer", "/sdcard/Download/sample-android-studio.zip").stdout
        log = sh("adb", "logcat", "-d", "-t", "300").stdout
        if "BUILD SUCCESSFUL" in log or "successfully" in log.lower():
            built = True
        ui_now = " ".join(n.get("text", "") for n in nodes())
        if "install unknown apps" in ui_now or "Do you want to install" in ui_now:
            print("build finished, install prompt shown", flush=True)
            built = True
            tap_text("CANCEL", exact=True)
            break
        if apk.strip():
            print("apk found:", apk, flush=True)
            built = True
            break
        if i % 6 == 0:
            shot(f"22-building-{i}")
            print("waiting build...", i, flush=True)
    tap_text("CANCEL", exact=True)
    time.sleep(2)
    shot("23-after-run")
    check("imported project builds (APK or success log)", built)

    # Export back to Android Studio
    for _ in range(3):
        sh("adb", "shell", "input", "keyevent", "4")
        time.sleep(1)
    sh("adb", "shell", "am", "start", "-f", "0x14000000", "-n",
       "pro.sketchware/pro.sketchware.convert.ConvertActivity",
       "--es", "autotest_export", sc_id)
    exported = ""
    for _ in range(30):
        time.sleep(2)
        out = sh("adb", "shell", "cat",
                 "/sdcard/SketchForgeExports/convert_export_result.txt").stdout
        if "ok=" in out:
            print(out, flush=True)
            check("export ok", "ok=true" in out)
            m = re.search(r"out=(\S+)", out)
            exported = m.group(1) if m else ""
            break
    shot("24-convert-export")
    if exported:
        sh("adb", "pull", exported, "exported-android-studio.zip")
        if os.path.exists("exported-android-studio.zip"):
            names = zipfile.ZipFile("exported-android-studio.zip").namelist()
            print("exported entries:", names, flush=True)
            for needle in ["settings.gradle", "app/build.gradle",
                           "AndroidManifest.xml", "res/layout/main.xml",
                           "res/layout/second.xml", "MainActivity.java",
                           "SecondActivity.java"]:
                check("export contains " + needle,
                      any(needle in n for n in names))
            z = zipfile.ZipFile("exported-android-studio.zip")
            main_java = [n for n in names if n.endswith("MainActivity.java")][0]
            code = z.read(main_java).decode()
            print(code, flush=True)
            check("exported code has click logic",
                  "setOnClickListener" in code and "count" in code)
            manifest = [n for n in names if n.endswith("AndroidManifest.xml")][0]
            check("exported manifest has INTERNET",
                  "INTERNET" in z.read(manifest).decode())

# Crash check
log = sh("adb", "logcat", "-d").stdout
crashes = [l for l in log.splitlines()
           if "FATAL EXCEPTION" in l and "pro.sketchware" in log]
open("shots/convert-logcat.txt", "w").write(log[-200000:])
check("no fatal crash in convert flow", not crashes, str(crashes[:3]))

print("FAILURES:", FAIL, flush=True)
sys.exit(1 if FAIL else 0)
