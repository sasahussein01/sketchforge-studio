package pro.sketchware.mcp;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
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

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import pro.sketchware.ForgeUi;
import pro.sketchware.R;

/**
 * MCP control screen — redesigned: clear status, local connection code,
 * and a practical public-tunnel flow. A LAN address (192.168.x.x) is only
 * reachable inside the user's network, so an outside agent needs a public
 * tunnel URL. The app never opens a tunnel by itself: the user explicitly
 * starts one (Cloudflare/ngrok/localhost.run), pastes the public URL here,
 * and gets a ready-to-send agent connection code. Stop is instant and
 * invalidates the token.
 */
public class McpActivity extends AppCompatActivity {

    private TextView status;
    private TextView code;
    private TextView logView;
    private TextView toggle;
    private TextView publicCode;
    private EditText publicUrlInput;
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
            Toast.makeText(this, "تم النسخ", Toast.LENGTH_SHORT).show();
        }
    }

    private String localUrl() {
        ForgeMcpServer server = ForgeMcpServer.get(this);
        return "http://" + server.localAddress() + ":" + ForgeMcpServer.PORT;
    }

    private String savedPublicUrl() {
        return getSharedPreferences("forge_mcp", MODE_PRIVATE)
                .getString("public_url", "");
    }

    private void refresh() {
        ForgeMcpServer server = ForgeMcpServer.get(this);
        boolean running = server.isRunning();
        status.setText(running ? "يعمل الآن — الشبكة المحلية" : "متوقف");
        statusDot.setBackground(ForgeUi.rounded(running ? 0xFF3FA46A : 0xFF9A958A, 5, this));
        code.setText(running
                ? "العنوان المحلي: " + localUrl()
                        + "\nالتوكن: " + server.token()
                        + "\n\nتنبيه: العنوان المحلي (192.168…) يعمل داخل شبكتك فقط،"
                        + " والوكيل الخارجي لن يصل إليه. للوكيل الخارجي استخدم قسم"
                        + " «النفق العام» تحت وابعث له الرابط العام مع التوكن."
                : "فعّل MCP عشان يظهر كود الاتصال والتوكن هنا.");
        toggle.setText(running ? "إيقاف MCP فورًا" : "تفعيل MCP");
        updatePublicCode();
        StringBuilder sb = new StringBuilder();
        for (String s : server.log) sb.append(s).append('\n');
        logView.setText(sb.length() == 0 ? "لا نشاط بعد." : sb.toString().trim());
    }

    private void updatePublicCode() {
        ForgeMcpServer server = ForgeMcpServer.get(this);
        String url = publicUrlInput == null ? savedPublicUrl()
                : publicUrlInput.getText().toString().trim();
        if (!server.isRunning()) {
            publicCode.setText("فعّل MCP أولًا، ثم الصق رابط النفق العام هنا.");
        } else if (url.isEmpty()) {
            publicCode.setText("بعد فتح النفق، الصق رابطه العام (https://…) هنا"
                    + " وسيظهر كود جاهز للإرسال للوكيل.");
        } else {
            publicCode.setText("كود اتصال الوكيل:\nالعنوان: " + url
                    + "\nالتوكن: " + server.token());
        }
    }

    private View stepRow(LinearLayout parent, int number, String title, String body) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutParams(lpMargins(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 6, 0, 6));
        TextView badge = ForgeUi.text(this, parent, String.valueOf(number), 13, true, false);
        badge.setTextColor(0xFF2B2118);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(ForgeUi.rounded(ForgeUi.GOLD, 14, this));
        badge.setLayoutParams(lp(dp(28), dp(28)));
        row.addView(badge);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams cp = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.weight = 1;
        cp.setMarginStart(dp(12));
        col.setLayoutParams(cp);
        col.addView(ForgeUi.text(this, parent, title, 14, true, false));
        TextView b = ForgeUi.text(this, parent, body, 13, false, true);
        b.setTextIsSelectable(true);
        col.addView(b);
        row.addView(col);
        return row;
    }

    private void testPublicUrl() {
        ForgeMcpServer server = ForgeMcpServer.get(this);
        String url = publicUrlInput.getText().toString().trim();
        if (!server.isRunning()) {
            Toast.makeText(this, "فعّل MCP أولًا", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!url.startsWith("https://") && !url.startsWith("http://")) {
            Toast.makeText(this, "الصق رابطًا عامًا صحيحًا يبدأ بـ https://",
                    Toast.LENGTH_LONG).show();
            return;
        }
        Toast.makeText(this, "جارٍ اختبار الرابط العام…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            String result;
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                conn.setRequestProperty("Authorization", "Bearer " + server.token());
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);
                byte[] payload = ("{\"jsonrpc\":\"2.0\",\"id\":1,"
                        + "\"method\":\"initialize\",\"params\":{}}")
                        .getBytes(StandardCharsets.UTF_8);
                try (OutputStream out = conn.getOutputStream()) {
                    out.write(payload);
                }
                int codeHttp = conn.getResponseCode();
                StringBuilder sb = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                        codeHttp < 400 ? conn.getInputStream() : conn.getErrorStream(),
                        StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) sb.append(line);
                }
                result = codeHttp == 200 && sb.toString().contains("result")
                        ? "الرابط العام يعمل ✅ الوكيل يقدر يتصل دلوقتي"
                        : "الرابط رد بـ " + codeHttp + " — تأكد أن النفق موجّه للمنفذ "
                                + ForgeMcpServer.PORT + " وأن MCP مفعّل";
            } catch (Exception e) {
                result = "تعذر الوصول للرابط العام: " + e.getMessage();
            }
            String message = result;
            runOnUiThread(() -> Toast.makeText(this, message, Toast.LENGTH_LONG).show());
        }).start();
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
                "عناصر وبلوكات وأذونات وبناء وترمينال محدود، بتوكن آمن", 13, false, true));
        header.addView(headerCol);
        root.addView(header);

        // Status + local code
        LinearLayout main = ForgeUi.section(this, root, "الاتصال المحلي");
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

        MaterialButton toggleButton = new MaterialButton(this);
        toggleButton.setAllCaps(false);
        toggleButton.setTextSize(15);
        toggleButton.setTypeface(Typeface.DEFAULT_BOLD);
        toggleButton.setTextColor(0xFF2B2118);
        toggleButton.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(ForgeUi.GOLD));
        toggleButton.setCornerRadius(dp(16));
        toggleButton.setLayoutParams(lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, dp(54), 0, 4, 0, 4));
        toggleButton.setOnClickListener(v -> {
            ForgeMcpServer server = ForgeMcpServer.get(this);
            try {
                if (server.isRunning()) {
                    server.stop();
                    Toast.makeText(this, "تم إيقاف MCP وإلغاء التوكن", Toast.LENGTH_SHORT).show();
                } else {
                    server.start();
                    Toast.makeText(this, "MCP يعمل الآن", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Toast.makeText(this, "فشل: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
            refresh();
        });
        toggle = toggleButton;
        main.addView(toggleButton);
        main.addView(ForgeUi.outlinedButton(this, "نسخ كود الاتصال المحلي",
                v -> copy("mcp-local", code.getText().toString())));

        // Public tunnel flow
        LinearLayout tunnel = ForgeUi.section(this, root, "النفق العام — للوكيل الخارجي");
        TextView warn = ForgeUi.text(this, root,
                "⚠ تحذير أمني: النفق العام يعرّض خادم MCP للإنترنت. لا تفتحه إلا"
                        + " بتفعيل صريح منك، وشارك التوكن مع وكيلك فقط، وأوقف MCP"
                        + " فور انتهائك — الإيقاف فوري ويلغي التوكن. البرنامج لا يفتح"
                        + " أي نفق تلقائيًا.",
                13, false, true);
        tunnel.addView(warn);
        tunnel.addView(stepRow(tunnel, 1, "فعّل MCP فوق",
                "لازم الخادم المحلي يكون شغال قبل فتح النفق."));
        tunnel.addView(stepRow(tunnel, 2, "افتح نفقًا بضغطة من أي جهاز",
                "من كمبيوتر أو تطبيق طرفية على نفس الشبكة، شغّل واحدًا من:"
                        + "\n• Cloudflare: cloudflared tunnel --url http://<ip>:" + ForgeMcpServer.PORT
                        + "\n• ngrok: ngrok http <ip>:" + ForgeMcpServer.PORT
                        + "\n• بدون حساب: ssh -R 80:<ip>:" + ForgeMcpServer.PORT + " nokey@localhost.run"
                        + "\nاستبدل <ip> بعنوان هاتفك المحلي الظاهر فوق."));
        tunnel.addView(stepRow(tunnel, 3, "الصق الرابط العام هنا",
                "الخدمة هتديك رابط https عام مؤقت. الصقه تحت وسيظهر كود جاهز."));
        tunnel.addView(stepRow(tunnel, 4, "ابعت الكود للوكيل واختبر",
                "انسخ «كود اتصال الوكيل» وابعه، واضغط اختبار للتأكد قبل الإرسال."));

        publicUrlInput = new EditText(this);
        publicUrlInput.setHint("https://example.trycloudflare.com");
        publicUrlInput.setSingleLine(true);
        publicUrlInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        publicUrlInput.setText(savedPublicUrl());
        publicUrlInput.setTextSize(14);
        publicUrlInput.setTextColor(ForgeUi.onSurface(root));
        publicUrlInput.setHintTextColor(ForgeUi.onSurfaceVariant(root));
        publicUrlInput.setBackground(ForgeUi.rounded(ForgeUi.surfaceContainer(root), 16, this));
        publicUrlInput.setPadding(dp(16), dp(14), dp(16), dp(14));
        publicUrlInput.setLayoutParams(lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, dp(54), 0, 8, 0, 4));
        publicUrlInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                getSharedPreferences("forge_mcp", MODE_PRIVATE).edit()
                        .putString("public_url", s.toString().trim()).apply();
                updatePublicCode();
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
        tunnel.addView(publicUrlInput);

        publicCode = ForgeUi.text(this, root, "", 14, false, true);
        publicCode.setPadding(0, dp(8), 0, dp(8));
        publicCode.setTextIsSelectable(true);
        tunnel.addView(publicCode);

        tunnel.addView(ForgeUi.button(this, "نسخ كود اتصال الوكيل (رابط عام + توكن)",
                v -> copy("mcp-public", publicCode.getText().toString())));
        tunnel.addView(ForgeUi.outlinedButton(this, "اختبار الرابط العام",
                v -> testPublicUrl()));
        tunnel.addView(ForgeUi.outlinedButton(this, "نسخ أمر Cloudflare Tunnel",
                v -> copy("tunnel-cmd", "cloudflared tunnel --url " + localUrl())));
        tunnel.addView(ForgeUi.outlinedButton(this, "نسخ أمر localhost.run (بدون حساب)",
                v -> {
                    ForgeMcpServer server = ForgeMcpServer.get(this);
                    copy("tunnel-cmd", "ssh -R 80:" + server.localAddress() + ":"
                            + ForgeMcpServer.PORT + " nokey@localhost.run");
                }));

        // Activity log
        LinearLayout logCard = ForgeUi.section(this, root, "سجل النشاط");
        logView = ForgeUi.text(this, root, "", 13, false, true);
        logCard.addView(logView);
        logCard.addView(ForgeUi.outlinedButton(this, "تحديث السجل", v -> refresh()));

        setContentView(scroll);
        ForgeUi.enterTransition(this);
        ForgeUi.staggerChildren(root);
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }
}
