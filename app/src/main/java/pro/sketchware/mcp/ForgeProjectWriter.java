package pro.sketchware.mcp;

import android.graphics.Color;
import android.os.Environment;
import android.view.Gravity;

import com.besome.sketch.beans.BlockBean;
import com.besome.sketch.beans.ProjectFileBean;
import com.besome.sketch.beans.ViewBean;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import a.a.a.jC;
import pro.sketchware.material3.Material3Widgets;

/**
 * Applies MCP element/block specs to a project's REAL Sketchware data
 * (view beans + logic blocks through the app's own data managers, the
 * same path ForgeTemplates and the Android Studio importer use), so
 * elements appear in the editor canvas and in the built app.
 *
 * Older versions only queued specs in forge_elements.json /
 * forge_blocks.json; {@link #applyPending(String)} migrates those queued
 * specs into real project data once, when the project is opened.
 */
public final class ForgeProjectWriter {

    private ForgeProjectWriter() {}

    private static File dataDir(String scId) {
        return new File(Environment.getExternalStorageDirectory(),
                ".sketchware/data/" + scId);
    }

    private static String read(File f) throws Exception {
        try (FileInputStream in = new FileInputStream(f)) {
            byte[] buf = new byte[(int) Math.min(f.length(), 2_000_000)];
            int n = in.read(buf);
            return new String(buf, 0, Math.max(0, n), StandardCharsets.UTF_8);
        }
    }

    private static void write(File f, String content) throws Exception {
        if (f.getParentFile() != null) f.getParentFile().mkdirs();
        try (FileOutputStream out = new FileOutputStream(f)) {
            out.write(content.getBytes(StandardCharsets.UTF_8));
        }
    }

    /** Loaded project handles: page list + file manager + data manager. */
    private static final class Project {
        ArrayList<ProjectFileBean> pages;
        a.a.a.hC fileMgr;
        a.a.a.eC data;

        ProjectFileBean page(String screen) {
            String name = screen == null || screen.isEmpty() ? "main" : screen;
            for (ProjectFileBean p : pages) if (p.fileName.equals(name)) return p;
            return null;
        }
    }

    private static Project load(String scId) {
        jC.a();
        Project pr = new Project();
        pr.fileMgr = jC.b(scId);
        pr.pages = pr.fileMgr.b();
        if (pr.pages == null) pr.pages = new ArrayList<>();
        pr.data = jC.a(scId);
        return pr;
    }

    private static void save(Project pr) {
        pr.data.j();
        pr.fileMgr.j();
        pr.fileMgr.l();
        jC.a(); // force editor/managers to reload fresh data
    }

    /** Ensures the project has at least a main page; returns page count. */
    public static synchronized int ensureMainPage(String scId) {
        Project pr = load(scId);
        if (pr.pages.isEmpty()) {
            pr.pages.add(new ProjectFileBean(0, "main"));
            pr.fileMgr.a(pr.pages);
            pr.fileMgr.b(new ArrayList<>());
            pr.fileMgr.j();
            pr.fileMgr.l();
        }
        int n = pr.pages.size();
        jC.a();
        return n;
    }

    private static ProjectFileBean ensurePage(Project pr, String screen) {
        String name = screen == null || screen.isEmpty() ? "main" : screen;
        ProjectFileBean p = pr.page(name);
        if (p == null) {
            p = new ProjectFileBean(0, name);
            pr.pages.add(p);
            pr.fileMgr.a(pr.pages);
            pr.fileMgr.j();
            pr.fileMgr.l();
        }
        return p;
    }

    // ---------- elements ----------

    private static String norm(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    private static Material3Widgets.Spec m3Spec(String type) {
        String n = norm(type);
        for (Material3Widgets.Spec s : Material3Widgets.SPECS) {
            if (norm(s.typeName).equals(n) || norm(s.title).equals(n)) return s;
        }
        // Friendly aliases used by agents (m3card, m3fab, m3switch, ...)
        Map<String, String> alias = new HashMap<>();
        alias.put("m3card", "M3FilledCard");
        alias.put("card", "M3FilledCard");
        alias.put("m3fab", "M3Fab");
        alias.put("m3switch", "MaterialSwitch");
        alias.put("m3button", "M3FilledButton");
        alias.put("m3chip", "M3AssistChip");
        alias.put("m3assistchip", "M3AssistChip");
        alias.put("m3filterchip", "M3FilterChip");
        alias.put("m3outlinedtextfield", "M3TextFieldOutlined");
        alias.put("m3filledtextfield", "M3TextFieldFilled");
        alias.put("m3textfield", "M3TextFieldOutlined");
        alias.put("m3topappbar", "M3TopAppBar");
        alias.put("m3iconbutton", "M3IconButton");
        alias.put("m3progresscircular", "M3CircularProgress");
        alias.put("m3circularprogress", "M3CircularProgress");
        alias.put("m3linearprogress", "M3LinearProgress");
        alias.put("m3searchbar", "M3SearchBar");
        alias.put("m3slider", "M3Slider");
        alias.put("m3checkbox", "MaterialCheckbox");
        alias.put("m3radio", "MaterialRadioButton");
        alias.put("m3divider", "M3Divider");
        alias.put("m3badge", "M3Badge");
        alias.put("m3tabs", "M3Tabs");
        alias.put("m3navbar", "M3NavigationBar");
        alias.put("m3navigationbar", "M3NavigationBar");
        String target = alias.get(n);
        if (target != null) {
            for (Material3Widgets.Spec s : Material3Widgets.SPECS) {
                if (s.typeName.equals(target)) return s;
            }
        }
        return null;
    }

    private static int classicType(String type) {
        switch (norm(type)) {
            case "button": return ViewBean.VIEW_TYPE_WIDGET_BUTTON;
            case "textview": case "text": case "label":
                return ViewBean.VIEW_TYPE_WIDGET_TEXTVIEW;
            case "edittext": case "input": case "textfield":
                return ViewBean.VIEW_TYPE_WIDGET_EDITTEXT;
            case "imageview": case "image": return ViewBean.VIEW_TYPE_WIDGET_IMAGEVIEW;
            case "webview": return ViewBean.VIEW_TYPE_WIDGET_WEBVIEW;
            case "progressbar": return ViewBean.VIEW_TYPE_WIDGET_PROGRESSBAR;
            case "listview": case "list": return ViewBean.VIEW_TYPE_WIDGET_LISTVIEW;
            case "spinner": return ViewBean.VIEW_TYPE_WIDGET_SPINNER;
            case "checkbox": return ViewBean.VIEW_TYPE_WIDGET_CHECKBOX;
            case "switch": return ViewBean.VIEW_TYPE_WIDGET_SWITCH;
            case "seekbar": case "slider": return ViewBean.VIEW_TYPE_WIDGET_SEEKBAR;
            case "calendarview": return ViewBean.VIEW_TYPE_WIDGET_CALENDARVIEW;
            case "fab": return ViewBean.VIEW_TYPE_WIDGET_FAB;
            case "linearlayout": case "layout": return ViewBean.VIEW_TYPE_LAYOUT_LINEAR;
            case "relativelayout": return ViewBean.VIEW_TYPE_LAYOUT_RELATIVE;
            case "scrollview": case "vscrollview": return ViewBean.VIEW_TYPE_LAYOUT_VSCROLLVIEW;
            case "hscrollview": return ViewBean.VIEW_TYPE_LAYOUT_HSCROLLVIEW;
            default: return -1;
        }
    }

    private static int parseColor(Object v, int fallback) {
        if (v instanceof Number) return ((Number) v).intValue();
        if (v instanceof String) {
            String s = ((String) v).trim();
            try {
                if (s.startsWith("#") && s.length() == 7) {
                    return Color.parseColor("#FF" + s.substring(1));
                }
                return Color.parseColor(s);
            } catch (Exception ignored) {}
        }
        return fallback;
    }

    private static int dim(Object v, int fallback) {
        if (v instanceof Number) return ((Number) v).intValue();
        if (v instanceof String) {
            String s = ((String) v).trim().toLowerCase(Locale.ROOT);
            if (s.equals("match_parent") || s.equals("fill_parent")) return -1;
            if (s.equals("wrap_content")) return -2;
            try { return Integer.parseInt(s.replace("dp", "")); }
            catch (Exception ignored) {}
        }
        return fallback;
    }

    /** Sets an inject attribute, replacing any existing one (no duplicates). */
    private static String setInjectAttr(String inject, String attr, String value) {
        String line = attr + "=\"" + value + "\"";
        if (inject == null || inject.isEmpty()) return line;
        String[] lines = inject.split("\n");
        StringBuilder out = new StringBuilder();
        boolean replaced = false;
        for (String l : lines) {
            if (l.trim().startsWith(attr + "=")) {
                if (!replaced) {
                    out.append(out.length() > 0 ? "\n" : "").append(line);
                    replaced = true;
                }
            } else if (!l.trim().isEmpty()) {
                out.append(out.length() > 0 ? "\n" : "").append(l);
            }
        }
        if (!replaced) out.append(out.length() > 0 ? "\n" : "").append(line);
        return out.toString();
    }

    private static void applyProperties(ViewBean b, JSONObject p) {
        if (p == null) return;
        String text = p.optString("text", "");
        if (text.isEmpty()) text = p.optString("title", "");
        if (text.isEmpty()) text = p.optString("label", "");
        if (!text.isEmpty()) b.text.text = text;
        if (p.has("hint")) b.text.hint = p.optString("hint");
        if (p.has("textSize")) b.text.textSize = dim(p.opt("textSize"), b.text.textSize);
        if (p.has("textColor")) b.text.textColor = parseColor(p.opt("textColor"), b.text.textColor);
        if (p.has("hintColor")) b.text.hintColor = parseColor(p.opt("hintColor"), b.text.hintColor);
        if (p.has("background")) {
            b.layout.backgroundColor = parseColor(p.opt("background"), b.layout.backgroundColor);
        }
        if (p.has("backgroundColor")) {
            b.layout.backgroundColor = parseColor(p.opt("backgroundColor"), b.layout.backgroundColor);
        }
        if (p.has("width")) b.layout.width = dim(p.opt("width"), b.layout.width);
        if (p.has("height")) b.layout.height = dim(p.opt("height"), b.layout.height);
        if (p.has("margin")) {
            int m = dim(p.opt("margin"), 8);
            b.layout.marginLeft = b.layout.marginRight = m;
            b.layout.marginTop = b.layout.marginBottom = m;
        }
        if (p.has("marginLeft")) b.layout.marginLeft = dim(p.opt("marginLeft"), b.layout.marginLeft);
        if (p.has("marginRight")) b.layout.marginRight = dim(p.opt("marginRight"), b.layout.marginRight);
        if (p.has("marginTop")) b.layout.marginTop = dim(p.opt("marginTop"), b.layout.marginTop);
        if (p.has("marginBottom")) b.layout.marginBottom = dim(p.opt("marginBottom"), b.layout.marginBottom);
        if (p.has("padding")) {
            int pad = dim(p.opt("padding"), 8);
            b.layout.paddingLeft = b.layout.paddingRight = pad;
            b.layout.paddingTop = b.layout.paddingBottom = pad;
        }
        String gravity = p.optString("gravity", "");
        if (gravity.equals("center")) b.layout.gravity = Gravity.CENTER;
        else if (gravity.equals("start") || gravity.equals("left")) b.layout.gravity = Gravity.START;
        else if (gravity.equals("end") || gravity.equals("right")) b.layout.gravity = Gravity.END;
        if (p.has("checked")) b.checked = p.optBoolean("checked") ? 1 : 0;
        if (p.has("progress")) b.progress = dim(p.opt("progress"), b.progress);
        String inject = b.inject == null ? "" : b.inject;
        if (p.has("cornerRadius")) {
            int r = dim(p.opt("cornerRadius"), 16);
            boolean card = b.convert != null && b.convert.contains("MaterialCardView");
            inject = setInjectAttr(inject,
                    card ? "app:cardCornerRadius" : "app:cornerRadius", r + "dp");
        }
        String icon = p.optString("icon", "");
        if (!icon.isEmpty()) {
            String drawable = iconDrawable(icon);
            if (drawable != null) {
                boolean fab = b.convert != null && b.convert.contains("FloatingActionButton");
                inject = setInjectAttr(inject,
                        fab ? "app:srcCompat" : "app:icon", drawable);
            }
        }
        String visibility = p.optString("visibility", "");
        if (visibility.equals("gone") || visibility.equals("invisible")) {
            inject = setInjectAttr(inject, "android:visibility", visibility);
        }
        if (p.has("inject")) {
            for (String l : p.optString("inject").split("\n")) {
                int eq = l.indexOf('=');
                if (eq > 0) {
                    String v = l.substring(eq + 1).trim().replaceAll("^\"|\"$", "");
                    inject = setInjectAttr(inject, l.substring(0, eq).trim(), v);
                }
            }
        }
        b.inject = inject;
    }

    private static String iconDrawable(String icon) {
        switch (norm(icon)) {
            case "send": return "@android:drawable/ic_menu_send";
            case "mic": case "voice": return "@android:drawable/ic_btn_speak_now";
            case "attachfile": case "attach": return "@android:drawable/ic_menu_add";
            case "add": case "plus": return "@android:drawable/ic_input_add";
            case "edit": case "editsquare": case "newchat":
                return "@android:drawable/ic_menu_edit";
            case "search": return "@android:drawable/ic_menu_search";
            case "settings": return "@android:drawable/ic_menu_preferences";
            case "delete": return "@android:drawable/ic_menu_delete";
            case "share": return "@android:drawable/ic_menu_share";
            case "back": return "@android:drawable/ic_menu_revert";
            default: return null;
        }
    }

    private static ViewBean makeBean(String type, String id, JSONObject props) throws Exception {
        ViewBean b;
        Material3Widgets.Spec spec = m3Spec(type);
        if (spec != null) {
            b = spec.createBean();
        } else {
            int classic = classicType(type);
            if (classic < 0) throw new Exception("unknown element type: " + type
                    + " (use a Material 3 type like M3FilledButton/M3AssistChip"
                    + " or a classic type like textview/edittext/button/listview)");
            b = new ViewBean(id, classic);
            b.layout.width = -1;
            b.layout.height = classic == ViewBean.VIEW_TYPE_WIDGET_LISTVIEW ? 320 : -2;
            b.layout.marginLeft = 16;
            b.layout.marginRight = 16;
            b.layout.marginTop = 8;
            b.layout.marginBottom = 8;
            b.layout.paddingLeft = 12;
            b.layout.paddingRight = 12;
            b.layout.paddingTop = 10;
            b.layout.paddingBottom = 10;
            b.text.textSize = 16;
            b.text.textColor = 0xFFF2F2F5;
            b.text.hintColor = 0xFF9BA0A8;
        }
        b.id = id;
        applyProperties(b, props);
        // Sanitize known-invalid inject attrs from older specs so the
        // built app links: TextInputLayout hint is android:hint, and
        // Material progress indicators have no app:indeterminate attr.
        if (b.inject != null) {
            b.inject = b.inject.replace("app:hint=", "android:hint=")
                    .replaceAll("(?m)^app:indeterminate=\"[^\"]*\"\n?", "");
        }
        if (props != null && props.has("hint")
                && b.convert != null && b.convert.contains("TextInputLayout")) {
            b.inject = setInjectAttr(b.inject, "android:hint", props.optString("hint"));
        }
        return b;
    }

    private static String sanitizeId(String id, String fallback) {
        String s = id == null ? "" : id.trim().replaceAll("[^A-Za-z0-9_]", "_");
        if (s.isEmpty() || Character.isDigit(s.charAt(0))) s = fallback;
        return s;
    }

    /**
     * Material 3 elements need the AppCompat/Material library enabled in
     * the project, otherwise the built app fails with missing style/attr
     * resource errors. Enable it (dark theme) like the library manager UI.
     */
    private static void enableMaterial3(String scId) {
        try {
            com.besome.sketch.beans.ProjectLibraryBean bean = jC.c(scId).c();
            if (bean == null) {
                bean = new com.besome.sketch.beans.ProjectLibraryBean(
                        com.besome.sketch.beans.ProjectLibraryBean.PROJECT_LIB_TYPE_COMPAT);
            }
            bean.useYn = com.besome.sketch.beans.ProjectLibraryBean.LIB_USE_Y;
            if (bean.configurations == null) bean.configurations = new HashMap<>();
            bean.configurations.put("material3", true);
            if (!bean.configurations.containsKey("theme")) {
                bean.configurations.put("theme", "Dark");
            }
            jC.c(scId).b(bean);
            jC.c(scId).k();
        } catch (Exception e) {
            android.util.Log.w("ForgeMCP", "enableMaterial3 failed: " + e.getMessage());
        }
    }

    /** Adds (or updates) one real element on a screen. Returns a summary. */
    public static synchronized String addElement(String scId, JSONObject spec) throws Exception {
        Project pr = load(scId);
        String screen = spec.optString("screen", "main");
        ProjectFileBean page = ensurePage(pr, screen);
        String type = spec.optString("type", "textview");
        String id = sanitizeId(spec.optString("id", ""), "view" + System.currentTimeMillis() % 100000);
        JSONObject props = spec.optJSONObject("properties");
        ArrayList<ViewBean> beans = pr.data.d(page.getXmlName());
        if (beans == null) beans = new ArrayList<>();
        ViewBean existing = null;
        for (ViewBean b : beans) if (id.equals(b.id)) existing = b;
        if (existing != null) {
            applyProperties(existing, props);
            save(pr);
            return "updated element " + id + " (" + type + ") on " + page.fileName
                    + " — visible in the editor now";
        }
        ViewBean bean = makeBean(type, id, props);
        if (m3Spec(type) != null) enableMaterial3(scId);
        String parent = props == null ? "" : props.optString("parent", "");
        ViewBean parentBean = null;
        for (ViewBean b : beans) if (b.id.equals(parent)) parentBean = b;
        if (parentBean != null) {
            bean.parent = parent;
            bean.parentType = parentBean.type;
        } else {
            bean.parent = "root";
            bean.parentType = 0;
        }
        bean.index = beans.size();
        pr.data.a(page.getXmlName(), bean);
        save(pr);
        return "added element " + id + " (" + type + ") on " + page.fileName
                + " — visible in the editor now";
    }

    // ---------- blocks ----------

    private static BlockBean addSource(String code) {
        BlockBean b = new BlockBean("1", "add source directly %s.inputOnly",
                " ", "addSourceDirectly");
        b.parameters.add(code);
        return b;
    }

    private static BlockBean permissionBlock(String shortPerm) {
        BlockBean b = new BlockBean("1", "Permission Command Block: add %m.Permission",
                " ", "addPermission");
        b.parameters.add(shortPerm);
        return b;
    }

    /** Appends blocks to an event, skipping exact duplicates, renumbering. */
    private static int appendBlocks(Project pr, ProjectFileBean page,
                                    String eventKey, List<BlockBean> fresh) {
        Map<String, ArrayList<BlockBean>> events = pr.data.b(page.getJavaName());
        ArrayList<BlockBean> existing = events == null ? null : events.get(eventKey);
        ArrayList<BlockBean> all = existing == null
                ? new ArrayList<>() : new ArrayList<>(existing);
        int added = 0;
        for (BlockBean f : fresh) {
            boolean dup = false;
            for (BlockBean e : all) {
                if (String.valueOf(e.opCode).equals(f.opCode)
                        && e.parameters.equals(f.parameters)) dup = true;
            }
            if (!dup) {
                all.add(f);
                added++;
            }
        }
        for (int i = 0; i < all.size(); i++) {
            all.get(i).id = String.valueOf(i + 1);
            all.get(i).nextBlock = i + 1 < all.size() ? i + 2 : -1;
        }
        if (!all.isEmpty()) pr.data.a(page.getJavaName(), eventKey, all);
        return added;
    }

    private static void registerClick(Project pr, ProjectFileBean page, String viewId) {
        Map<String, ArrayList<BlockBean>> events = pr.data.b(page.getJavaName());
        if (events != null && events.containsKey(viewId + "_onClick")) return;
        ArrayList<ViewBean> beans = pr.data.d(page.getXmlName());
        if (beans != null) {
            for (ViewBean b : beans) {
                if (viewId.equals(b.id)) {
                    pr.data.a(page.getJavaName(), 1, b.type, b.id, "onClick");
                    return;
                }
            }
        }
    }

    private static boolean eventCodeContains(Project pr, ProjectFileBean page,
                                             String eventKey, String needle) {
        Map<String, ArrayList<BlockBean>> events = pr.data.b(page.getJavaName());
        ArrayList<BlockBean> blocks = events == null ? null : events.get(eventKey);
        if (blocks == null) return false;
        for (BlockBean b : blocks) {
            for (String param : b.parameters) if (param.contains(needle)) return true;
        }
        return false;
    }

    private static final String CHAT_INIT =
            "chatAdapter = new android.widget.ArrayAdapter<>(this,"
            + " android.R.layout.simple_list_item_1, chatMessages);\n"
            + "messages.setAdapter(chatAdapter);\n"
            + "chatMessages.add(\"سما: مرحبًا! كيف يمكنني مساعدتك؟\");\n"
            + "chatAdapter.notifyDataSetChanged();";

    private static final String CHAT_SEND =
            "android.widget.EditText _in = ((com.google.android.material.textfield.TextInputLayout) input).getEditText();\n"
            + "String _q = _in == null ? \"\" : _in.getText().toString().trim();\n"
            + "if (!_q.isEmpty()) {\n"
            + "chatMessages.add(\"أنت: \" + _q);\n"
            + "String _r = _q.contains(\"مرحبا\") || _q.contains(\"سلام\")"
            + " ? \"أهلًا بيك! اسألني عن أي شيء.\""
            + " : _q.contains(\"قصة\") ? \"كان يا ما كان، نجم صغير اسمه سما يضيء الطريق للمسافرين.\""
            + " : _q.contains(\"شكرا\") ? \"العفو! سعيد بمساعدتك.\""
            + " : \"فهمت سؤالك: \" + _q + \" — دي إجابة محلية تجريبية، اربط API لاحقًا لردود حقيقية.\";\n"
            + "chatMessages.add(\"سما: \" + _r);\n"
            + "chatAdapter.notifyDataSetChanged();\n"
            + "messages.setSelection(chatMessages.size() - 1);\n"
            + "if (_in != null) _in.setText(\"\");\n"
            + "}";

    /** Ensures chat variables + adapter init when the chat pattern exists. */
    private static void ensureChatScaffolding(Project pr, ProjectFileBean page) {
        ArrayList<ViewBean> beans = pr.data.d(page.getXmlName());
        boolean hasMessages = false, hasInput = false;
        if (beans != null) {
            for (ViewBean b : beans) {
                if ("messages".equals(b.id)) hasMessages = true;
                if ("input".equals(b.id)) hasInput = true;
            }
        }
        if (!hasMessages || !hasInput) return;
        if (eventCodeContains(pr, page, "onCreate_initializeLogic", "chatAdapter")) return;
        pr.data.c(page.getJavaName(), 6,
                "private java.util.ArrayList<String> chatMessages = new java.util.ArrayList<>()");
        pr.data.c(page.getJavaName(), 6,
                "private android.widget.ArrayAdapter<String> chatAdapter");
        List<BlockBean> init = new ArrayList<>();
        init.add(addSource(CHAT_INIT));
        appendBlocks(pr, page, "onCreate_initializeLogic", init);
    }

    /**
     * Adds one real logic block. Accepts explicit code
     * ({event:"send_onClick"|"onClick:send"|"initializeLogic", code:"..."})
     * and the legacy free-text specs queued by older MCP versions.
     */
    public static synchronized String addBlock(String scId, JSONObject spec) throws Exception {
        Project pr = load(scId);
        String screen = spec.optString("screen", "main");
        ProjectFileBean page = ensurePage(pr, screen);
        JSONObject props = spec.optJSONObject("properties");
        String code = spec.optString("code", "");
        if (code.isEmpty() && props != null) code = props.optString("code", "");
        String event = spec.optString("event", "");
        if (event.isEmpty() && props != null) event = props.optString("event", "");
        String viewId = spec.optString("view_id", "");
        if (viewId.isEmpty()) viewId = spec.optString("id", "");
        String blockText = spec.optString("block", "");

        List<String[]> jobs = new ArrayList<>(); // {eventKey, code}
        if (!code.isEmpty()) {
            String key = eventKey(event, viewId);
            jobs.add(new String[]{key, code});
        } else {
            String t = blockText.toLowerCase(Locale.ROOT);
            if (t.contains("send") && t.contains("click")) {
                jobs.add(new String[]{"send_onClick", CHAT_SEND});
            } else if (t.contains("chip") && t.contains("click")) {
                for (int i = 1; i <= 4; i++) {
                    jobs.add(new String[]{"chip" + i + "_onClick",
                            "android.widget.EditText _in = ((com.google.android.material.textfield.TextInputLayout) input).getEditText();\n"
                            + "if (_in != null) _in.setText(chip" + i + ".getText());\n"
                            + "send.performClick();"});
                }
            } else if (t.contains("newchat") || t.contains("new chat")) {
                jobs.add(new String[]{"newChat_onClick",
                        "chatMessages.clear();\n"
                        + "chatMessages.add(\"سما: محادثة جديدة — كيف يمكنني مساعدتك؟\");\n"
                        + "chatAdapter.notifyDataSetChanged();"});
            } else if (!blockText.isEmpty()) {
                jobs.add(new String[]{"onCreate_initializeLogic",
                        "/* MCP block: " + blockText.replace("*/", "* /") + " */"});
            } else {
                throw new Exception("add_block needs code (with event) or a block description");
            }
        }

        ensureChatScaffolding(pr, page);
        int added = 0;
        for (String[] job : jobs) {
            if (job[0].endsWith("_onClick")) {
                registerClick(pr, page, job[0].substring(0, job[0].length() - 8));
            }
            List<BlockBean> blocks = new ArrayList<>();
            blocks.add(addSource(job[1]));
            added += appendBlocks(pr, page, job[0], blocks);
        }
        save(pr);
        return "added " + added + " real block(s) on " + page.fileName
                + " (" + jobs.get(0)[0] + ") — visible in the logic editor now";
    }

    private static String eventKey(String event, String viewId) {
        String e = event == null ? "" : event.trim();
        if (e.isEmpty()) {
            return viewId == null || viewId.isEmpty()
                    ? "onCreate_initializeLogic" : viewId + "_onClick";
        }
        if (e.equals("initializeLogic") || e.equals("onCreate")) {
            return "onCreate_initializeLogic";
        }
        if (e.startsWith("onClick:")) return e.substring(8) + "_onClick";
        if (e.equals("onClick") && viewId != null && !viewId.isEmpty()) {
            return viewId + "_onClick";
        }
        return e;
    }

    /** Adds a variable declaration to a screen (deduplicated by marker). */
    public static synchronized String addVariable(String scId, JSONObject spec) throws Exception {
        Project pr = load(scId);
        ProjectFileBean page = ensurePage(pr, spec.optString("screen", "main"));
        String decl = spec.optString("declaration", "");
        if (decl.isEmpty()) decl = spec.optString("code", "");
        if (decl.isEmpty()) throw new Exception("add_variable needs declaration");
        pr.data.c(page.getJavaName(), 6, decl);
        save(pr);
        return "added variable on " + page.fileName + ": " + decl;
    }

    /** Applies permissions as real addPermission blocks on the main page. */
    public static synchronized String setPermissions(String scId, JSONArray perms) throws Exception {
        Project pr = load(scId);
        ProjectFileBean page = ensurePage(pr, "main");
        List<BlockBean> blocks = new ArrayList<>();
        if (perms != null) {
            for (int i = 0; i < perms.length(); i++) {
                String p = perms.optString(i).replace("android.permission.", "").trim();
                if (!p.isEmpty()) blocks.add(permissionBlock(p));
            }
        }
        int added = appendBlocks(pr, page, "onCreate_initializeLogic", blocks);
        save(pr);
        return "permissions applied as real blocks (" + added + " new)";
    }

    /** Writes a custom block in the editor's real ExtraBlockInfo format. */
    public static synchronized String createCustomBlock(String scId, JSONObject spec)
            throws Exception {
        File f = new File(dataDir(scId), "custom_blocks");
        JSONArray arr = new JSONArray();
        if (f.exists()) {
            try { arr = new JSONArray(read(f)); } catch (Exception ignored) {}
        }
        String name = sanitizeId(spec.optString("name", "customBlock"), "customBlock");
        JSONArray out = new JSONArray();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null && !name.equals(o.optString("name"))) out.put(normalizeCustom(o));
        }
        JSONObject b = new JSONObject();
        b.put("name", name);
        b.put("spec", spec.optString("spec", name));
        b.put("spec2", spec.optString("spec2", ""));
        b.put("code", spec.optString("code", ""));
        b.put("color", spec.optInt("color", 0xFFC8A96A));
        b.put("paletteColor", spec.optInt("paletteColor", 0xFFC8A96A));
        out.put(b);
        write(f, out.toString(2));
        return "custom block saved in editor format: " + name;
    }

    private static JSONObject normalizeCustom(JSONObject o) throws Exception {
        JSONObject b = new JSONObject();
        b.put("name", o.optString("name", "customBlock"));
        b.put("spec", o.optString("spec", o.optString("name", "customBlock")));
        b.put("spec2", o.optString("spec2", ""));
        b.put("code", o.optString("code", ""));
        b.put("color", o.optInt("color", 0xFFC8A96A));
        b.put("paletteColor", o.optInt("paletteColor", 0xFFC8A96A));
        return b;
    }

    /**
     * Migrates queued specs from older MCP versions (forge_elements.json,
     * forge_blocks.json, forge_permissions.json) into real project data.
     * Runs once: applied files are renamed to *.applied. Returns the
     * number of specs applied. Safe to call on every project open.
     */
    public static synchronized int applyPending(String scId) {
        int applied = 0;
        try {
            File dir = dataDir(scId);
            File elements = new File(dir, "forge_elements.json");
            File blocks = new File(dir, "forge_blocks.json");
            File perms = new File(dir, "forge_permissions.json");
            if (!elements.exists() && !blocks.exists() && !perms.exists()) return 0;
            ensureMainPage(scId);
            if (elements.exists()) {
                JSONArray arr = new JSONArray(read(elements));
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject spec = arr.optJSONObject(i);
                    if (spec != null) {
                        addElement(scId, spec);
                        applied++;
                    }
                }
            }
            if (blocks.exists()) {
                JSONArray arr = new JSONArray(read(blocks));
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject spec = arr.optJSONObject(i);
                    if (spec != null) {
                        addBlock(scId, spec);
                        applied++;
                    }
                }
            }
            if (perms.exists()) {
                JSONObject o = new JSONObject(read(perms));
                setPermissions(scId, o.optJSONArray("permissions"));
                applied++;
            }
            for (File f : new File[]{elements, blocks, perms}) {
                if (f.exists()) {
                    File done = new File(dir, f.getName() + ".applied");
                    if (done.exists()) done.delete();
                    f.renameTo(done);
                }
            }
        } catch (Exception e) {
            android.util.Log.w("ForgeMCP", "applyPending failed: " + e.getMessage());
        }
        return applied;
    }
}
