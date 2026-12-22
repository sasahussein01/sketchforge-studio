package pro.sketchware.activities.main.activities;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import pro.sketchware.activities.about.AboutActivity;
import pro.sketchware.mcp.McpActivity;
import pro.sketchware.material3.icons.MaterialIconLibraryActivity;
import pro.sketchware.activities.settings.SettingsActivity;

/**
 * SketchForge Studio hub: templates, project search, statistics,
 * one-tap backup and shortcuts. Added for personal use.
 */
public class ForgeHubActivity extends AppCompatActivity {

    private TextView results;
    private TextView stats;
    private final List<File> projects = new ArrayList<>();

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable cardBg(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private TextView text(String s, float size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private Button actionButton(String label, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(16);
        b.setTextColor(Color.WHITE);
        b.setBackground(cardBg(Color.parseColor("#C8A96A"), 18));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(56));
        lp.setMargins(0, dp(6), 0, dp(6));
        b.setLayoutParams(lp);
        b.setOnClickListener(listener);
        return b;
    }

    private LinearLayout section(LinearLayout parent, String title) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(16), dp(18), dp(16));
        box.setBackground(cardBg(Color.parseColor("#1E1E2E"), 24));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(10), 0, dp(10));
        box.setLayoutParams(lp);
        TextView h = text(title, 19, Color.WHITE, true);
        h.setPadding(0, 0, 0, dp(8));
        box.addView(h);
        parent.addView(box);
        return box;
    }

    private File projectsDir() {
        return new File(Environment.getExternalStorageDirectory(), ".sketchware/projects");
    }

    private void loadProjects() {
        projects.clear();
        File dir = projectsDir();
        File[] files = dir.listFiles();
        if (files != null) {
            for (File f : files) if (f.isDirectory()) projects.add(f);
        }
        long bytes = 0;
        for (File p : projects) bytes += sizeOf(p);
        stats.setText("المشاريع: " + projects.size()
                + "   •   الحجم الكلي: " + String.format(Locale.US, "%.1f", bytes / 1048576.0) + " MB"
                + "\nالمسار: " + dir.getAbsolutePath());
    }

    private long sizeOf(File f) {
        if (f.isFile()) return f.length();
        long sum = 0;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) sum += sizeOf(k);
        return sum;
    }

    private void search(String query) {
        StringBuilder sb = new StringBuilder();
        int found = 0;
        for (File p : projects) {
            if (query.isEmpty() || p.getName().toLowerCase().contains(query.toLowerCase())) {
                sb.append("• ").append(p.getName()).append('\n');
                found++;
            }
        }
        results.setText(found == 0 ? "لا توجد مشاريع مطابقة." : sb.toString().trim());
    }

    private void backupAll() {
        new Thread(() -> {
            try {
                File outDir = new File(Environment.getExternalStorageDirectory(), "SketchForgeBackups");
                if (!outDir.exists()) outDir.mkdirs();
                String name = "backup-" + new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US)
                        .format(new Date()) + ".zip";
                File out = new File(outDir, name);
                try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(out))) {
                    for (File p : projects) zipInto(zos, p, p.getName());
                }
                runOnUiThread(() -> Toast.makeText(this,
                        "تم النسخ الاحتياطي: " + out.getAbsolutePath(), Toast.LENGTH_LONG).show());
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this,
                        "فشل النسخ الاحتياطي: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }).start();
        Toast.makeText(this, "جارٍ النسخ الاحتياطي…", Toast.LENGTH_SHORT).show();
    }

    private void zipInto(ZipOutputStream zos, File file, String path) throws Exception {
        if (file.isDirectory()) {
            File[] kids = file.listFiles();
            if (kids != null) for (File k : kids) zipInto(zos, k, path + "/" + k.getName());
            return;
        }
        zos.putNextEntry(new ZipEntry(path));
        try (FileInputStream in = new FileInputStream(file)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) zos.write(buf, 0, n);
        }
        zos.closeEntry();
    }

    private void createFromTemplate(String name) {
        try {
            String id = a.a.a.lC.b();
            java.util.HashMap<String, Object> m = new java.util.HashMap<>();
            m.put("sc_id", id);
            m.put("my_app_name", name);
            m.put("my_ws_name", "Template" + id);
            m.put("my_sc_pkg_name", "com.forge.template" + id);
            m.put("sc_ver_name", "1.0");
            m.put("sc_ver_code", "1");
            m.put("sketchware_ver", "7.0.0");
            m.put("color_primary", -16777216);
            m.put("color_primary_dark", -16777216);
            m.put("color_accent", -3550822);
            m.put("color_control_highlight", -3550822);
            m.put("color_control_normal", -3550822);
            m.put("custom_icon", false);
            a.a.a.lC.a(id, m);
            new File(Environment.getExternalStorageDirectory(),
                    ".sketchware/data/" + id).mkdirs();
            Toast.makeText(this, "تم إنشاء مشروع من قالب: " + name,
                    Toast.LENGTH_LONG).show();
            loadProjects();
        } catch (Exception e) {
            Toast.makeText(this, "فشل إنشاء القالب: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void showFavorites() {
        android.content.SharedPreferences prefs =
                getSharedPreferences("forge_favorites", MODE_PRIVATE);
        java.util.Set<String> favs = prefs.getStringSet("projects",
                new java.util.HashSet<>());
        if (favs == null || favs.isEmpty()) {
            results.setText("لا مفضلة بعد. ابحث عن مشروع ثم أضفه من نتائج البحث لاحقًا.");
        } else {
            results.setText("المفضلة:\n• " + String.join("\n• ", favs));
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#12121C"));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(20), dp(16), dp(28));
        scroll.addView(root);

        TextView title = text("SketchForge Studio", 28, Color.WHITE, true);
        title.setGravity(Gravity.CENTER);
        root.addView(title);
        TextView sub = text("مركز القوالب والبحث والنسخ الاحتياطي", 15,
                Color.parseColor("#A5B4FC"), false);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(4), 0, dp(10));
        root.addView(sub);

        LinearLayout statsBox = section(root, "إحصائيات المشاريع");
        stats = text("", 15, Color.parseColor("#E5E7EB"), false);
        statsBox.addView(stats);
        statsBox.addView(actionButton("تحديث الإحصائيات", v -> loadProjects()));

        LinearLayout searchBox = section(root, "بحث المشاريع");
        EditText input = new EditText(this);
        input.setHint("اكتب اسم المشروع…");
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.parseColor("#9CA3AF"));
        input.setBackground(cardBg(Color.parseColor("#2A2A3C"), 16));
        input.setPadding(dp(16), dp(14), dp(16), dp(14));
        searchBox.addView(input);
        searchBox.addView(actionButton("بحث", v -> search(input.getText().toString().trim())));
        results = text("", 15, Color.parseColor("#E5E7EB"), false);
        results.setPadding(0, dp(8), 0, 0);
        searchBox.addView(results);

        LinearLayout templates = section(root, "قوالب جاهزة للبدء");
        String[] names = {
                "تطبيق ملاحظات", "آلة حاسبة", "قائمة مهام", "مشغّل موسيقى",
                "متصفح ويب بسيط", "لعبة تخمين الرقم", "تطبيق طقس", "دردشة محلية"
        };
        for (String name : names) {
            templates.addView(actionButton(name, v -> createFromTemplate(name)));
        }

        LinearLayout tools = section(root, "أدوات واختصارات");
        tools.addView(actionButton("MCP — تحكم الوكيل بالتوكن", v ->
                startActivity(new Intent(this, McpActivity.class))));
        tools.addView(actionButton("مكتبة أيقونات Material", v ->
                startActivity(new Intent(this, MaterialIconLibraryActivity.class))));
        tools.addView(actionButton("المفضلة", v -> showFavorites()));
        tools.addView(actionButton("نسخ احتياطي لكل المشاريع (ZIP)", v -> backupAll()));
        tools.addView(actionButton("الإعدادات", v ->
                startActivity(new Intent(this, SettingsActivity.class))));
        tools.addView(actionButton("حول التطبيق", v ->
                startActivity(new Intent(this, AboutActivity.class))));
        tools.addView(actionButton("رجوع للمشاريع", v -> finish()));

        setContentView(scroll);
        loadProjects();
        search("");
    }
}
