package pro.sketchware.convert;

import android.os.Environment;
import android.util.Xml;

import com.besome.sketch.beans.BlockBean;
import com.besome.sketch.beans.ProjectFileBean;
import com.besome.sketch.beans.ViewBean;

import org.xmlpull.v1.XmlPullParser;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import a.a.a.Fx;
import a.a.a.jC;
import a.a.a.jq;
import a.a.a.lC;
import a.a.a.yB;

/**
 * Two-way conversion between Sketchware projects and Android Studio
 * (Gradle) projects.
 *
 * Import: parses an Android Studio project ZIP (manifest, layouts,
 * strings/colors, Java/Kotlin activity sources, resources), creates a
 * real Sketchware project through the app's own data managers
 * (pages, view beans, events and logic blocks), so it opens in the
 * editor and builds with Run. Activity code is converted where it is
 * recognizable (findViewById fields, setText, click listeners,
 * startActivity, Toast, fields); the full original source is kept in
 * the project as Add Source reference and unrecognized statements are
 * preserved as addSourceDirectly blocks in initializeLogic when safe.
 *
 * Export: reads a Sketchware project through the same managers and
 * writes a standard Gradle Android Studio project ZIP: settings and
 * build files, app module, manifest with permissions, layout XML
 * generated from the view beans, Activity Java generated from the
 * logic blocks, resources, images and icon.
 */
public final class StudioConvert {

    private StudioConvert() {
    }

    public static final class Result {
        public boolean ok;
        public String scId = "";
        public String appName = "";
        public String packageName = "";
        public File outFile;
        public final StringBuilder log = new StringBuilder();

        void line(String s) {
            log.append(s).append('\n');
        }
    }

    // ------------------------------------------------------------ utils

    private static File ext(String rel) {
        return new File(Environment.getExternalStorageDirectory(), rel);
    }

    private static String read(File f) throws Exception {
        try (InputStream in = new FileInputStream(f);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toString(StandardCharsets.UTF_8.name());
        }
    }

    private static void write(File f, String content) throws Exception {
        if (f.getParentFile() != null) f.getParentFile().mkdirs();
        try (FileOutputStream out = new FileOutputStream(f)) {
            out.write(content.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static void copy(File src, File dst) throws Exception {
        if (dst.getParentFile() != null) dst.getParentFile().mkdirs();
        try (InputStream in = new FileInputStream(src);
             FileOutputStream out = new FileOutputStream(dst)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        }
    }

    private static void deleteTree(File f) {
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) deleteTree(k);
        }
        f.delete();
    }

    private static List<File> walk(File dir, String suffix) {
        List<File> out = new ArrayList<>();
        File[] kids = dir.listFiles();
        if (kids == null) return out;
        for (File k : kids) {
            if (k.isDirectory()) out.addAll(walk(k, suffix));
            else if (suffix == null || k.getName().endsWith(suffix)) out.add(k);
        }
        return out;
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static String sanitizeId(String s, String fallback) {
        String id = s.replaceAll("[^A-Za-z0-9_]", "_");
        if (id.isEmpty() || Character.isDigit(id.charAt(0))) id = fallback + id;
        return id;
    }

    // ------------------------------------------------------------ import

    public static Result importAndroidStudio(File zipFile) {
        Result r = new Result();
        File tmp = ext(".sketchware/temp/forge_convert_import");
        try {
            deleteTree(tmp);
            tmp.mkdirs();
            unzip(zipFile, tmp);
            File manifest = findManifest(tmp);
            if (manifest == null) {
                r.line("لم أجد AndroidManifest.xml — هل هذا مشروع Android Studio؟");
                return r;
            }
            File module = manifest.getParentFile().getParentFile().getParentFile();
            File mainDir = manifest.getParentFile();
            File resDir = new File(mainDir, "res");
            r.line("وجدت وحدة التطبيق: " + module.getName());

            ManifestInfo mi = parseManifest(manifest);
            String appId = applicationId(module, mi.pkg);
            if (appId == null || appId.isEmpty()) appId = "com.forge.imported";
            Map<String, String> strings = values(resDir, "strings");
            Map<String, String> colors = values(resDir, "colors");
            String appName = resolve(mi.label, strings);
            if (appName == null || appName.isEmpty()) appName = "Imported App";
            r.appName = appName;
            r.packageName = appId;
            r.line("التطبيق: " + appName + " (" + appId + ")");
            r.line("أذونات: " + mi.permissions.size() + "، أنشطة: " + mi.activities.size());

            // Sources
            Map<String, File> sources = new LinkedHashMap<>();
            for (String root : new String[]{"java", "kotlin"}) {
                File dir = new File(mainDir, root);
                for (File f : walk(dir, null)) {
                    String n = f.getName();
                    if (n.endsWith(".java") || n.endsWith(".kt")) {
                        sources.put(n.substring(0, n.lastIndexOf('.')), f);
                    }
                }
            }

            // Pages: launcher first as "main"
            List<ActivityInfo> acts = new ArrayList<>(mi.activities);
            if (acts.isEmpty()) {
                ActivityInfo a = new ActivityInfo();
                a.className = "MainActivity";
                a.launcher = true;
                acts.add(a);
            }
            acts.sort((a, b) -> Boolean.compare(b.launcher, a.launcher));

            String scId = lC.b();
            r.scId = scId;
            HashMap<String, Object> proj = new HashMap<>();
            proj.put("sc_id", scId);
            proj.put("my_app_name", appName);
            proj.put("my_ws_name", sanitizeId(appName.replace(" ", ""), "Imported") + scId);
            proj.put("my_sc_pkg_name", appId);
            proj.put("sc_ver_name", mi.versionName.isEmpty() ? "1.0" : mi.versionName);
            proj.put("sc_ver_code", mi.versionCode.isEmpty() ? "1" : mi.versionCode);
            proj.put("sketchware_ver", "7.0.0");
            int primary = parseColor(colors.get("colorPrimary"), 0xFF1B1B1F);
            int accent = parseColor(colors.get("colorAccent"), 0xFFC8A96A);
            proj.put("color_primary", primary);
            proj.put("color_primary_dark", primary);
            proj.put("color_accent", accent);
            proj.put("color_control_highlight", accent);
            proj.put("color_control_normal", accent);
            proj.put("custom_icon", false);
            lC.a(scId, proj);
            File dataDir = ext(".sketchware/data/" + scId);
            dataDir.mkdirs();
            for (String sub : new String[]{"images", "sounds", "fonts", "icons"}) {
                ext(".sketchware/resources/" + sub + "/" + scId).mkdirs();
            }

            jC.a();
            ArrayList<ProjectFileBean> pages = new ArrayList<>();
            Map<String, String> classToPage = new LinkedHashMap<>();
            for (int i = 0; i < acts.size(); i++) {
                ActivityInfo a = acts.get(i);
                String page = i == 0 ? "main" : pageName(a.className);
                if (classToPage.containsValue(page)) page = page + i;
                classToPage.put(a.className, page);
                pages.add(new ProjectFileBean(0, page));
            }
            a.a.a.hC fileMgr = jC.b(scId, false);
            fileMgr.a(pages);
            fileMgr.b(new ArrayList<>());
            fileMgr.j(); // rebuild xml/java name lists BEFORE writing
            fileMgr.l(); // write the file list (all pages)

            java.util.Set<String> rasterImages = new java.util.HashSet<>();
            File[] resSub = resDir.listFiles();
            if (resSub != null) {
                for (File d : resSub) {
                    if (!d.isDirectory() || !(d.getName().startsWith("drawable")
                            || d.getName().startsWith("mipmap"))) continue;
                    File[] fs = d.listFiles();
                    if (fs == null) continue;
                    for (File f : fs) {
                        String fn = f.getName().toLowerCase(Locale.ROOT);
                        if (fn.endsWith(".png") || fn.endsWith(".jpg")
                                || fn.endsWith(".jpeg") || fn.endsWith(".webp")
                                || fn.endsWith(".gif")) {
                            rasterImages.add(fn.substring(0, fn.lastIndexOf('.')));
                        }
                    }
                }
            }
            a.a.a.eC data = jC.a(scId, false);
            int totalViews = 0;
            int totalBlocks = 0;
            for (int i = 0; i < acts.size(); i++) {
                ActivityInfo a = acts.get(i);
                ProjectFileBean page = pages.get(i);
                File src = sources.get(a.className);
                String code = src != null ? read(src) : "";
                String layoutName = layoutOf(code, a, resDir);
                File layout = new File(resDir, "layout/" + layoutName + ".xml");
                List<ViewBean> beans = new ArrayList<>();
                if (layout.exists()) {
                    beans = parseLayout(layout, strings, colors, rasterImages);
                }
                if (beans.isEmpty()) {
                    beans = fallbackViews(a.className, layoutName);
                    r.line("تنبيه: لا تخطيط XML لصفحة " + page.fileName
                            + " (Compose أو Binding) — أضفت عناصر بديلة ظاهرة في المعاينة");
                }
                for (ViewBean b : beans) data.a(page.getXmlName(), b);
                totalViews += beans.size();
                r.line("صفحة " + page.fileName + " ← " + a.className
                        + " (" + layoutName + ".xml، " + beans.size() + " عنصر)");

                CodeConv conv = convertCode(code, beans, classToPage, appId);
                for (String field : conv.fields) {
                    data.c(page.getJavaName(), 6, field);
                }
                // initializeLogic: permissions + init statements
                ArrayList<BlockBean> init = new ArrayList<>();
                int bid = 1;
                for (String perm : mi.permissions) {
                    String shortPerm = perm.replace("android.permission.", "");
                    BlockBean b = new BlockBean(String.valueOf(bid++),
                            "Permission Command Block: add %m.Permission", " ", "addPermission");
                    b.parameters.add(shortPerm);
                    init.add(b);
                }
                for (String stmt : conv.initStatements) {
                    init.add(addSource(bid++, stmt));
                }
                if (!init.isEmpty()) {
                    chain(init);
                    data.a(page.getJavaName(), "onCreate_initializeLogic", init);
                    totalBlocks += init.size();
                }
                for (Map.Entry<String, List<String>> e : conv.clicks.entrySet()) {
                    ViewBean vb = findBean(beans, e.getKey());
                    if (vb == null) continue;
                    data.a(page.getJavaName(), 1, vb.type, vb.id, "onClick");
                    ArrayList<BlockBean> blocks = new ArrayList<>();
                    int cid = 1;
                    for (String stmt : e.getValue()) blocks.add(addSource(cid++, stmt));
                    if (!blocks.isEmpty()) {
                        chain(blocks);
                        data.a(page.getJavaName(), vb.id + "_onClick", blocks);
                        totalBlocks += blocks.size();
                    }
                }
                // Keep original source as Add Source reference in project
                if (src != null) {
                    write(new File(dataDir, "java/" + src.getName()), code);
                }
            }
            data.j(); // save view + logic files
            fileMgr.j();
            fileMgr.l();
            r.line("بلوكات منطق: " + totalBlocks + " (Add Source + أذونات)");

            // Resources: raster images only. Values/drawable XML from a
            // big project reference external themes/attrs and break the
            // Sketchware build; strings/colors are already resolved into
            // the view beans, and originals stay in the source ZIP.
            r.line("موارد values/drawable XML لم تُنسخ حفاظًا على نجاح البناء");
            int images = copyImages(resDir, scId);
            r.line("صور وموارد منقولة: " + images);
            // Extra java/kotlin classes kept as Add Source files
            int extra = 0;
            for (Map.Entry<String, File> e : sources.entrySet()) {
                File dst = new File(dataDir, "java/" + e.getValue().getName());
                if (!dst.exists()) {
                    write(dst, read(e.getValue()));
                    extra++;
                }
            }
            if (extra > 0) r.line("كلاسات إضافية محفوظة Add Source: " + extra);
            write(new File(dataDir, "forge_import_report.txt"), r.log.toString());
            jC.a();
            r.ok = true;
            r.line("تم الاستيراد بنجاح — افتح المشروع من قائمة المشاريع وابنِه بـ Run");
        } catch (Exception e) {
            r.line("فشل الاستيراد: " + e);
        } finally {
            deleteTree(tmp);
        }
        return r;
    }

    private static BlockBean addSource(int id, String code) {
        BlockBean b = new BlockBean(String.valueOf(id), "add source directly %s.inputOnly",
                " ", "addSourceDirectly");
        b.parameters.add(code);
        return b;
    }

    private static void chain(List<BlockBean> blocks) {
        for (int i = 0; i < blocks.size(); i++) {
            blocks.get(i).nextBlock = i + 1 < blocks.size()
                    ? Integer.parseInt(blocks.get(i + 1).id) : -1;
        }
    }

    private static ViewBean findBean(List<ViewBean> beans, String id) {
        for (ViewBean b : beans) if (id.equals(b.id)) return b;
        return null;
    }

    private static String pageName(String className) {
        String n = className;
        if (n.endsWith("Activity")) n = n.substring(0, n.length() - 8);
        StringBuilder sb = new StringBuilder();
        for (char c : n.toCharArray()) {
            if (Character.isUpperCase(c) && sb.length() > 0) sb.append('_');
            sb.append(Character.toLowerCase(c));
        }
        String page = sanitizeId(sb.toString(), "page");
        return page.isEmpty() ? "page" : page;
    }

    private static void unzip(File zip, File dst) throws Exception {
        String dstPath = dst.getCanonicalPath();
        try (ZipInputStream zis = new ZipInputStream(new FileInputStream(zip))) {
            ZipEntry e;
            byte[] buf = new byte[8192];
            while ((e = zis.getNextEntry()) != null) {
                File out = new File(dst, e.getName());
                if (!out.getCanonicalPath().startsWith(dstPath)) continue;
                if (e.isDirectory()) {
                    out.mkdirs();
                    continue;
                }
                if (out.getParentFile() != null) out.getParentFile().mkdirs();
                try (FileOutputStream fos = new FileOutputStream(out)) {
                    int n;
                    while ((n = zis.read(buf)) > 0) fos.write(buf, 0, n);
                }
            }
        }
    }

    private static File findManifest(File root) {
        File best = null;
        for (File f : walk(root, "AndroidManifest.xml")) {
            String p = f.getPath().replace('\\', '/');
            if (!p.contains("/src/main/")) continue;
            if (p.contains("/app/src/main/")) return f;
            if (best == null) best = f;
        }
        return best;
    }

    private static final class ActivityInfo {
        String className = "";
        boolean launcher;
    }

    private static final class ManifestInfo {
        String pkg = "";
        String label = "";
        String versionName = "";
        String versionCode = "";
        final List<String> permissions = new ArrayList<>();
        final List<ActivityInfo> activities = new ArrayList<>();
    }

    private static ManifestInfo parseManifest(File f) throws Exception {
        ManifestInfo mi = new ManifestInfo();
        XmlPullParser p = Xml.newPullParser();
        try (InputStream in = new FileInputStream(f)) {
            p.setInput(in, "UTF-8");
            ActivityInfo current = null;
            boolean inLauncherFilter = false;
            int ev;
            while ((ev = p.next()) != XmlPullParser.END_DOCUMENT) {
                if (ev == XmlPullParser.START_TAG) {
                    String tag = p.getName();
                    if ("manifest".equals(tag)) {
                        mi.pkg = attr(p, "package");
                        mi.versionName = attr(p, "versionName");
                        mi.versionCode = attr(p, "versionCode");
                    } else if ("uses-permission".equals(tag)) {
                        String name = attr(p, "name");
                        if (!name.isEmpty()) mi.permissions.add(name);
                    } else if ("application".equals(tag)) {
                        mi.label = attr(p, "label");
                    } else if ("activity".equals(tag)) {
                        current = new ActivityInfo();
                        String name = attr(p, "name");
                        if (name.startsWith(".")) name = mi.pkg + name;
                        current.className = name.substring(name.lastIndexOf('.') + 1);
                        mi.activities.add(current);
                    } else if ("action".equals(tag) && current != null) {
                        if ("android.intent.action.MAIN".equals(attr(p, "name"))) {
                            inLauncherFilter = true;
                            current.launcher = true;
                        }
                    }
                } else if (ev == XmlPullParser.END_TAG && "activity".equals(p.getName())) {
                    current = null;
                    inLauncherFilter = false;
                }
            }
        }
        return mi;
    }

    private static String attr(XmlPullParser p, String name) {
        for (int i = 0; i < p.getAttributeCount(); i++) {
            if (name.equals(p.getAttributeName(i))) {
                String v = p.getAttributeValue(i);
                return v == null ? "" : v;
            }
        }
        return "";
    }

    private static String applicationId(File module, String manifestPkg) {
        for (String name : new String[]{"build.gradle", "build.gradle.kts"}) {
            File f = new File(module, name);
            if (!f.exists()) continue;
            try {
                Matcher m = Pattern.compile("applicationId\\s*[=]?\\s*[\"']([^\"']+)[\"']")
                        .matcher(read(f));
                if (m.find()) return m.group(1);
            } catch (Exception ignored) {
            }
        }
        return manifestPkg;
    }

    private static Map<String, String> values(File resDir, String kind) {
        Map<String, String> out = new HashMap<>();
        File dir = new File(resDir, "values");
        File[] files = dir.listFiles();
        if (files == null) return out;
        for (File f : files) {
            if (!f.getName().endsWith(".xml")) continue;
            try {
                XmlPullParser p = Xml.newPullParser();
                try (InputStream in = new FileInputStream(f)) {
                    p.setInput(in, "UTF-8");
                    int ev;
                    String name = null;
                    while ((ev = p.next()) != XmlPullParser.END_DOCUMENT) {
                        if (ev == XmlPullParser.START_TAG && kind.equals(p.getName()
                                .replace("string", "strings").replace("color", "colors"))) {
                            name = attr(p, "name");
                        } else if (ev == XmlPullParser.TEXT && name != null) {
                            out.put(name, p.getText());
                            name = null;
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    private static String resolve(String v, Map<String, String> strings) {
        if (v == null) return "";
        if (v.startsWith("@string/")) {
            String s = strings.get(v.substring(8));
            return s == null ? v.substring(8) : s;
        }
        return v;
    }

    private static int parseColor(String v, int fallback) {
        if (v == null) return fallback;
        try {
            String s = v.trim().replace("#", "");
            long n = Long.parseLong(s, 16);
            if (s.length() == 6) n |= 0xFF000000L;
            return (int) n;
        } catch (Exception e) {
            return fallback;
        }
    }

    private static String layoutOf(String code, ActivityInfo a, File resDir) {
        Matcher m = Pattern.compile("setContentView\\s*\\(\\s*R\\.layout\\.([A-Za-z0-9_]+)")
                .matcher(code);
        if (m.find()) return m.group(1);
        m = Pattern.compile("inflate\\s*\\(\\s*R\\.layout\\.([A-Za-z0-9_]+)").matcher(code);
        if (m.find()) return m.group(1);
        m = Pattern.compile("(\\w+)Binding\\.inflate").matcher(code);
        if (m.find()) {
            String snake = m.group(1).replaceAll("([a-z0-9])([A-Z])", "$1_$2")
                    .toLowerCase(Locale.ROOT);
            if (new File(resDir, "layout/" + snake + ".xml").exists()) return snake;
        }
        for (String guess : new String[]{"activity_main", "main",
                "activity_" + pageName(a.className)}) {
            if (new File(resDir, "layout/" + guess + ".xml").exists()) return guess;
        }
        return "activity_main";
    }

    private static int viewType(String tag) {
        String t = tag.substring(tag.lastIndexOf('.') + 1);
        switch (t) {
            case "LinearLayout": return ViewBean.VIEW_TYPE_LAYOUT_LINEAR;
            case "RelativeLayout": case "FrameLayout": case "ConstraintLayout":
            case "CoordinatorLayout":
                return ViewBean.VIEW_TYPE_LAYOUT_RELATIVE;
            case "ScrollView": case "NestedScrollView":
                return ViewBean.VIEW_TYPE_LAYOUT_VSCROLLVIEW;
            case "HorizontalScrollView": return ViewBean.VIEW_TYPE_LAYOUT_HSCROLLVIEW;
            case "Button": case "MaterialButton": case "AppCompatButton":
                return ViewBean.VIEW_TYPE_WIDGET_BUTTON;
            case "TextView": case "AppCompatTextView":
                return ViewBean.VIEW_TYPE_WIDGET_TEXTVIEW;
            case "EditText": case "TextInputEditText": case "AppCompatEditText":
                return ViewBean.VIEW_TYPE_WIDGET_EDITTEXT;
            case "ImageView": case "AppCompatImageView":
                return ViewBean.VIEW_TYPE_WIDGET_IMAGEVIEW;
            case "WebView": return ViewBean.VIEW_TYPE_WIDGET_WEBVIEW;
            case "ProgressBar": return ViewBean.VIEW_TYPE_WIDGET_PROGRESSBAR;
            case "ListView": return ViewBean.VIEW_TYPE_WIDGET_LISTVIEW;
            case "Spinner": return ViewBean.VIEW_TYPE_WIDGET_SPINNER;
            case "CheckBox": case "MaterialCheckBox":
                return ViewBean.VIEW_TYPE_WIDGET_CHECKBOX;
            case "Switch": case "SwitchCompat": case "MaterialSwitch":
                return ViewBean.VIEW_TYPE_WIDGET_SWITCH;
            case "SeekBar": case "Slider": return ViewBean.VIEW_TYPE_WIDGET_SEEKBAR;
            case "CalendarView": return ViewBean.VIEW_TYPE_WIDGET_CALENDARVIEW;
            case "FloatingActionButton": return ViewBean.VIEW_TYPE_WIDGET_FAB;
            default: return -1;
        }
    }

    private static List<ViewBean> parseLayout(File layout, Map<String, String> strings,
                                              Map<String, String> colors,
                                              java.util.Set<String> rasterImages) throws Exception {
        List<ViewBean> beans = new ArrayList<>();
        Map<String, Integer> counters = new HashMap<>();
        XmlPullParser p = Xml.newPullParser();
        try (InputStream in = new FileInputStream(layout)) {
            p.setInput(in, "UTF-8");
            List<String> stack = new ArrayList<>();
            List<Integer> childCounts = new ArrayList<>();
            boolean rootSeen = false;
            int skipDepth = 0;
            java.util.Set<String> usedIds = new java.util.HashSet<>();
            int ev;
            while ((ev = p.next()) != XmlPullParser.END_DOCUMENT) {
                if (ev == XmlPullParser.START_TAG) {
                    String tag = p.getName();
                    // Data-binding <layout> wrapper is transparent; <data>
                    // sections are skipped entirely.
                    if ("layout".equals(tag)) continue;
                    if ("data".equals(tag) || skipDepth > 0) {
                        skipDepth++;
                        continue;
                    }
                    if (!rootSeen) {
                        rootSeen = true;
                        stack.add("root");
                        childCounts.add(0);
                        continue;
                    }
                    int type = viewType(tag);
                    String parent = stack.get(stack.size() - 1);
                    int index = childCounts.get(childCounts.size() - 1);
                    childCounts.set(childCounts.size() - 1, index + 1);
                    String rawId = attr(p, "id");
                    String id = rawId.replace("@+id/", "").replace("@id/", "");
                    if (type < 0) {
                        // Unknown container/widget: keep as linear layout so
                        // children and structure survive.
                        type = ViewBean.VIEW_TYPE_LAYOUT_LINEAR;
                    }
                    if (id.isEmpty()) {
                        String base = ViewBean.getViewTypeName(type).toLowerCase(Locale.ROOT);
                        int c = counters.getOrDefault(base, 0) + 1;
                        counters.put(base, c);
                        id = base + c;
                    }
                    id = sanitizeId(id, "view");
                    if (!usedIds.add(id)) {
                        int c = 2;
                        while (!usedIds.add(id + c)) c++;
                        id = id + c;
                    }
                    ViewBean b = new ViewBean(id, type);
                    b.parent = parent;
                    b.parentType = parent.equals("root") ? 0 : 0;
                    b.index = index;
                    b.layout.width = dim(attr(p, "layout_width"), -2);
                    b.layout.height = dim(attr(p, "layout_height"), -2);
                    b.layout.marginLeft = dim(attr(p, "layout_marginStart"),
                            dim(attr(p, "layout_marginLeft"), 0));
                    b.layout.marginRight = dim(attr(p, "layout_marginEnd"),
                            dim(attr(p, "layout_marginRight"), 0));
                    b.layout.marginTop = dim(attr(p, "layout_marginTop"), 0);
                    b.layout.marginBottom = dim(attr(p, "layout_marginBottom"), 0);
                    int pad = dim(attr(p, "padding"), 0);
                    b.layout.paddingLeft = dim(attr(p, "paddingStart"), pad);
                    b.layout.paddingRight = dim(attr(p, "paddingEnd"), pad);
                    b.layout.paddingTop = dim(attr(p, "paddingTop"), pad);
                    b.layout.paddingBottom = dim(attr(p, "paddingBottom"), pad);
                    b.layout.orientation = "horizontal".equals(attr(p, "orientation")) ? 0 : 1;
                    String bg = attr(p, "background");
                    if (bg.startsWith("#")) b.layout.backgroundColor = parseColor(bg, 0);
                    else if (bg.startsWith("@color/")) {
                        b.layout.backgroundColor = parseColor(
                                colors.get(bg.substring(7)), 0);
                    }
                    b.text.textColor = 0xFF111111;
                    b.text.hintColor = 0xFF777777;
                    b.text.text = resolve(attr(p, "text"), strings);
                    b.text.hint = resolve(attr(p, "hint"), strings);
                    String size = attr(p, "textSize");
                    if (!size.isEmpty()) b.text.textSize = Math.max(8, dim(size, 14));
                    String tc = attr(p, "textColor");
                    if (tc.startsWith("#")) b.text.textColor = parseColor(tc, 0xFF000000);
                    else if (tc.startsWith("@color/")) {
                        b.text.textColor = parseColor(colors.get(tc.substring(7)), 0xFF000000);
                    }
                    if ("true".equals(attr(p, "checked"))) b.checked = 1;
                    b.image.resName = "";
                    String src = attr(p, "src");
                    if (src.startsWith("@drawable/") || src.startsWith("@mipmap/")) {
                        String rn = src.substring(src.indexOf('/') + 1);
                        // vector/drawable XML is not copied; referencing it
                        // breaks the build, so only keep real raster images
                        if (rasterImages.contains(rn.toLowerCase(Locale.ROOT))) {
                            b.image.resName = rn;
                        }
                    }
                    beans.add(b);
                    stack.add(id);
                    childCounts.add(0);
                } else if (ev == XmlPullParser.END_TAG) {
                    if (skipDepth > 0) {
                        skipDepth--;
                        continue;
                    }
                    if ("layout".equals(p.getName())) continue;
                    if (stack.size() > 1) {
                        stack.remove(stack.size() - 1);
                        childCounts.remove(childCounts.size() - 1);
                    }
                }
            }
        }
        return beans;
    }

    private static int dim(String v, int fallback) {
        if (v == null || v.isEmpty()) return fallback;
        if (v.equals("match_parent") || v.equals("fill_parent")) return -1;
        if (v.equals("wrap_content")) return -2;
        Matcher m = Pattern.compile("(-?\\d+)").matcher(v);
        return m.find() ? Integer.parseInt(m.group(1)) : fallback;
    }

    private static final class CodeConv {
        final List<String> fields = new ArrayList<>();
        final List<String> initStatements = new ArrayList<>();
        final Map<String, List<String>> clicks = new LinkedHashMap<>();
    }

    /**
     * Convert recognizable activity code to Sketchware logic statements.
     * Generated Sketchware activities expose views as fields named by id.
     */
    private static CodeConv convertCode(String code, List<ViewBean> beans,
                                        Map<String, String> classToPage, String appId) {
        CodeConv conv = new CodeConv();
        if (code == null || code.isEmpty()) return conv;
        Matcher fm = Pattern.compile(
                "(?m)^\\s*(?:private|protected|public)\\s+(?:static\\s+)?(?:final\\s+)?"
                        + "(int|long|double|float|boolean|String)\\s+(\\w+)\\s*(=[^;]+)?;")
                .matcher(code);
        while (fm.find()) {
            conv.fields.add("private " + fm.group(1) + " " + fm.group(2)
                    + (fm.group(3) != null ? " " + fm.group(3).trim() : ""));
        }
        // var -> view id from findViewById
        Map<String, String> varToId = new HashMap<>();
        Matcher m = Pattern.compile(
                "(\\w+)\\s*=\\s*(?:\\([^)]*\\)\\s*)?findViewById\\s*\\(\\s*R\\.id\\.(\\w+)\\s*\\)")
                .matcher(code);
        while (m.find()) varToId.put(m.group(1), m.group(2));
        // Kotlin: val x = findViewById<...>(R.id.y)
        m = Pattern.compile(
                "(\\w+)\\s*=\\s*findViewById<[^>]*>\\s*\\(\\s*R\\.id\\.(\\w+)\\s*\\)")
                .matcher(code);
        while (m.find()) varToId.put(m.group(1), m.group(2));

        // Click listeners: var.setOnClickListener { ... } / (v -> { ... })
        m = Pattern.compile("(\\w+)\\.setOnClickListener\\s*\\(").matcher(code);
        while (m.find()) {
            String id = varToId.getOrDefault(m.group(1), m.group(1));
            int brace = code.indexOf('{', m.end());
            if (brace < 0) continue;
            String body = balanced(code, brace);
            List<String> stmts = statements(body, varToId, classToPage);
            if (!stmts.isEmpty()) conv.clicks.put(id, stmts);
        }

        // onCreate body statements (minus setContentView/findViewById/listeners)
        int oc = code.indexOf("onCreate");
        if (oc >= 0) {
            int brace = code.indexOf('{', oc);
            if (brace >= 0) {
                String body = balanced(code, brace);
                body = removeListeners(body);
                for (String stmt : statements(body, varToId, classToPage)) {
                    conv.initStatements.add(stmt);
                }
            }
        }
        return conv;
    }

    private static String balanced(String code, int brace) {
        int depth = 0;
        boolean inStr = false;
        for (int i = brace; i < code.length(); i++) {
            char c = code.charAt(i);
            if (c == '"' && code.charAt(i - 1) != '\\') inStr = !inStr;
            if (inStr) continue;
            if (c == '{') depth++;
            else if (c == '}' && --depth == 0) return code.substring(brace + 1, i);
        }
        return code.substring(brace + 1);
    }

    private static String removeListeners(String body) {
        Matcher m = Pattern.compile("\\w+\\.setOnClickListener\\s*\\(").matcher(body);
        StringBuilder sb = new StringBuilder();
        int last = 0;
        while (m.find()) {
            int brace = body.indexOf('{', m.end());
            if (brace < 0) break;
            String inner = balanced(body, brace);
            int end = brace + inner.length() + 2;
            sb.append(body, last, m.start());
            last = Math.min(end, body.length());
        }
        sb.append(body.substring(last));
        return sb.toString();
    }

    private static List<String> statements(String body, Map<String, String> varToId,
                                           Map<String, String> classToPage) {
        List<String> out = new ArrayList<>();
        for (String raw : body.split(";")) {
            String s = raw.trim();
            if (s.isEmpty()) continue;
            if (s.contains("setContentView") || s.contains("findViewById")
                    || s.startsWith("super.") || s.startsWith("import")
                    || s.contains("setOnClickListener")) continue;
            s = transform(s, varToId, classToPage);
            if (s == null || s.isEmpty()) continue;
            if (!isSafeStatement(s, varToId)) continue;
            out.add(s + ";");
        }
        return out;
    }

    private static String transform(String s, Map<String, String> varToId,
                                    Map<String, String> classToPage) {
        // Intent to another activity -> Sketchware generated class name
        Matcher m = Pattern.compile("new Intent\\s*\\([^,]+,\\s*(\\w+)\\.class\\s*\\)").matcher(s);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String page = classToPage.get(m.group(1));
            String target = page != null
                    ? ProjectFileBean.getActivityName(page) : m.group(1);
            m.appendReplacement(sb, "new Intent(getApplicationContext(), " + target + ".class)");
        }
        m.appendTail(sb);
        s = sb.toString();
        // Kotlin Intent(this, X::class.java)
        m = Pattern.compile("Intent\\s*\\([^,]+,\\s*(\\w+)::class\\.java\\s*\\)").matcher(s);
        sb = new StringBuffer();
        while (m.find()) {
            String page = classToPage.get(m.group(1));
            String target = page != null
                    ? ProjectFileBean.getActivityName(page) : m.group(1);
            m.appendReplacement(sb, "new Intent(getApplicationContext(), " + target + ".class)");
        }
        m.appendTail(sb);
        s = sb.toString();
        for (Map.Entry<String, String> e : varToId.entrySet()) {
            s = s.replaceAll("\\b" + Pattern.quote(e.getKey()) + "\\b", e.getValue());
        }
        s = s.replace("Toast.makeText(this,", "Toast.makeText(getApplicationContext(),");
        // Skip declarations Sketchware cannot host at statement level
        if (s.matches("(?s)(public|private|protected)\\s+.*")) return null;
        return s;
    }

    /**
     * Only keep statements that compile inside Sketchware's generated
     * activity: view setText/setVisibility on known view ids, Toast,
     * Intent/startActivity to known pages, and simple field assignments.
     * Everything else stays preserved in the original source file kept
     * in the project, so big real projects still build without errors.
     */
    private static boolean isSafeStatement(String s, Map<String, String> varToId) {
        if (s.contains("Toast.makeText")) return true;
        if (s.contains("startActivity") && s.contains("Intent")) return true;
        for (String id : varToId.values()) {
            if (s.startsWith(id + ".setText(") || s.startsWith(id + ".setVisibility(")
                    || s.startsWith(id + ".setEnabled(") || s.startsWith(id + ".setChecked(")) {
                return !s.contains("R.") && !s.contains("getString(");
            }
        }
        // simple numeric/string field assignment or increment
        if (s.matches("[A-Za-z_]\\w*\\s*(\\+\\+|--|[+\\-*/]?=\\s*[0-9\"].*)")) {
            return !s.contains("(") || s.contains("Math.");
        }
        return false;
    }

    private static List<ViewBean> fallbackViews(String className, String layoutName) {
        List<ViewBean> beans = new ArrayList<>();
        ViewBean title = new ViewBean("titleText", ViewBean.VIEW_TYPE_WIDGET_TEXTVIEW);
        title.parent = "root";
        title.index = 0;
        title.layout.width = -1;
        title.layout.height = -2;
        title.layout.marginLeft = 16;
        title.layout.marginRight = 16;
        title.layout.marginTop = 20;
        title.text.text = className;
        title.text.textSize = 22;
        title.text.textColor = 0xFF1B1B1F;
        beans.add(title);
        ViewBean note = new ViewBean("noteText", ViewBean.VIEW_TYPE_WIDGET_TEXTVIEW);
        note.parent = "root";
        note.index = 1;
        note.layout.width = -1;
        note.layout.height = -2;
        note.layout.marginLeft = 16;
        note.layout.marginRight = 16;
        note.layout.marginTop = 8;
        note.text.text = "صفحة مستوردة من Android Studio — التخطيط الأصلي "
                + layoutName + " غير XML أو Compose، والسورس الأصلي محفوظ في المشروع";
        note.text.textSize = 15;
        note.text.textColor = 0xFF444444;
        beans.add(note);
        ViewBean btn = new ViewBean("actionButton", ViewBean.VIEW_TYPE_WIDGET_BUTTON);
        btn.parent = "root";
        btn.index = 2;
        btn.layout.width = -1;
        btn.layout.height = -2;
        btn.layout.marginLeft = 16;
        btn.layout.marginRight = 16;
        btn.layout.marginTop = 12;
        btn.layout.backgroundColor = 0xFFC8A96A;
        btn.text.text = "زر تجريبي";
        btn.text.textSize = 16;
        btn.text.textColor = 0xFF2B2118;
        beans.add(btn);
        return beans;
    }

    private static void copyValues(File resDir, File dataDir, Result r) {
        File values = new File(resDir, "values");
        File[] files = values.listFiles();
        if (files == null) return;
        int n = 0;
        for (File f : files) {
            if (!f.getName().endsWith(".xml")) continue;
            try {
                copy(f, new File(dataDir, "files/resource/values/" + f.getName()));
                n++;
            } catch (Exception ignored) {
            }
        }
        if (n > 0) r.line("ملفات values منقولة: " + n);
    }

    private static int copyImages(File resDir, String scId) {
        int n = 0;
        File[] dirs = resDir.listFiles();
        if (dirs == null) return 0;
        for (File dir : dirs) {
            String name = dir.getName();
            if (!dir.isDirectory()) continue;
            if (!(name.startsWith("drawable") || name.startsWith("mipmap")
                    || name.startsWith("raw"))) continue;
            for (File f : walk(dir, null)) {
                String fn = f.getName().toLowerCase(Locale.ROOT);
                if (fn.endsWith(".png") || fn.endsWith(".jpg") || fn.endsWith(".jpeg")
                        || fn.endsWith(".webp") || fn.endsWith(".gif")) {
                    try {
                        copy(f, ext(".sketchware/resources/images/" + scId + "/" + f.getName()));
                        n++;
                    } catch (Exception ignored) {
                    }
                }
                // drawable XML skipped: may reference missing attrs/colors
            }
        }
        return n;
    }

    // ------------------------------------------------------------ export

    public static Result exportAndroidStudio(String scId) {
        Result r = new Result();
        r.scId = scId;
        try {
            HashMap<String, Object> proj = lC.b(scId);
            if (proj == null) {
                r.line("المشروع غير موجود: " + scId);
                return r;
            }
            String appName = yB.c(proj, "my_app_name");
            String pkg = yB.c(proj, "my_sc_pkg_name");
            if (pkg.isEmpty()) pkg = "com.forge.exported";
            r.appName = appName;
            r.packageName = pkg;
            String verName = yB.c(proj, "sc_ver_name");
            String verCode = yB.c(proj, "sc_ver_code");
            if (verName.isEmpty()) verName = "1.0";
            if (verCode.isEmpty()) verCode = "1";

            jC.a();
            ArrayList<ProjectFileBean> pages = jC.b(scId).b();
            if (pages == null || pages.isEmpty()) {
                pages = new ArrayList<>();
                pages.add(new ProjectFileBean(0, "main"));
            }
            a.a.a.eC data = jC.a(scId);

            Map<String, String> files = new LinkedHashMap<>();
            String root = sanitizeId(appName.replace(" ", ""), "App");
            files.put(root + "/settings.gradle",
                    "pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }\n"
                            + "dependencyResolutionManagement { repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS); repositories { google(); mavenCentral() } }\n"
                            + "rootProject.name = \"" + root + "\"\ninclude ':app'\n");
            files.put(root + "/build.gradle",
                    "plugins {\n    id 'com.android.application' version '8.5.2' apply false\n}\n");
            files.put(root + "/gradle.properties",
                    "org.gradle.jvmargs=-Xmx2g\nandroid.useAndroidX=true\nandroid.nonTransitiveRClass=true\n");
            files.put(root + "/app/build.gradle",
                    "plugins { id 'com.android.application' }\n\n"
                            + "android {\n    namespace '" + pkg + "'\n"
                            + "    compileSdk 34\n\n"
                            + "    defaultConfig {\n"
                            + "        applicationId \"" + pkg + "\"\n"
                            + "        minSdk 26\n        targetSdk 34\n"
                            + "        versionCode " + verCode + "\n"
                            + "        versionName \"" + verName + "\"\n    }\n"
                            + "    compileOptions {\n        sourceCompatibility JavaVersion.VERSION_17\n"
                            + "        targetCompatibility JavaVersion.VERSION_17\n    }\n}\n\n"
                            + "dependencies {\n"
                            + "    implementation 'androidx.appcompat:appcompat:1.7.0'\n"
                            + "    implementation 'com.google.android.material:material:1.12.0'\n}\n");

            // Permissions from addPermission blocks
            List<String> permissions = new ArrayList<>();
            for (ProjectFileBean page : pages) {
                for (ArrayList<BlockBean> blocks : data.b(page.getJavaName()).values()) {
                    for (BlockBean b : blocks) {
                        if ("addPermission".equals(b.opCode) && !b.parameters.isEmpty()) {
                            String p = b.parameters.get(0).trim();
                            if (!p.isEmpty() && !p.startsWith("android.permission.")) {
                                p = "android.permission." + p;
                            }
                            if (!permissions.contains(p)) permissions.add(p);
                        }
                    }
                }
            }

            StringBuilder manifest = new StringBuilder();
            manifest.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\">\n");
            for (String p : permissions) {
                manifest.append("    <uses-permission android:name=\"").append(p).append("\" />\n");
            }
            manifest.append("    <application android:label=\"@string/app_name\" android:theme=\"@style/AppTheme\" android:allowBackup=\"true\">\n");
            for (int i = 0; i < pages.size(); i++) {
                ProjectFileBean page = pages.get(i);
                manifest.append("        <activity android:name=\".")
                        .append(page.getActivityName())
                        .append("\" android:exported=\"").append(i == 0).append("\">\n");
                if (i == 0) {
                    manifest.append("            <intent-filter>\n"
                            + "                <action android:name=\"android.intent.action.MAIN\" />\n"
                            + "                <category android:name=\"android.intent.category.LAUNCHER\" />\n"
                            + "            </intent-filter>\n");
                }
                manifest.append("        </activity>\n");
            }
            manifest.append("    </application>\n</manifest>\n");
            files.put(root + "/app/src/main/AndroidManifest.xml", manifest.toString());
            files.put(root + "/app/src/main/res/values/strings.xml",
                    "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<resources>\n    <string name=\"app_name\">"
                            + esc(appName) + "</string>\n</resources>\n");
            files.put(root + "/app/src/main/res/values/themes.xml",
                    "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<resources>\n"
                            + "    <style name=\"AppTheme\" parent=\"Theme.Material3.DayNight.NoActionBar\" />\n</resources>\n");

            int totalViews = 0;
            for (ProjectFileBean page : pages) {
                ArrayList<ViewBean> beans = data.d(page.getXmlName());
                if (beans == null) beans = new ArrayList<>();
                totalViews += beans.size();
                files.put(root + "/app/src/main/res/layout/" + page.fileName + ".xml",
                        layoutXml(beans));
                files.put(root + "/app/src/main/java/" + pkg.replace('.', '/') + "/"
                        + page.getActivityName() + ".java",
                        activityJava(pkg, page, beans, data));
                r.line("صفحة " + page.fileName + ": " + beans.size() + " عنصر");
            }

            // Project values + Add Source java files + images
            File dataDir = ext(".sketchware/data/" + scId);
            File valuesDir = new File(dataDir, "files/resource/values");
            File[] vf = valuesDir.listFiles();
            if (vf != null) {
                for (File f : vf) {
                    if (f.getName().endsWith(".xml")
                            && !f.getName().equals("strings.xml")) {
                        files.put(root + "/app/src/main/res/values/" + f.getName(), read(f));
                    }
                }
            }
            File javaDir = new File(dataDir, "java");
            File[] jf = javaDir.listFiles();
            if (jf != null) {
                for (File f : jf) {
                    if (f.getName().endsWith(".java")) {
                        files.put(root + "/app/src/main/java/" + pkg.replace('.', '/')
                                + "/addsource/" + f.getName(), read(f));
                    }
                }
            }

            File outDir = ext("SketchForgeExports");
            outDir.mkdirs();
            File outZip = new File(outDir, root + "-android-studio.zip");
            try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(outZip))) {
                for (Map.Entry<String, String> e : files.entrySet()) {
                    zos.putNextEntry(new ZipEntry(e.getKey()));
                    zos.write(e.getValue().getBytes(StandardCharsets.UTF_8));
                    zos.closeEntry();
                }
                // images
                File imgDir = ext(".sketchware/resources/images/" + scId);
                File[] imgs = imgDir.listFiles();
                if (imgs != null) {
                    for (File img : imgs) {
                        if (!img.isFile()) continue;
                        zos.putNextEntry(new ZipEntry(root
                                + "/app/src/main/res/drawable/" + img.getName()));
                        try (InputStream in = new FileInputStream(img)) {
                            byte[] buf = new byte[8192];
                            int n;
                            while ((n = in.read(buf)) > 0) zos.write(buf, 0, n);
                        }
                        zos.closeEntry();
                    }
                }
            }
            r.outFile = outZip;
            r.ok = true;
            r.line("تم التصدير: " + pages.size() + " صفحة، " + totalViews
                    + " عنصر، " + permissions.size() + " إذن");
            r.line("الملف: " + outZip.getAbsolutePath());
            jC.a();
        } catch (Exception e) {
            r.line("فشل التصدير: " + e);
        }
        return r;
    }

    private static String layoutXml(List<ViewBean> beans) {
        Map<String, List<ViewBean>> children = new LinkedHashMap<>();
        for (ViewBean b : beans) {
            String parent = b.parent == null ? "root" : b.parent;
            children.computeIfAbsent(parent, k -> new ArrayList<>()).add(b);
        }
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n");
        sb.append("<LinearLayout xmlns:android=\"http://schemas.android.com/apk/res/android\"\n")
                .append("    android:layout_width=\"match_parent\"\n")
                .append("    android:layout_height=\"match_parent\"\n")
                .append("    android:orientation=\"vertical\">\n");
        for (ViewBean b : children.getOrDefault("root", new ArrayList<>())) {
            appendView(sb, b, children, 1);
        }
        sb.append("</LinearLayout>\n");
        return sb.toString();
    }

    private static void appendView(StringBuilder sb, ViewBean b,
                                   Map<String, List<ViewBean>> children, int depth) {
        String ind = "    ".repeat(depth);
        String tag = tagOf(b);
        sb.append(ind).append('<').append(tag).append('\n');
        sb.append(ind).append("    android:id=\"@+id/").append(b.id).append("\"\n");
        sb.append(ind).append("    android:layout_width=\"")
                .append(dimStr(b.layout.width)).append("\"\n");
        sb.append(ind).append("    android:layout_height=\"")
                .append(dimStr(b.layout.height)).append('"');
        if (b.text != null && b.text.text != null && !b.text.text.isEmpty()) {
            sb.append('\n').append(ind).append("    android:text=\"")
                    .append(esc(b.text.text)).append('"');
        }
        if (b.text != null && b.text.hint != null && !b.text.hint.isEmpty()) {
            sb.append('\n').append(ind).append("    android:hint=\"")
                    .append(esc(b.text.hint)).append('"');
        }
        if (b.layout.orientation == 0
                && (b.type == ViewBean.VIEW_TYPE_LAYOUT_LINEAR)) {
            sb.append('\n').append(ind).append("    android:orientation=\"horizontal\"");
        }
        List<ViewBean> kids = children.getOrDefault(b.id, new ArrayList<>());
        if (kids.isEmpty()) {
            sb.append(" />\n");
        } else {
            sb.append(">\n");
            for (ViewBean k : kids) appendView(sb, k, children, depth + 1);
            sb.append(ind).append("</").append(tag).append(">\n");
        }
    }

    private static String tagOf(ViewBean b) {
        if (b.convert != null && b.convert.contains(".")) return b.convert;
        switch (b.type) {
            case ViewBean.VIEW_TYPE_LAYOUT_LINEAR: return "LinearLayout";
            case ViewBean.VIEW_TYPE_LAYOUT_RELATIVE: return "RelativeLayout";
            case ViewBean.VIEW_TYPE_LAYOUT_VSCROLLVIEW: return "ScrollView";
            case ViewBean.VIEW_TYPE_LAYOUT_HSCROLLVIEW: return "HorizontalScrollView";
            case ViewBean.VIEW_TYPE_WIDGET_BUTTON: return "Button";
            case ViewBean.VIEW_TYPE_WIDGET_TEXTVIEW: return "TextView";
            case ViewBean.VIEW_TYPE_WIDGET_EDITTEXT: return "EditText";
            case ViewBean.VIEW_TYPE_WIDGET_IMAGEVIEW: return "ImageView";
            case ViewBean.VIEW_TYPE_WIDGET_WEBVIEW: return "WebView";
            case ViewBean.VIEW_TYPE_WIDGET_PROGRESSBAR: return "ProgressBar";
            case ViewBean.VIEW_TYPE_WIDGET_LISTVIEW: return "ListView";
            case ViewBean.VIEW_TYPE_WIDGET_SPINNER: return "Spinner";
            case ViewBean.VIEW_TYPE_WIDGET_CHECKBOX: return "CheckBox";
            case ViewBean.VIEW_TYPE_WIDGET_SWITCH: return "Switch";
            case ViewBean.VIEW_TYPE_WIDGET_SEEKBAR: return "SeekBar";
            case ViewBean.VIEW_TYPE_WIDGET_CALENDARVIEW: return "CalendarView";
            case ViewBean.VIEW_TYPE_WIDGET_FAB:
                return "com.google.android.material.floatingactionbutton.FloatingActionButton";
            default: return "TextView";
        }
    }

    private static String dimStr(int v) {
        if (v == -1) return "match_parent";
        if (v == -2 || v == 0) return "wrap_content";
        return v + "dp";
    }

    private static String activityJava(String pkg, ProjectFileBean page,
                                       List<ViewBean> beans, a.a.a.eC data) {
        StringBuilder sb = new StringBuilder();
        sb.append("package ").append(pkg).append(";\n\n");
        sb.append("import android.app.Activity;\nimport android.content.Intent;\n")
                .append("import android.os.Bundle;\nimport android.view.View;\n")
                .append("import android.widget.*;\n\n");
        sb.append("public class ").append(page.getActivityName())
                .append(" extends Activity {\n\n");
        for (android.util.Pair<Integer, String> var : data.k(page.getJavaName())) {
            if (var.first == 6) sb.append("    ").append(var.second).append(";\n");
        }
        for (ViewBean b : beans) {
            sb.append("    private ").append(simpleTag(b)).append(' ')
                    .append(b.id).append(";\n");
        }
        sb.append("\n    @Override\n    protected void onCreate(Bundle savedInstanceState) {\n")
                .append("        super.onCreate(savedInstanceState);\n")
                .append("        setContentView(R.layout.").append(page.fileName).append(");\n");
        for (ViewBean b : beans) {
            sb.append("        ").append(b.id).append(" = findViewById(R.id.")
                    .append(b.id).append(");\n");
        }
        String init = blockCode(page, data, "onCreate_initializeLogic");
        if (!init.trim().isEmpty()) sb.append(indent(init)).append('\n');
        for (ViewBean b : beans) {
            String code = blockCode(page, data, b.id + "_onClick");
            if (code.trim().isEmpty()) continue;
            sb.append("        ").append(b.id)
                    .append(".setOnClickListener(v -> {\n")
                    .append(indent(indent(code)))
                    .append("        });\n");
        }
        sb.append("    }\n}\n");
        return sb.toString();
    }

    private static String simpleTag(ViewBean b) {
        String tag = tagOf(b);
        return tag.substring(tag.lastIndexOf('.') + 1);
    }

    private static String blockCode(ProjectFileBean page, a.a.a.eC data, String key) {
        try {
            ArrayList<BlockBean> blocks = data.a(page.getJavaName(), key);
            if (blocks == null || blocks.isEmpty()) return "";
            jq cfg = new jq();
            cfg.sc_id = data.a;
            String code = new Fx(page.getActivityName(), cfg, blocks, false).a();
            // addPermission blocks are manifest-only in exported project
            StringBuilder sb = new StringBuilder();
            for (String line : code.split("\n")) {
                if (line.contains("addPermission")) continue;
                if (line.trim().equals(");")) continue;
                sb.append(line).append('\n');
            }
            return sb.toString();
        } catch (Exception e) {
            return "// blocks: " + key + " (conversion note: " + e.getMessage() + ")\n";
        }
    }

    private static String indent(String code) {
        StringBuilder sb = new StringBuilder();
        for (String line : code.split("\n")) {
            if (!line.trim().isEmpty()) sb.append("        ").append(line.trim()).append('\n');
        }
        return sb.toString();
    }
}
