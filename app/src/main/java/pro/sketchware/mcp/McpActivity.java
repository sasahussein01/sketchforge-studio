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

/** MCP control screen: enable, show connection code/token, stop instantly. */
public class McpActivity extends AppCompatActivity {

    private TextView status;
    private TextView code;
    private TextView logView;
    private Button toggle;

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

    private Button button(String label, android.view.View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(16);
        b.setTextColor(Color.parseColor("#141414"));
        b.setBackground(bg(Color.parseColor("#C8A96A"), 18));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(56));
        lp.setMargins(0, dp(6), 0, dp(6));
        b.setLayoutParams(lp);
        b.setOnClickListener(l);
        return b;
    }

    private LinearLayout card(LinearLayout parent, String title) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(16), dp(18), dp(16));
        box.setBackground(bg(Color.parseColor("#1C1C22"), 24));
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
        scroll.setBackgroundColor(Color.parseColor("#111114"));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(20), dp(16), dp(28));
        scroll.addView(root);

        TextView title = text("MCP — تحكم الوكيل", 26, Color.WHITE, true);
        title.setGravity(Gravity.CENTER);
        root.addView(title);
        TextView sub = text("خادم محلي بتوكن قوي: عناصر وبلوكات وأذونات واسم وصورة وبناء",
                14, Color.parseColor("#B8B2A7"), false);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(4), 0, dp(10));
        root.addView(sub);

        LinearLayout main = card(root, "الاتصال");
        status = text("", 16, Color.parseColor("#E8E4DA"), true);
        main.addView(status);
        code = text("", 14, Color.parseColor("#D8D2C4"), false);
        code.setPadding(0, dp(8), 0, dp(8));
        code.setTextIsSelectable(true);
        main.addView(code);
        toggle = button("تفعيل MCP", v -> {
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
                14, Color.parseColor("#E0B4B4"), false);
        tunnel.addView(warn);
        Switch sw = new Switch(this);
        sw.setText("أفهم التحذير وأريد إعداد نفق خارجي بنفسي");
        sw.setTextColor(Color.WHITE);
        sw.setPadding(0, dp(10), 0, 0);
        sw.setOnCheckedChangeListener((b, checked) -> Toast.makeText(this,
                checked ? "وجّه خدمة النفق إلى العنوان المحلي أعلاه مع التوكن"
                        : "النفق الخارجي غير مفعّل من البرنامج",
                Toast.LENGTH_LONG).show());
        tunnel.addView(sw);

        LinearLayout logCard = card(root, "سجل النشاط");
        logView = text("", 13, Color.parseColor("#CFC9BB"), false);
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
