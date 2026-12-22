package pro.sketchware.mcp;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import pro.sketchware.ForgeUi;

/** MCP control screen: enable, show connection code/token, stop instantly. */
public class McpActivity extends AppCompatActivity {

    private TextView status;
    private TextView code;
    private TextView logView;
    private android.widget.TextView toggle;

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable bg(int color, int radius) {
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

    private android.view.View button(String label, android.view.View.OnClickListener l) {
        return ForgeUi.button(this, label, l);
    }

    private LinearLayout card(LinearLayout parent, String title) {
        return ForgeUi.section(this, parent, title);
    }

    private void refresh() {
        ForgeMcpServer server = ForgeMcpServer.get(this);
        if (server.isRunning()) {
            status.setText("الحالة: يعمل على الشبكة المحلية");
            code.setText("العنوان: http://" + server.localAddress() + ":" + ForgeMcpServer.PORT
                    + "\nالتوكن: " + server.token()
                    + "\n\nابعت العنوان والتوكن دول للوكيل (Muse) عشان يتصل ويتحكم في المشروع.");
            toggle.setText("إيقاف MCP فورًا");
        } else {
            status.setText("الحالة: متوقف");
            code.setText("فعّل MCP عشان يظهر كود الاتصال والتوكن هنا.");
            toggle.setText("تفعيل MCP");
        }
        StringBuilder sb = new StringBuilder();
        for (String s : server.log) sb.append(s).append('\n');
        logView.setText(sb.length() == 0 ? "لا نشاط بعد." : sb.toString().trim());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(ForgeUi.surface(scroll));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(20), dp(16), dp(28));
        scroll.addView(root);

        ForgeUi.header(this, root, "MCP — تحكم الوكيل",
                "خادم محلي بتوكن قوي: عناصر وبلوكات وأذونات واسم وصورة وبناء وترمينال محدود");

        LinearLayout main = card(root, "الاتصال");
        status = ForgeUi.text(this, root, "", 16, true, false);
        main.addView(status);
        code = ForgeUi.text(this, root, "", 14, false, true);
        code.setPadding(0, dp(8), 0, dp(8));
        code.setTextIsSelectable(true);
        main.addView(code);
        toggle = (TextView) button("تفعيل MCP", v -> {
            ForgeMcpServer server = ForgeMcpServer.get(this);
            try {
                if (server.isRunning()) {
                    server.stop();
                    Toast.makeText(this, "تم إيقاف MCP", Toast.LENGTH_SHORT).show();
                } else {
                    server.start();
                    Toast.makeText(this, "MCP يعمل الآن", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Toast.makeText(this, "فشل: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
            refresh();
        });
        main.addView(toggle);
        main.addView(button("نسخ كود الاتصال", v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("mcp", code.getText().toString()));
                Toast.makeText(this, "تم النسخ", Toast.LENGTH_SHORT).show();
            }
        }));

        LinearLayout tunnel = card(root, "النفق العام (Tunnel) — اختياري");
        TextView warn = text("تحذير أمني: النفق العام يعرّض خادم MCP للإنترنت. "
                + "لا تفعّله إلا لو فاهم الخطر، وشارك التوكن مع وكيلك فقط، "
                + "وأوقف MCP فور انتهائك. النفق يحتاج خدمة خارجية تختارها بنفسك "
                + "(مثل Cloudflare Tunnel) توجّه إلى المنفذ المحلي أعلاه؛ "
                + "البرنامج لا يفتح أي نفق تلقائيًا.",
                14, ForgeUi.onSurfaceVariant(root), false);
        tunnel.addView(warn);
        Switch sw = new Switch(this);
        sw.setText("أفهم التحذير وأريد إعداد نفق خارجي بنفسي");
        sw.setTextColor(ForgeUi.onSurface(root));
        sw.setPadding(0, dp(10), 0, 0);
        sw.setOnCheckedChangeListener((b, checked) -> Toast.makeText(this,
                checked ? "وجّه خدمة النفق إلى العنوان المحلي أعلاه مع التوكن"
                        : "النفق الخارجي غير مفعّل من البرنامج",
                Toast.LENGTH_LONG).show());
        tunnel.addView(sw);

        LinearLayout logCard = card(root, "سجل النشاط");
        logView = ForgeUi.text(this, root, "", 13, false, true);
        logCard.addView(logView);
        logCard.addView(button("تحديث السجل", v -> refresh()));

        setContentView(scroll);
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }
}
