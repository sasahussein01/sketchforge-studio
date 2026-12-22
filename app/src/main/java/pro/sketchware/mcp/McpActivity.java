package pro.sketchware.mcp;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import pro.sketchware.ForgeUi;
import pro.sketchware.R;

/**
 * MCP control screen — fully automatic public tunnel.
 *
 * One tap on «تفعيل الاتصال للوكيل» starts the token-protected MCP server
 * AND an account-free public tunnel (bore.pub, localtunnel fallback)
 * implemented inside the app. No commands, no IP editing, no account.
 * The screen shows the public URL, the token and a ready-to-send agent
 * connection code with copy/share. Stop is instant and invalidates both
 * the tunnel and the token.
 */
public class McpActivity extends AppCompatActivity {

    private TextView status;
    private TextView code;
    private TextView logView;
    private MaterialButton toggleButton;
    private View statusDot;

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

    private void copy(String label, String value) {
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(label, value));
            Toast.makeText(this, "تم النسخ — ابعته للوكيل", Toast.LENGTH_SHORT).show();
        }
    }

    private String connectionCode() {
        ForgeMcpServer server = ForgeMcpServer.get(this);
        ForgeTunnel tunnel = ForgeTunnel.get();
        if (!server.isRunning()) return "";
        if (tunnel.isConnected()) {
            return "كود اتصال الوكيل (SketchForge MCP):\n"
                    + "العنوان: " + tunnel.publicUrl()
                    + "\nالتوكن: " + server.token();
        }
        return "العنوان المحلي: http://" + server.localAddress() + ":" + ForgeMcpServer.PORT
                + "\nالتوكن: " + server.token();
    }

    private void refresh() {
        ForgeMcpServer server = ForgeMcpServer.get(this);
        ForgeTunnel tunnel = ForgeTunnel.get();
        boolean running = server.isRunning();
        switch (tunnel.state()) {
            case CONNECTED:
                status.setText("متصل — الرابط العام جاهز للوكيل ✅");
                statusDot.setBackground(ForgeUi.rounded(0xFF3FA46A, 5, this));
                code.setText(connectionCode()
                        + "\n\nانسخ الكود ده وابعه للوكيل، هيتصل ويتحكم في المشروع على طول."
                        + " النفق عبر " + tunnel.provider() + " وتلقائي بالكامل.");
                break;
            case CONNECTING:
                status.setText("جارٍ فتح النفق العام تلقائيًا…");
                statusDot.setBackground(ForgeUi.rounded(ForgeUi.GOLD, 5, this));
                code.setText("استنى ثواني، بنجهز رابطًا عامًا من غير أي أوامر أو إعدادات…");
                break;
            case ERROR:
                status.setText("النفق العام فشل — جرّب تاني");
                statusDot.setBackground(ForgeUi.rounded(0xFFC0453E, 5, this));
                code.setText("تعذر فتح النفق العام تلقائيًا.\n" + tunnel.error()
                        + "\n\nتأكد من الإنترنت واضغط «إيقاف» ثم فعّل من جديد."
                        + (running ? "\n\n" + connectionCode()
                        + "\n(العنوان المحلي يعمل داخل شبكتك فقط)" : ""));
                break;
            default:
                status.setText(running ? "يعمل محليًا فقط" : "متوقف");
                statusDot.setBackground(ForgeUi.rounded(
                        running ? ForgeUi.GOLD : 0xFF9A958A, 5, this));
                code.setText(running
                        ? connectionCode() + "\n(داخل شبكتك فقط)"
                        : "اضغط الزر تحت وكل شيء هيتم تلقائيًا: تشغيل MCP وفتح نفق"
                                + " عام ورابط جاهز للوكيل — من غير أوامر ولا IP ولا حساب.");
                break;
        }
        toggleButton.setText(running || tunnel.state() == ForgeTunnel.State.CONNECTING
                ? "إيقاف الاتصال فورًا" : "تفعيل الاتصال للوكيل");
        StringBuilder sb = new StringBuilder();
        for (String s : server.log) sb.append(s).append('\n');
        logView.setText(sb.length() == 0 ? "لا نشاط بعد." : sb.toString().trim());
    }

    private void toggle() {
        ForgeMcpServer server = ForgeMcpServer.get(this);
        ForgeTunnel tunnel = ForgeTunnel.get();
        try {
            if (server.isRunning() || tunnel.state() == ForgeTunnel.State.CONNECTING) {
                tunnel.stop();
                server.stop();
                Toast.makeText(this, "تم الإيقاف وإلغاء التوكن والنفق",
                        Toast.LENGTH_SHORT).show();
            } else {
                server.start();
                tunnel.start(ForgeMcpServer.PORT);
                Toast.makeText(this, "جارٍ تجهيز الرابط العام…", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "فشل: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
        refresh();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(ForgeUi.surface(scroll));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(32));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        scroll.addView(root);

        // Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout badge = new LinearLayout(this);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(ForgeUi.rounded(ForgeUi.surfaceContainer(root), 27, this));
        badge.setLayoutParams(lp(dp(54), dp(54)));
        ImageView headerIcon = new ImageView(this);
        headerIcon.setImageResource(R.drawable.ic_mtrl_link);
        headerIcon.setColorFilter(ForgeUi.GOLD);
        headerIcon.setLayoutParams(lp(dp(26), dp(26)));
        badge.addView(headerIcon);
        header.addView(badge);
        LinearLayout headerCol = new LinearLayout(this);
        headerCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams hcp = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT);
        hcp.weight = 1;
        hcp.setMarginStart(dp(14));
        headerCol.setLayoutParams(hcp);
        headerCol.addView(ForgeUi.text(this, root, "MCP — تحكم الوكيل", 21, true, false));
        headerCol.addView(ForgeUi.text(this, root,
                "ضغطة واحدة: رابط عام وتوكن جاهزان للوكيل، تلقائيًا بالكامل",
                13, false, true));
        header.addView(headerCol);
        root.addView(header);

        // One-tap automatic connection
        LinearLayout main = ForgeUi.section(this, root, "الاتصال التلقائي للوكيل");
        LinearLayout statusRow = new LinearLayout(this);
        statusRow.setOrientation(LinearLayout.HORIZONTAL);
        statusRow.setGravity(Gravity.CENTER_VERTICAL);
        statusDot = new View(this);
        statusDot.setLayoutParams(lp(dp(10), dp(10)));
        statusRow.addView(statusDot);
        status = ForgeUi.text(this, root, "", 16, true, false);
        LinearLayout.LayoutParams sp = lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        sp.setMarginStart(dp(8));
        status.setLayoutParams(sp);
        statusRow.addView(status);
        main.addView(statusRow);

        code = ForgeUi.text(this, root, "", 14, false, true);
        code.setPadding(0, dp(10), 0, dp(10));
        code.setTextIsSelectable(true);
        main.addView(code);

        toggleButton = new MaterialButton(this);
        toggleButton.setAllCaps(false);
        toggleButton.setTextSize(16);
        toggleButton.setTypeface(Typeface.DEFAULT_BOLD);
        toggleButton.setTextColor(0xFF2B2118);
        toggleButton.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(ForgeUi.GOLD));
        toggleButton.setCornerRadius(dp(16));
        toggleButton.setLayoutParams(lpMargins(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(56), 0, 4, 0, 4));
        toggleButton.setOnClickListener(v -> toggle());
        main.addView(toggleButton);

        main.addView(ForgeUi.button(this, "نسخ كود اتصال الوكيل",
                v -> {
                    String c = connectionCode();
                    if (c.isEmpty()) {
                        Toast.makeText(this, "فعّل الاتصال أولًا", Toast.LENGTH_SHORT).show();
                    } else {
                        copy("mcp-agent-code", c);
                    }
                }));
        main.addView(ForgeUi.outlinedButton(this, "مشاركة كود الاتصال",
                v -> {
                    String c = connectionCode();
                    if (c.isEmpty()) {
                        Toast.makeText(this, "فعّل الاتصال أولًا", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Intent share = new Intent(Intent.ACTION_SEND);
                    share.setType("text/plain");
                    share.putExtra(Intent.EXTRA_TEXT, c);
                    startActivity(Intent.createChooser(share, "كود اتصال الوكيل"));
                }));

        TextView warn = ForgeUi.text(this, root,
                "⚠ تحذير أمني: التفعيل يفتح نفقًا عامًا على الإنترنت لخادم MCP"
                        + " المحمي بتوكن قوي. شارك الكود مع وكيلك فقط ولا تنشره،"
                        + " وأوقف الاتصال فور انتهائك — الإيقاف فوري ويلغي التوكن"
                        + " والنفق، وكل تفعيل جديد برابط وتوكن جديدين.",
                13, false, true);
        warn.setPadding(0, dp(12), 0, 0);
        main.addView(warn);

        // Activity log
        LinearLayout logCard = ForgeUi.section(this, root, "سجل النشاط");
        logView = ForgeUi.text(this, root, "", 13, false, true);
        logCard.addView(logView);
        logCard.addView(ForgeUi.outlinedButton(this, "تحديث السجل", v -> refresh()));

        setContentView(scroll);
        ForgeUi.enterTransition(this);
        ForgeUi.staggerChildren(root);

        ForgeTunnel.get().setListener(() -> runOnUiThread(this::refresh));
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        ForgeTunnel.get().setListener(() -> runOnUiThread(this::refresh));
        refresh();
    }

    @Override
    protected void onDestroy() {
        ForgeTunnel.get().setListener(null);
        super.onDestroy();
    }
}
