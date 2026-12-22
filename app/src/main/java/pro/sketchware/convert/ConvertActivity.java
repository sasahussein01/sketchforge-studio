package pro.sketchware.convert;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;

import a.a.a.lC;
import a.a.a.yB;
import com.besome.sketch.design.DesignActivity;

import pro.sketchware.ForgeUi;
import pro.sketchware.R;

/**
 * Sketchware ↔ Android Studio conversion screen, in the app's own
 * calm Material 3 style: import an Android Studio project ZIP into a
 * real Sketchware project, or export any Sketchware project as a
 * Gradle Android Studio project ZIP.
 */
public class ConvertActivity extends AppCompatActivity {

    private static final int REQ_IMPORT = 7101;
    private TextView logView;
    private LinearLayout projectsBox;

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

    private LinearLayout card(View anchor) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(ForgeUi.cardBg(anchor, this));
        c.setPadding(dp(16), dp(16), dp(16), dp(16));
        c.setLayoutParams(lpMargins(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 6, 0, 6));
        return c;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(ForgeUi.surface(scroll));
        scroll.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(32));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        scroll.addView(root);

        TextView title = ForgeUi.text(this, root, "تحويل المشاريع", 22, true, false);
        root.addView(title);
        root.addView(ForgeUi.text(this, root,
                "Sketchware ↔ Android Studio في الاتجاهين", 13, false, true));

        // Import card
        LinearLayout importCard = card(root);
        importCard.addView(ForgeUi.text(this, root,
                "استيراد مشروع Android Studio", 16, true, false));
        importCard.addView(ForgeUi.text(this, root,
                "اختر ZIP مشروع Android Studio وسيتحول لمشروع Sketchware يفتح "
                        + "في المحرر بصفحاته وعناصره وبلوكاته وموارده وأذوناته.",
                13, false, true));
        MaterialButton importBtn = ForgeUi.button(this, "اختيار ZIP والاستيراد", v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.setType("application/zip");
            i.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(i, REQ_IMPORT);
        });
        importBtn.setLayoutParams(lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, dp(52), 0, 12, 0, 0));
        importCard.addView(importBtn);
        root.addView(importCard);

        // Export card
        LinearLayout exportCard = card(root);
        exportCard.addView(ForgeUi.text(this, root,
                "تصدير مشروع Sketchware إلى Android Studio", 16, true, false));
        exportCard.addView(ForgeUi.text(this, root,
                "اضغط أي مشروع لتصديره ZIP ببنية Gradle كاملة في SketchForgeExports.",
                13, false, true));
        projectsBox = new LinearLayout(this);
        projectsBox.setOrientation(LinearLayout.VERTICAL);
        exportCard.addView(projectsBox);
        root.addView(exportCard);

        // Log card
        LinearLayout logCard = card(root);
        logCard.addView(ForgeUi.text(this, root, "سجل التحويل", 16, true, false));
        logView = ForgeUi.text(this, root, "بانتظار عملية تحويل…", 13, false, true);
        logView.setGravity(Gravity.START);
        logCard.addView(logView);
        root.addView(logCard);

        MaterialButton back = ForgeUi.outlinedButton(this, "رجوع", v -> finish());
        LinearLayout.LayoutParams bp = (LinearLayout.LayoutParams) back.getLayoutParams();
        bp.setMargins(0, dp(16), 0, 0);
        back.setLayoutParams(bp);
        root.addView(back);

        setContentView(scroll);
        ForgeUi.enterTransition(this);
        ForgeUi.staggerChildren(root);
        renderProjects();
        handleAutotest(getIntent());
    }

    private void renderProjects() {
        if (projectsBox == null) return;
        projectsBox.removeAllViews();
        ArrayList<HashMap<String, Object>> projects = lC.a();
        if (projects.isEmpty()) {
            projectsBox.addView(ForgeUi.text(this, projectsBox,
                    "لا مشاريع بعد", 13, false, true));
            return;
        }
        for (HashMap<String, Object> p : projects) {
            String scId = yB.c(p, "sc_id");
            String name = yB.c(p, "my_app_name");
            MaterialButton b = ForgeUi.outlinedButton(this,
                    "تصدير: " + name + " (" + scId + ")", v -> runExport(scId));
            b.setLayoutParams(lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, dp(50), 0, 8, 0, 0));
            projectsBox.addView(b);
        }
    }

    private void setLog(String s) {
        runOnUiThread(() -> {
            if (logView != null) logView.setText(s);
        });
    }

    private void runImport(File zip) {
        setLog("جارٍ الاستيراد…");
        new Thread(() -> {
            StudioConvert.Result r = StudioConvert.importAndroidStudio(zip);
            setLog(r.log.toString());
            runOnUiThread(() -> {
                renderProjects();
                Toast.makeText(this, r.ok ? "تم الاستيراد: " + r.appName
                        : "فشل الاستيراد", Toast.LENGTH_LONG).show();
            });
            writeAutotestResult("import", r);
            if (r.ok && getIntent() != null
                    && "1".equals(getIntent().getStringExtra("autotest_open"))) {
                runOnUiThread(() -> {
                    Intent i = new Intent(this, DesignActivity.class);
                    i.putExtra("sc_id", r.scId);
                    startActivity(i);
                });
            }
        }).start();
    }

    private void runExport(String scId) {
        setLog("جارٍ التصدير…");
        new Thread(() -> {
            StudioConvert.Result r = StudioConvert.exportAndroidStudio(scId);
            setLog(r.log.toString());
            runOnUiThread(() -> Toast.makeText(this, r.ok
                    ? "تم التصدير إلى SketchForgeExports" : "فشل التصدير",
                    Toast.LENGTH_LONG).show());
            writeAutotestResult("export", r);
        }).start();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_IMPORT || resultCode != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        if (uri == null) return;
        new Thread(() -> {
            try {
                File tmp = new File(getCacheDir(), "forge_import.zip");
                try (InputStream in = getContentResolver().openInputStream(uri);
                     FileOutputStream out = new FileOutputStream(tmp)) {
                    byte[] buf = new byte[8192];
                    int n;
                    while (in != null && (n = in.read(buf)) > 0) out.write(buf, 0, n);
                }
                runImport(tmp);
            } catch (Exception e) {
                setLog("تعذر قراءة الملف: " + e.getMessage());
            }
        }).start();
    }

    /**
     * CI autotest hooks: --es autotest_import /sdcard/sample.zip
     * --es autotest_export <sc_id>. Writes result files to
     * /sdcard/SketchForgeExports/ for the test script to read.
     */
    private void handleAutotest(Intent intent) {
        if (intent == null) return;
        String imp = intent.getStringExtra("autotest_import");
        if (imp != null && !imp.isEmpty()) runImport(new File(imp));
        String exp = intent.getStringExtra("autotest_export");
        if (exp != null && !exp.isEmpty()) runExport(exp);
    }

    private void writeAutotestResult(String kind, StudioConvert.Result r) {
        try {
            File dir = new File(Environment.getExternalStorageDirectory(),
                    "SketchForgeExports");
            dir.mkdirs();
            File f = new File(dir, "convert_" + kind + "_result.txt");
            try (FileOutputStream out = new FileOutputStream(f)) {
                String s = "ok=" + r.ok + "\nsc_id=" + r.scId + "\napp=" + r.appName
                        + "\npkg=" + r.packageName + "\n"
                        + (r.outFile != null ? "out=" + r.outFile.getAbsolutePath() + "\n" : "")
                        + r.log;
                out.write(s.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }
        } catch (Exception ignored) {
        }
    }
}
