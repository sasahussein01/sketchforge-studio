package pro.sketchware.activities.main.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.net.Uri;
import android.os.Environment;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import pro.sketchware.ForgeUi;
import pro.sketchware.R;
import pro.sketchware.activities.about.AboutActivity;
import pro.sketchware.activities.settings.SettingsActivity;
import pro.sketchware.material3.icons.MaterialIconLibraryActivity;
import pro.sketchware.convert.ConvertActivity;
import pro.sketchware.mcp.McpActivity;
import pro.sketchware.terminal.ForgeTerminalActivity;

/**
 * SketchForge Studio hub — redesigned as a calm, premium home:
 * header with one primary action, compact stat cards, instant project
 * search with favorites, a template grid with icons, and developer
 * tools as elegant rows. Uses the app's own Material 3 theme colors
 * (light + dark) with the champagne-gold accent as a rare signal.
 */
public class ForgeHubActivity extends AppCompatActivity {

    private final List<File> projects = new ArrayList<>();
    private LinearLayout resultsBox;
    private TextView statProjects;
    private TextView statSize;
    private ScrollView scroll;
    private View templatesSection;
    private String currentQuery = "";
    private int filterMode = 0; // 0 all, 1 favorites, 2 name A-Z
    private static final int REQUEST_RESTORE = 7101;

    private int dp(int v) {
        return ForgeUi.dp(this, v);
    }

    private LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    private LinearLayout.LayoutParams lpMargins(int w, int h, int s, int t, int e, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(s), dp(t), dp(e), dp(b));
        return p;
    }

    private TextView text(View anchor, String s, float size, boolean bold, boolean variant) {
        return ForgeUi.text(this, anchor, s, size, bold, variant);
    }

    private GradientDrawable rounded(int color, int radius) {
        return ForgeUi.rounded(color, radius, this);
    }

    private ImageView icon(View anchor, int res, int sizeDp, int tint) {
        ImageView iv = new ImageView(this);
        iv.setImageResource(res);
        iv.setColorFilter(tint);
        iv.setLayoutParams(lp(dp(sizeDp), dp(sizeDp)));
        return iv;
    }

    /** Icon inside a soft circular badge. */
    private View iconBadge(View anchor, int res, int badgeDp, int iconDp, int bg, int tint) {
        LinearLayout badge = new LinearLayout(this);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(rounded(bg, badgeDp / 2));
        badge.setLayoutParams(lp(dp(badgeDp), dp(badgeDp)));
        badge.addView(icon(anchor, res, iconDp, tint));
        return badge;
    }

    private LinearLayout card(View anchor) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(ForgeUi.cardBg(anchor, this));
        c.setPadding(dp(16), dp(16), dp(16), dp(16));
        return c;
    }

    /** Section title row: small gold dot + title + optional trailing hint. */
    private void sectionTitle(LinearLayout parent, String title, String hint) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutParams(lpMargins(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 2, 22, 2, 10));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        View dot = new View(this);
        dot.setBackground(rounded(ForgeUi.GOLD, 3));
        dot.setLayoutParams(lp(dp(6), dp(6)));
        row.addView(dot);
        TextView t = text(parent, title, 17, true, false);
        LinearLayout.LayoutParams tp = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.weight = 1;
        tp.setMarginStart(dp(8));
        t.setLayoutParams(tp);
        t.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        row.addView(t);
        col.addView(row);
        if (hint != null) {
            TextView h = text(parent, hint, 12, false, true);
            h.setGravity(Gravity.END);
            h.setPadding(0, dp(2), 0, 0);
            col.addView(h);
        }
        parent.addView(col);
    }

    // ---------------------------------------------------------------- data

    private File projectsDir() {
        return new File(Environment.getExternalStorageDirectory(), ".sketchware/projects");
    }

    private long sizeOf(File f) {
        if (f.isFile()) return f.length();
        long sum = 0;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) sum += sizeOf(k);
        return sum;
    }

    private void loadProjects() {
        projects.clear();
        File[] files = projectsDir().listFiles();
        if (files != null) {
            for (File f : files) if (f.isDirectory()) projects.add(f);
        }
        projects.sort((a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        long bytes = 0;
        for (File p : projects) bytes += sizeOf(p);
        if (statProjects != null) statProjects.setText(String.valueOf(projects.size()));
        if (statSize != null) {
            statSize.setText(bytes < 1048576
                    ? String.format(Locale.US, "%.0f KB", bytes / 1024.0)
                    : String.format(Locale.US, "%.1f MB", bytes / 1048576.0));
        }
        renderResults();
    }

    private Set<String> favorites() {
        SharedPreferences prefs = getSharedPreferences("forge_favorites", MODE_PRIVATE);
        Set<String> favs = prefs.getStringSet("projects", new HashSet<>());
        return favs == null ? new HashSet<>() : new HashSet<>(favs);
    }

    private void toggleFavorite(String name) {
        Set<String> favs = favorites();
        if (!favs.remove(name)) favs.add(name);
        getSharedPreferences("forge_favorites", MODE_PRIVATE)
                .edit().putStringSet("projects", favs).apply();
        renderResults();
    }

    private void renderResults() {
        if (resultsBox == null) return;
        resultsBox.removeAllViews();
        Set<String> favs = favorites();
        List<File> matches = new ArrayList<>();
        for (File p : projects) {
            if (filterMode == 1 && !favs.contains(p.getName())) continue;
            if (currentQuery.isEmpty()
                    || p.getName().toLowerCase(Locale.ROOT)
                            .contains(currentQuery.toLowerCase(Locale.ROOT))) {
                matches.add(p);
            }
        }
        if (filterMode == 2) {
            matches.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        }
        if (matches.isEmpty()) {
            LinearLayout empty = card(resultsBox);
            empty.setGravity(Gravity.CENTER_HORIZONTAL);
            empty.setPadding(dp(16), dp(22), dp(16), dp(22));
            empty.addView(iconBadge(resultsBox, R.drawable.ic_mtrl_search, 48, 22,
                    ForgeUi.surfaceContainer(resultsBox), ForgeUi.onSurfaceVariant(resultsBox)));
            TextView msg = text(resultsBox,
                    projects.isEmpty() ? "لا مشاريع بعد — ابدأ من قالب جاهز تحت"
                            : filterMode == 1 ? "لا مفضلة بعد — اضغط نجمة أي مشروع"
                            : "لا توجد مشاريع مطابقة لبحثك",
                    14, false, true);
            msg.setGravity(Gravity.CENTER);
            msg.setPadding(0, dp(10), 0, 0);
            empty.addView(msg);
            resultsBox.addView(empty);
            return;
        }
        int shown = 0;
        for (File p : matches) {
            if (shown++ >= 6 && currentQuery.isEmpty()) break;
            resultsBox.addView(projectRow(p, favs.contains(p.getName())));
        }
        if (matches.size() > shown && currentQuery.isEmpty()) {
            TextView more = text(resultsBox,
                    "و" + (matches.size() - shown) + " مشروع آخر — ابحث للوصول إليه",
                    12, false, true);
            more.setGravity(Gravity.CENTER);
            more.setPadding(0, dp(8), 0, 0);
            resultsBox.addView(more);
        }
    }

    private View projectRow(File project, boolean favorite) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(ForgeUi.cardBg(row, this));
        row.setPadding(dp(14), dp(12), dp(14), dp(12));
        row.setLayoutParams(lpMargins(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4, 0, 4));
        row.addView(iconBadge(row, R.drawable.ic_mtrl_folder, 42, 20,
                ForgeUi.surfaceContainer(row), ForgeUi.GOLD));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams cp = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.weight = 1;
        cp.setMarginStart(dp(12));
        col.setLayoutParams(cp);
        col.addView(text(row, project.getName(), 15, true, false));
        String when = new SimpleDateFormat("d MMM yyyy", new Locale("ar"))
                .format(new Date(project.lastModified()));
        col.addView(text(row, "آخر تعديل " + when, 12, false, true));
        row.addView(col);

        ImageView star = icon(row, R.drawable.ic_mtrl_star, 24,
                favorite ? ForgeUi.GOLD : ForgeUi.onSurfaceVariant(row));
        star.setPadding(dp(10), dp(10), dp(10), dp(10));
        star.setLayoutParams(lp(dp(44), dp(44)));
        star.setContentDescription(favorite ? "إزالة من المفضلة" : "إضافة للمفضلة");
        star.setOnClickListener(v -> toggleFavorite(project.getName()));
        row.addView(star);
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> showProjectStats(project));
        ForgeUi.pressable(row);
        return row;
    }

    private int countFiles(File f) {
        if (f.isFile()) return 1;
        int n = 0;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) n += countFiles(k);
        return n;
    }

    private void showProjectStats(File project) {
        long bytes = sizeOf(project);
        String size = bytes < 1048576
                ? String.format(Locale.US, "%.0f KB", bytes / 1024.0)
                : String.format(Locale.US, "%.1f MB", bytes / 1048576.0);
        String when = new SimpleDateFormat("d MMM yyyy — HH:mm", new Locale("ar"))
                .format(new Date(project.lastModified()));
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(project.getName())
                .setMessage("الحجم: " + size
                        + "\nعدد الملفات: " + countFiles(project)
                        + "\nآخر تعديل: " + when
                        + "\n\nافتح المشروع من صفحة المشاريع للتحرير والبناء.")
                .setPositiveButton("تمام", null)
                .show();
    }

    private void pickRestoreFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");
        try {
            startActivityForResult(intent, REQUEST_RESTORE);
        } catch (Exception e) {
            Toast.makeText(this, "لا يوجد تطبيق لاختيار الملفات", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_RESTORE || resultCode != RESULT_OK
                || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        Toast.makeText(this, "جارٍ استعادة النسخة الاحتياطية…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                File destRoot = projectsDir().getCanonicalFile();
                destRoot.mkdirs();
                int restored = 0;
                try (ZipInputStream zis = new ZipInputStream(
                        getContentResolver().openInputStream(uri))) {
                    ZipEntry entry;
                    byte[] buf = new byte[8192];
                    while ((entry = zis.getNextEntry()) != null) {
                        File out = new File(destRoot, entry.getName()).getCanonicalFile();
                        if (!out.getPath().startsWith(destRoot.getPath())) continue;
                        if (entry.isDirectory()) {
                            out.mkdirs();
                            continue;
                        }
                        if (out.getParentFile() != null) out.getParentFile().mkdirs();
                        try (FileOutputStream fos = new FileOutputStream(out)) {
                            int n;
                            while ((n = zis.read(buf)) > 0) fos.write(buf, 0, n);
                        }
                        restored++;
                    }
                }
                int count = restored;
                runOnUiThread(() -> {
                    Toast.makeText(this, "تمت الاستعادة: " + count + " ملف",
                            Toast.LENGTH_LONG).show();
                    loadProjects();
                });
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this,
                        "فشلت الاستعادة: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void backupAll(View button) {
        button.setEnabled(false);
        Toast.makeText(this, "جارٍ النسخ الاحتياطي…", Toast.LENGTH_SHORT).show();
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
                runOnUiThread(() -> {
                    button.setEnabled(true);
                    Toast.makeText(this, "تم النسخ الاحتياطي في SketchForgeBackups",
                            Toast.LENGTH_LONG).show();
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    button.setEnabled(true);
                    Toast.makeText(this, "فشل النسخ الاحتياطي: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
            }
        }).start();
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
            scroll.smoothScrollTo(0, 0);
        } catch (Exception e) {
            Toast.makeText(this, "فشل إنشاء القالب: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    // ------------------------------------------------------------------ UI

    private View statCard(View anchor, int iconRes, String value, String label,
                          boolean goldValue) {
        LinearLayout c = card(anchor);
        c.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams p = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.weight = 1;
        p.setMargins(dp(4), 0, dp(4), 0);
        c.setLayoutParams(p);
        c.addView(iconBadge(anchor, iconRes, 36, 18,
                ForgeUi.surfaceContainer(anchor), ForgeUi.GOLD));
        TextView v = text(anchor, value, 20, true, false);
        if (goldValue) v.setTextColor(ForgeUi.GOLD);
        v.setPadding(0, dp(8), 0, 0);
        c.addView(v);
        c.addView(text(anchor, label, 12, false, true));
        return c;
    }

    private View toolRow(View anchor, int iconRes, String title, String subtitle,
                         String chip, View.OnClickListener listener) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(ForgeUi.cardBg(row, this));
        row.setPadding(dp(14), dp(14), dp(14), dp(14));
        row.setLayoutParams(lpMargins(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4, 0, 4));
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(listener);
        ForgeUi.pressable(row);
        row.addView(iconBadge(row, iconRes, 46, 22,
                ForgeUi.surfaceContainer(row), ForgeUi.GOLD));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams cp = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.weight = 1;
        cp.setMarginStart(dp(12));
        col.setLayoutParams(cp);
        col.addView(text(row, title, 15, true, false));
        col.addView(text(row, subtitle, 12, false, true));
        row.addView(col);

        if (chip != null) {
            TextView chipView = text(row, chip, 11, true, false);
            chipView.setTextColor(0xFF2B2118);
            chipView.setBackground(rounded(ForgeUi.GOLD, 12));
            chipView.setPadding(dp(10), dp(4), dp(10), dp(4));
            LinearLayout.LayoutParams chipLp = lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            chipLp.setMarginEnd(dp(8));
            chipView.setLayoutParams(chipLp);
            row.addView(chipView);
        }
        ImageView chevron = icon(row, R.drawable.ic_mtrl_chevron_right_24, 20,
                ForgeUi.onSurfaceVariant(row));
        chevron.setRotation(180f); // point toward reading direction end (RTL)
        row.addView(chevron);
        return row;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        scroll = new ScrollView(this);
        scroll.setBackgroundColor(ForgeUi.surface(scroll));
        scroll.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(32));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        scroll.addView(root);

        // Header: logo badge + name + one primary action
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(iconBadge(root, R.drawable.ic_mtrl_design, 54, 26,
                ForgeUi.surfaceContainer(root), ForgeUi.GOLD));
        LinearLayout headerCol = new LinearLayout(this);
        headerCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams hcp = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT);
        hcp.weight = 1;
        hcp.setMarginStart(dp(14));
        headerCol.setLayoutParams(hcp);
        TextView appName = text(root, "SketchForge Studio", 22, true, false);
        headerCol.addView(appName);
        headerCol.addView(text(root, "قوالب وبحث وأدوات مطور في مكان واحد", 13, false, true));
        header.addView(headerCol);
        root.addView(header);

        MaterialButton primary = new MaterialButton(this);
        primary.setText("مشروع جديد من قالب");
        primary.setAllCaps(false);
        primary.setTextSize(15);
        primary.setTypeface(Typeface.DEFAULT_BOLD);
        primary.setTextColor(0xFF2B2118);
        primary.setBackgroundTintList(android.content.res.ColorStateList.valueOf(ForgeUi.GOLD));
        primary.setCornerRadius(dp(16));
        primary.setIcon(ContextCompat.getDrawable(this, R.drawable.ic_mtrl_add));
        primary.setIconTint(android.content.res.ColorStateList.valueOf(0xFF2B2118));
        primary.setLayoutParams(lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, dp(54), 0, 18, 0, 4));
        primary.setOnClickListener(v -> {
            if (templatesSection != null) {
                scroll.smoothScrollTo(0, Math.max(0, templatesSection.getTop() - dp(12)));
            }
        });
        root.addView(primary);

        // Stats row
        sectionTitle(root, "نظرة سريعة", null);
        LinearLayout statsRow = new LinearLayout(this);
        statsRow.setOrientation(LinearLayout.HORIZONTAL);
        statsRow.setLayoutParams(lpMargins(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, -4, 0, -4, 0));
        View projectsCard = statCard(root, R.drawable.ic_mtrl_folder, "0", "مشروع", false);
        statProjects = (TextView) ((LinearLayout) projectsCard).getChildAt(1);
        statsRow.addView(projectsCard);
        View sizeCard = statCard(root, R.drawable.ic_mtrl_database_added, "0 KB", "الحجم الكلي", false);
        statSize = (TextView) ((LinearLayout) sizeCard).getChildAt(1);
        statsRow.addView(sizeCard);
        statsRow.addView(statCard(root, R.drawable.ic_mtrl_material3, "49+", "عنصر Material 3", true));
        root.addView(statsRow);

        // Instant search
        sectionTitle(root, "مشاريعك", "الأحدث أولًا");
        EditText input = new EditText(this);
        input.setHint("ابحث عن مشروع…");
        input.setSingleLine(true);
        input.setTextSize(15);
        input.setTextColor(ForgeUi.onSurface(root));
        input.setHintTextColor(ForgeUi.onSurfaceVariant(root));
        input.setBackground(rounded(ForgeUi.surfaceContainer(root), 28));
        input.setPadding(dp(20), dp(14), dp(20), dp(14));
        android.graphics.drawable.Drawable searchIcon =
                ContextCompat.getDrawable(this, R.drawable.ic_mtrl_search);
        if (searchIcon != null) {
            searchIcon.setTint(ForgeUi.onSurfaceVariant(root));
            searchIcon.setBounds(0, 0, dp(20), dp(20));
            input.setCompoundDrawablesRelative(searchIcon, null, null, null);
            input.setCompoundDrawablePadding(dp(10));
        }
        input.setLayoutParams(lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, dp(54), 0, 0, 0, 8));
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                currentQuery = s.toString().trim();
                renderResults();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        root.addView(input);
        LinearLayout filterRow = new LinearLayout(this);
        filterRow.setOrientation(LinearLayout.HORIZONTAL);
        filterRow.setLayoutParams(lpMargins(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8));
        String[] filterLabels = {"الكل", "المفضلة", "بالاسم أ–ي"};
        TextView[] filterChips = new TextView[filterLabels.length];
        for (int i = 0; i < filterLabels.length; i++) {
            final int mode = i;
            TextView chip = text(root, filterLabels[i], 13, true, false);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(16), dp(9), dp(16), dp(9));
            chip.setClickable(true);
            chip.setFocusable(true);
            LinearLayout.LayoutParams chipLp = lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            chipLp.setMarginEnd(dp(8));
            chip.setLayoutParams(chipLp);
            filterChips[i] = chip;
            chip.setOnClickListener(v -> {
                filterMode = mode;
                for (int j = 0; j < filterChips.length; j++) {
                    boolean active = j == filterMode;
                    filterChips[j].setBackground(rounded(
                            active ? ForgeUi.GOLD : ForgeUi.surfaceContainer(root), 20));
                    filterChips[j].setTextColor(active ? 0xFF2B2118
                            : ForgeUi.onSurfaceVariant(root));
                }
                renderResults();
            });
            ForgeUi.pressable(chip);
            filterRow.addView(chip);
        }
        filterChips[0].setBackground(rounded(ForgeUi.GOLD, 20));
        filterChips[0].setTextColor(0xFF2B2118);
        for (int i = 1; i < filterChips.length; i++) {
            filterChips[i].setBackground(rounded(ForgeUi.surfaceContainer(root), 20));
            filterChips[i].setTextColor(ForgeUi.onSurfaceVariant(root));
        }
        root.addView(filterRow);
        resultsBox = new LinearLayout(this);
        resultsBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(resultsBox);

        // Templates grid
        LinearLayout templatesTitle = new LinearLayout(this);
        templatesTitle.setOrientation(LinearLayout.VERTICAL);
        root.addView(templatesTitle);
        templatesSection = templatesTitle;
        sectionTitle(templatesTitle, "قوالب جاهزة للبدء", "اضغط للإنشاء");
        String[][] templates = {
                {"تطبيق ملاحظات", "اكتب واحفظ ملاحظاتك", "article"},
                {"آلة حاسبة", "عمليات حسابية أنيقة", "numbers"},
                {"قائمة مهام", "نظّم يومك بمهام", "checklist"},
                {"مشغّل موسيقى", "قائمة تشغيل وتحكم", "music"},
                {"متصفح ويب", "تصفح بسيط وسريع", "web"},
                {"لعبة تخمين", "خمّن الرقم الصحيح", "puzzle"},
                {"تطبيق طقس", "حالة الجو اليوم", "bulb"},
                {"دردشة محلية", "رسائل داخل الجهاز", "chat"},
                {"متجر بسيط", "منتجات وسلة شراء", "store"},
                {"ملف شخصي", "صفحة تعريف أنيقة", "person"},
                {"مؤقّت تركيز", "جلسات عمل وراحة", "timer"},
                {"لوحة رسم", "ارسم بألوان هادئة", "palette"},
        };
        java.util.Map<String, Integer> templateIcons = new java.util.HashMap<>();
        templateIcons.put("article", R.drawable.ic_mtrl_article);
        templateIcons.put("numbers", R.drawable.ic_mtrl_numbers);
        templateIcons.put("checklist", R.drawable.ic_mtrl_checklist);
        templateIcons.put("music", R.drawable.ic_mtrl_music);
        templateIcons.put("web", R.drawable.ic_mtrl_web);
        templateIcons.put("puzzle", R.drawable.ic_mtrl_puzzle);
        templateIcons.put("bulb", R.drawable.ic_mtrl_bulb);
        templateIcons.put("chat", R.drawable.ic_mtrl_chat);
        templateIcons.put("store", R.drawable.ic_mtrl_store);
        templateIcons.put("person", R.drawable.ic_mtrl_person);
        templateIcons.put("timer", R.drawable.ic_mtrl_timer);
        templateIcons.put("palette", R.drawable.ic_mtrl_palette);
        for (int i = 0; i < templates.length; i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setLayoutParams(lpMargins(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, -4, 4, -4, 4));
            for (int j = i; j < Math.min(i + 2, templates.length); j++) {
                String[] t = templates[j];
                LinearLayout card = card(root);
                LinearLayout.LayoutParams cp = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT);
                cp.weight = 1;
                cp.setMargins(dp(4), 0, dp(4), 0);
                card.setLayoutParams(cp);
                card.setMinimumHeight(dp(118));
                card.setClickable(true);
                card.setFocusable(true);
                card.setOnClickListener(v -> createFromTemplate(t[0]));
                ForgeUi.pressable(card);
                card.addView(iconBadge(root, templateIcons.get(t[2]), 44, 21,
                        ForgeUi.surfaceContainer(root), ForgeUi.GOLD));
                TextView name = text(root, t[0], 15, true, false);
                name.setPadding(0, dp(10), 0, 0);
                card.addView(name);
                card.addView(text(root, t[1], 12, false, true));
                row.addView(card);
            }
            if (templates.length % 2 == 1 && i == templates.length - 1) {
                View spacer = new View(this);
                LinearLayout.LayoutParams sp = lp(0, 1);
                sp.weight = 1;
                sp.setMargins(dp(4), 0, dp(4), 0);
                spacer.setLayoutParams(sp);
                row.addView(spacer);
            }
            root.addView(row);
        }

        // Developer & agent tools
        sectionTitle(root, "أدوات المطور والوكيل", null);
        root.addView(toolRow(root, R.drawable.ic_mtrl_terminal, "Terminal",
                "طرفية لينكس داخل مساحة المشروع", null,
                v -> startActivity(new Intent(this, ForgeTerminalActivity.class))));
        root.addView(toolRow(root, R.drawable.ic_mtrl_link, "MCP — تحكم الوكيل",
                "اتصال آمن بتوكن للتحكم الكامل", "توكن",
                v -> startActivity(new Intent(this, McpActivity.class))));
        root.addView(toolRow(root, R.drawable.ic_mtrl_palette, "مكتبة أيقونات Material",
                "٢١٩١ أيقونة × ٥ أنماط مع بحث", null,
                v -> startActivity(new Intent(this, MaterialIconLibraryActivity.class))));
        root.addView(toolRow(root, R.drawable.ic_mtrl_swap_vertical, "تحويل المشاريع",
                "Sketchware ↔ Android Studio رايح جاي", "جديد",
                v -> startActivity(new Intent(this, ConvertActivity.class))));

        // Shortcuts
        sectionTitle(root, "أدوات واختصارات", null);
        root.addView(toolRow(root, R.drawable.ic_mtrl_star, "المفضلة",
                "مشاريعك المميزة بنجمة", null, v -> {
                    currentQuery = "";
                    input.setText("");
                    Set<String> favs = favorites();
                    Toast.makeText(this, favs.isEmpty()
                            ? "لا مفضلة بعد — اضغط نجمة أي مشروع"
                            : "المفضلة: " + String.join("، ", favs), Toast.LENGTH_LONG).show();
                }));
        View backupRow = toolRow(root, R.drawable.ic_mtrl_save, "نسخ احتياطي ZIP",
                "كل المشاريع في ملف واحد", null, null);
        backupRow.setOnClickListener(v -> backupAll(backupRow));
        root.addView(backupRow);
        root.addView(toolRow(root, R.drawable.ic_mtrl_restore, "استعادة نسخة احتياطية",
                "اختر ملف ZIP لاستعادة مشاريعك", null,
                v -> pickRestoreFile()));
        root.addView(toolRow(root, R.drawable.ic_mtrl_settings, "الإعدادات",
                "مظهر وبلوكات ومكونات", null,
                v -> startActivity(new Intent(this, SettingsActivity.class))));
        root.addView(toolRow(root, R.drawable.ic_mtrl_info, "حول التطبيق",
                "الإصدار وسجل التغييرات", null,
                v -> startActivity(new Intent(this, AboutActivity.class))));

        MaterialButton back = ForgeUi.outlinedButton(this, "رجوع للمشاريع", v -> finish());
        LinearLayout.LayoutParams bp = (LinearLayout.LayoutParams) back.getLayoutParams();
        bp.setMargins(0, dp(22), 0, 0);
        back.setLayoutParams(bp);
        root.addView(back);

        setContentView(scroll);
        ForgeUi.enterTransition(this);
        ForgeUi.staggerChildren(root);
        loadProjects();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProjects();
    }
}
