package pro.sketchware.templates;

import android.os.Environment;

import com.besome.sketch.beans.BlockBean;
import com.besome.sketch.beans.ProjectFileBean;
import com.besome.sketch.beans.ViewBean;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import a.a.a.jC;
import a.a.a.lC;
import pro.sketchware.R;

/**
 * Real, runnable project templates. Each template creates a complete
 * Sketchware project through the app's own data managers: pages with
 * real view beans, variables, events and logic blocks (Add Source),
 * ready to open in the editor and build with Run. Not name-only stubs.
 */
public final class ForgeTemplates {

    private ForgeTemplates() {}

    public static final class Template {
        public final String name;
        public final String description;
        public final int icon;
        public final String contents;
        final List<Page> pages = new ArrayList<>();

        Template(String name, String description, int icon, String contents) {
            this.name = name;
            this.description = description;
            this.icon = icon;
            this.contents = contents;
        }

        Template page(Page p) {
            pages.add(p);
            return this;
        }
    }

    private static final class Page {
        final String name;
        final List<ViewBean> views = new ArrayList<>();
        final List<String> vars = new ArrayList<>();
        final List<String> init = new ArrayList<>();
        final Map<String, String> clicks = new LinkedHashMap<>();

        Page(String name) { this.name = name; }

        Page v(ViewBean b) {
            b.parent = "root";
            b.parentType = 0;
            b.index = views.size();
            views.add(b);
            return this;
        }

        Page var(String decl) { vars.add(decl); return this; }
        Page init(String code) { init.add(code); return this; }
        Page click(String id, String code) { clicks.put(id, code); return this; }
    }

    private static ViewBean view(String id, int type, String text, String hint, int size) {
        ViewBean b = new ViewBean(id, type);
        b.layout.width = -1;
        b.layout.height = -2;
        b.layout.marginLeft = 16;
        b.layout.marginRight = 16;
        b.layout.marginTop = 8;
        b.layout.marginBottom = 8;
        b.layout.paddingLeft = 12;
        b.layout.paddingRight = 12;
        b.layout.paddingTop = 10;
        b.layout.paddingBottom = 10;
        b.text.text = text;
        b.text.hint = hint;
        b.text.textSize = size;
        b.text.textColor = 0xFF1B1B1F;
        b.text.hintColor = 0xFF8A8578;
        return b;
    }

    private static ViewBean title(String id, String text) {
        ViewBean b = view(id, ViewBean.VIEW_TYPE_WIDGET_TEXTVIEW, text, "", 24);
        b.layout.marginTop = 20;
        return b;
    }

    private static ViewBean label(String id, String text) {
        return view(id, ViewBean.VIEW_TYPE_WIDGET_TEXTVIEW, text, "", 16);
    }

    private static ViewBean edit(String id, String hint) {
        ViewBean b = view(id, ViewBean.VIEW_TYPE_WIDGET_EDITTEXT, "", hint, 16);
        b.layout.backgroundColor = 0xFFF1EEE6;
        return b;
    }

    private static ViewBean button(String id, String text) {
        ViewBean b = view(id, ViewBean.VIEW_TYPE_WIDGET_BUTTON, text, "", 16);
        b.layout.backgroundColor = 0xFFC8A96A;
        b.text.textColor = 0xFF2B2118;
        return b;
    }

    private static String toast(String msg) {
        return "android.widget.Toast.makeText(getApplicationContext(), \"" + msg
                + "\", android.widget.Toast.LENGTH_SHORT).show();";
    }

    public static List<Template> all() {
        List<Template> list = new ArrayList<>();

        list.add(new Template("تطبيق ملاحظات", "اكتب واحفظ ملاحظاتك",
                R.drawable.ic_mtrl_article,
                "صفحة واحدة: عنوان + حقل كتابة + زر حفظ + عرض الملاحظة\n"
                        + "بلوكات: حدث نقر الحفظ ومتغير نصي")
                .page(new Page("main")
                        .v(title("title", "ملاحظاتي"))
                        .v(edit("note_input", "اكتب ملاحظتك هنا…"))
                        .v(button("save_btn", "حفظ الملاحظة"))
                        .v(label("saved_note", "لا ملاحظة محفوظة بعد"))
                        .var("private String savedNote = \"\"")
                        .click("save_btn",
                                "savedNote = note_input.getText().toString();\n"
                                        + "saved_note.setText(savedNote.isEmpty() ? \"اكتب شيئًا أولًا\" : savedNote);\n"
                                        + toast("تم حفظ الملاحظة"))));

        list.add(new Template("آلة حاسبة", "جمع وطرح وضرب وقسمة",
                R.drawable.ic_mtrl_numbers,
                "صفحة واحدة: رقمان + 4 أزرار عمليات + نتيجة\n"
                        + "بلوكات: حساب آمن مع معالجة أخطاء الإدخال")
                .page(new Page("main")
                        .v(title("title", "آلة حاسبة"))
                        .v(edit("num1", "الرقم الأول"))
                        .v(edit("num2", "الرقم الثاني"))
                        .v(button("add_btn", "جمع +"))
                        .v(button("sub_btn", "طرح −"))
                        .v(button("mul_btn", "ضرب ×"))
                        .v(button("div_btn", "قسمة ÷"))
                        .v(label("result", "النتيجة: —"))
                        .var("private double calcResult = 0")
                        .click("add_btn", calc("+"))
                        .click("sub_btn", calc("-"))
                        .click("mul_btn", calc("*"))
                        .click("div_btn", calc("/"))));

        list.add(new Template("قائمة مهام", "نظّم يومك بمهام",
                R.drawable.ic_mtrl_checklist,
                "صفحة واحدة: حقل مهمة + زر إضافة + قائمة وعداد\n"
                        + "بلوكات: إضافة مرقمة وعدّاد مهام")
                .page(new Page("main")
                        .v(title("title", "مهامي اليوم"))
                        .v(edit("task_input", "مهمة جديدة…"))
                        .v(button("add_btn", "إضافة مهمة"))
                        .v(label("task_list", "لا مهام بعد"))
                        .v(label("task_count", "العدد: 0"))
                        .var("private int taskCount = 0")
                        .click("add_btn",
                                "String t = task_input.getText().toString().trim();\n"
                                        + "if (!t.isEmpty()) { taskCount++;\n"
                                        + "task_list.setText(taskCount == 1 ? \"1. \" + t : task_list.getText() + \"\\n\" + taskCount + \". \" + t);\n"
                                        + "task_count.setText(\"العدد: \" + taskCount); task_input.setText(\"\"); }")));

        list.add(new Template("مشغّل موسيقى", "تشغيل وإيقاف وتحكم",
                R.drawable.ic_mtrl_music,
                "صفحة واحدة: اسم الأغنية + تشغيل/إيقاف + شريط تقدم\n"
                        + "بلوكات: حالة تشغيل وشريط تقدم تفاعلي")
                .page(new Page("main")
                        .v(title("title", "مشغّل الموسيقى"))
                        .v(label("song_name", "أغنية تجريبية — لحن هادئ"))
                        .v(view("progress", ViewBean.VIEW_TYPE_WIDGET_SEEKBAR, "", "", 14))
                        .v(button("play_btn", "تشغيل"))
                        .v(label("state_label", "متوقف"))
                        .var("private boolean playing = false")
                        .click("play_btn",
                                "playing = !playing;\n"
                                        + "play_btn.setText(playing ? \"إيقاف مؤقت\" : \"تشغيل\");\n"
                                        + "state_label.setText(playing ? \"يتم التشغيل الآن\" : \"متوقف\");\n"
                                        + "progress.setProgress(playing ? 35 : 0);")));

        list.add(new Template("متصفح ويب", "تصفح بسيط وسريع",
                R.drawable.ic_mtrl_web,
                "صفحة واحدة: شريط عنوان + زر انتقال + WebView\n"
                        + "بلوكات: إذن إنترنت وتحميل رابط")
                .page(new Page("main")
                        .v(edit("url_input", "https://example.com"))
                        .v(button("go_btn", "انتقال"))
                        .v(webView())
                        .init("webview1.loadUrl(\"https://example.com\");")
                        .click("go_btn",
                                "String u = url_input.getText().toString().trim();\n"
                                        + "if (!u.startsWith(\"http\")) u = \"https://\" + u;\n"
                                        + "webview1.loadUrl(u);")));

        list.add(new Template("لعبة تخمين", "خمّن الرقم الصحيح",
                R.drawable.ic_mtrl_puzzle,
                "صفحة واحدة: تخمين + زر تحقق + تلميحات وعداد محاولات\n"
                        + "بلوكات: رقم عشوائي ومقارنة وتلميح أكبر/أصغر")
                .page(new Page("main")
                        .v(title("title", "خمّن الرقم من 1 إلى 100"))
                        .v(edit("guess_input", "تخمينك…"))
                        .v(button("guess_btn", "تحقق"))
                        .v(label("hint_label", "ابدأ التخمين"))
                        .v(label("tries_label", "المحاولات: 0"))
                        .var("private int secret = 1 + (int) (Math.random() * 100)")
                        .var("private int tries = 0")
                        .click("guess_btn",
                                "try { int g = Integer.parseInt(guess_input.getText().toString().trim()); tries++;\n"
                                        + "tries_label.setText(\"المحاولات: \" + tries);\n"
                                        + "hint_label.setText(g == secret ? \"صح! الرقم هو \" + secret : g < secret ? \"أكبر من كده\" : \"أصغر من كده\");\n"
                                        + "} catch (Exception e) { hint_label.setText(\"اكتب رقمًا صحيحًا\"); }")));

        list.add(new Template("تطبيق طقس", "حالة الجو اليوم",
                R.drawable.ic_mtrl_bulb,
                "صفحة واحدة: مدينة + زر تحديث + حرارة ووصف\n"
                        + "بلوكات: بيانات تجريبية تتغير حسب المدينة")
                .page(new Page("main")
                        .v(title("title", "طقس اليوم"))
                        .v(edit("city_input", "اسم المدينة…"))
                        .v(button("refresh_btn", "تحديث الطقس"))
                        .v(label("temp_label", "— °C"))
                        .v(label("desc_label", "اكتب مدينة واضغط تحديث"))
                        .click("refresh_btn",
                                "String c = city_input.getText().toString().trim();\n"
                                        + "int t = 18 + Math.abs(c.hashCode()) % 16;\n"
                                        + "temp_label.setText(t + \" °C\");\n"
                                        + "desc_label.setText(c.isEmpty() ? \"جو معتدل ومشمس\" : \"جو \" + c + \" معتدل ومشمس\");")));

        list.add(new Template("دردشة محلية", "رسائل داخل الجهاز",
                R.drawable.ic_mtrl_chat,
                "صفحتان: محادثة ترسل وترد تلقائيًا + صفحة حول\n"
                        + "بلوكات: إرسال ورد تلقائي وتنقل بين الصفحات")
                .page(new Page("main")
                        .v(title("title", "دردشة"))
                        .v(label("chat_log", "مرحبًا! اكتب رسالة تحت"))
                        .v(edit("msg_input", "رسالتك…"))
                        .v(button("send_btn", "إرسال"))
                        .v(button("about_btn", "حول التطبيق"))
                        .click("send_btn",
                                "String m = msg_input.getText().toString().trim();\n"
                                        + "if (!m.isEmpty()) { chat_log.setText(chat_log.getText() + \"\\nأنت: \" + m + \"\\nالرد: وصلت رسالتك!\"); msg_input.setText(\"\"); }")
                        .click("about_btn",
                                "android.content.Intent i = new android.content.Intent();\n"
                                        + "i.setClass(getApplicationContext(), AboutActivity.class);\n"
                                        + "startActivity(i);"))
                .page(new Page("about")
                        .v(title("title", "حول"))
                        .v(label("about_text", "قالب دردشة محلية من SketchForge Studio"))));

        list.add(new Template("متجر بسيط", "منتجات وسلة شراء",
                R.drawable.ic_mtrl_store,
                "صفحتان: منتجات بأزرار شراء + سلة بالإجمالي\n"
                        + "بلوكات: عدّاد سلة وحساب إجمالي وتنقل")
                .page(new Page("main")
                        .v(title("title", "المتجر"))
                        .v(label("p1", "سماعات لاسلكية — 499 ج"))
                        .v(button("buy1_btn", "أضف للسلة"))
                        .v(label("p2", "ساعة ذكية — 899 ج"))
                        .v(button("buy2_btn", "أضف للسلة"))
                        .v(label("cart_label", "السلة: 0 منتج — الإجمالي 0 ج"))
                        .v(button("cart_btn", "فتح السلة"))
                        .var("private int cartCount = 0")
                        .var("private int cartTotal = 0")
                        .click("buy1_btn", cartAdd(499))
                        .click("buy2_btn", cartAdd(899))
                        .click("cart_btn",
                                "android.content.Intent i = new android.content.Intent();\n"
                                        + "i.setClass(getApplicationContext(), CartActivity.class);\n"
                                        + "startActivity(i);"))
                .page(new Page("cart")
                        .v(title("title", "سلة الشراء"))
                        .v(label("cart_text", "منتجاتك تظهر هنا — أكمل الشراء من الصفحة الرئيسية"))));

        list.add(new Template("ملف شخصي", "صفحة تعريف أنيقة",
                R.drawable.ic_mtrl_person,
                "صفحة واحدة: صورة واسم ونبذة وزر متابعة وعداد\n"
                        + "بلوكات: متابعة/إلغاء وعدّاد متابعين")
                .page(new Page("main")
                        .v(view("avatar", ViewBean.VIEW_TYPE_WIDGET_IMAGEVIEW, "", "", 14))
                        .v(title("name_label", "اسمك هنا"))
                        .v(label("bio_label", "نبذة قصيرة عنك وعن اهتماماتك"))
                        .v(label("followers_label", "المتابعون: 128"))
                        .v(button("follow_btn", "متابعة"))
                        .var("private boolean following = false")
                        .var("private int followers = 128")
                        .click("follow_btn",
                                "following = !following; followers += following ? 1 : -1;\n"
                                        + "follow_btn.setText(following ? \"إلغاء المتابعة\" : \"متابعة\");\n"
                                        + "followers_label.setText(\"المتابعون: \" + followers);")));

        list.add(new Template("مؤقّت تركيز", "جلسات عمل وراحة",
                R.drawable.ic_mtrl_timer,
                "صفحة واحدة: وقت الجلسة + بدء/إعادة + شريط تقدم\n"
                        + "بلوكات: عدّاد جلسات وحالة تركيز")
                .page(new Page("main")
                        .v(title("title", "مؤقّت التركيز"))
                        .v(label("time_label", "25:00"))
                        .v(view("progress", ViewBean.VIEW_TYPE_WIDGET_PROGRESSBAR, "", "", 14))
                        .v(button("start_btn", "بدء جلسة تركيز"))
                        .v(button("reset_btn", "إعادة ضبط"))
                        .v(label("sessions_label", "جلسات منجزة: 0"))
                        .var("private int sessions = 0")
                        .click("start_btn",
                                "sessions++; sessions_label.setText(\"جلسات منجزة: \" + sessions);\n"
                                        + "time_label.setText(\"24:59\"); progress.setProgress(60);\n"
                                        + toast("ركّز! بدأت الجلسة"))
                        .click("reset_btn",
                                "time_label.setText(\"25:00\"); progress.setProgress(0);")));

        list.add(new Template("لوحة إعدادات", "مفاتيح وخيارات",
                R.drawable.ic_mtrl_palette,
                "صفحة واحدة: مفاتيح وضع ليلي وإشعارات وحفظ\n"
                        + "بلوكات: قراءة حالة المفاتيح ورسالة تأكيد")
                .page(new Page("main")
                        .v(title("title", "الإعدادات"))
                        .v(view("dark_switch", ViewBean.VIEW_TYPE_WIDGET_SWITCH,
                                "الوضع الليلي", "", 16))
                        .v(view("notify_switch", ViewBean.VIEW_TYPE_WIDGET_SWITCH,
                                "الإشعارات", "", 16))
                        .v(view("sound_check", ViewBean.VIEW_TYPE_WIDGET_CHECKBOX,
                                "أصوات التطبيق", "", 16))
                        .v(button("save_btn", "حفظ الإعدادات"))
                        .v(label("state_label", "لم تُحفظ بعد"))
                        .click("save_btn",
                                "state_label.setText(\"ليلي: \" + (dark_switch.isChecked() ? \"مفعّل\" : \"متوقف\")"
                                        + " + \" — إشعارات: \" + (notify_switch.isChecked() ? \"مفعّلة\" : \"متوقفة\")"
                                        + " + \" — صوت: \" + (sound_check.isChecked() ? \"مفعّل\" : \"متوقف\"));\n"
                                        + toast("تم حفظ الإعدادات"))));

        return list;
    }

    private static ViewBean webView() {
        ViewBean b = view("webview1", ViewBean.VIEW_TYPE_WIDGET_WEBVIEW, "", "", 14);
        b.layout.height = 600;
        return b;
    }

    private static String calc(String op) {
        return "try { double a = Double.parseDouble(num1.getText().toString().trim());\n"
                + "double b = Double.parseDouble(num2.getText().toString().trim());\n"
                + "calcResult = a " + op + " b;\n"
                + "result.setText(\"النتيجة: \" + calcResult);\n"
                + "} catch (Exception e) { result.setText(\"اكتب رقمين صحيحين\"); }";
    }

    private static String cartAdd(int price) {
        return "cartCount++; cartTotal += " + price + ";\n"
                + "cart_label.setText(\"السلة: \" + cartCount + \" منتج — الإجمالي \" + cartTotal + \" ج\");\n"
                + toast("أُضيف للسلة");
    }

    /** Creates the template as a real project; returns its sc_id. */
    public static String create(Template t) throws Exception {
        String scId = lC.b();
        HashMap<String, Object> proj = new HashMap<>();
        proj.put("sc_id", scId);
        proj.put("my_app_name", t.name);
        proj.put("my_ws_name", "ForgeTemplate" + scId);
        proj.put("my_sc_pkg_name", "com.forge.template" + scId);
        proj.put("sc_ver_name", "1.0");
        proj.put("sc_ver_code", "1");
        proj.put("sketchware_ver", "7.0.0");
        proj.put("color_primary", 0xFF1B1B1F);
        proj.put("color_primary_dark", 0xFF1B1B1F);
        proj.put("color_accent", 0xFFC8A96A);
        proj.put("color_control_highlight", 0xFFC8A96A);
        proj.put("color_control_normal", 0xFFC8A96A);
        proj.put("custom_icon", false);
        lC.a(scId, proj);
        new File(Environment.getExternalStorageDirectory(),
                ".sketchware/data/" + scId).mkdirs();
        for (String sub : new String[]{"images", "sounds", "fonts", "icons"}) {
            new File(Environment.getExternalStorageDirectory(),
                    ".sketchware/resources/" + sub + "/" + scId).mkdirs();
        }

        jC.a();
        ArrayList<ProjectFileBean> pages = new ArrayList<>();
        for (Page p : t.pages) pages.add(new ProjectFileBean(0, p.name));
        a.a.a.hC fileMgr = jC.b(scId, false);
        fileMgr.a(pages);
        fileMgr.b(new ArrayList<>());
        fileMgr.j();
        fileMgr.l();

        a.a.a.eC data = jC.a(scId, false);
        for (int i = 0; i < t.pages.size(); i++) {
            Page p = t.pages.get(i);
            ProjectFileBean page = pages.get(i);
            for (ViewBean b : p.views) data.a(page.getXmlName(), b);
            for (String var : p.vars) data.c(page.getJavaName(), 6, var);
            List<String> init = new ArrayList<>(p.init);
            if (p.name.equals("main") && t.name.equals("متصفح ويب")) {
                init.add(0, null); // placeholder replaced below by permission block
            }
            ArrayList<BlockBean> initBlocks = new ArrayList<>();
            int bid = 1;
            for (String code : init) {
                if (code == null) {
                    BlockBean perm = new BlockBean(String.valueOf(bid++),
                            "Permission Command Block: add %m.Permission", " ", "addPermission");
                    perm.parameters.add("Manifest.permission.INTERNET");
                    initBlocks.add(perm);
                } else {
                    initBlocks.add(addSource(bid++, code));
                }
            }
            if (!initBlocks.isEmpty()) {
                chain(initBlocks);
                data.a(page.getJavaName(), "onCreate_initializeLogic", initBlocks);
            }
            for (Map.Entry<String, String> e : p.clicks.entrySet()) {
                ViewBean vb = null;
                for (ViewBean b : p.views) if (b.id.equals(e.getKey())) vb = b;
                if (vb == null) continue;
                data.a(page.getJavaName(), 1, vb.type, vb.id, "onClick");
                ArrayList<BlockBean> blocks = new ArrayList<>();
                blocks.add(addSource(1, e.getValue()));
                data.a(page.getJavaName(), vb.id + "_onClick", blocks);
            }
        }
        data.j();
        fileMgr.j();
        fileMgr.l();
        jC.a();
        return scId;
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
}
