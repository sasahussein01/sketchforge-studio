package pro.sketchware.terminal;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import pro.sketchware.ForgeUi;

/**
 * Forge Terminal: a Linux shell (sh) inside the Sketchware workspace,
 * styled like the rest of the app. Helps the owner and, through the
 * restricted MCP run_command tool, an authorized agent.
 */
public class ForgeTerminalActivity extends AppCompatActivity {

    private TextView output;
    private ScrollView scroll;
    private EditText input;
    private TextView prompt;
    private File cwd;
    private final List<String> history = new ArrayList<>();
    private int historyIndex = -1;
    private volatile boolean busy;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        cwd = ForgeShell.workspaceDir();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ForgeUi.surface(root));
        root.setPadding(ForgeUi.dp(this, 16), ForgeUi.dp(this, 16),
                ForgeUi.dp(this, 16), ForgeUi.dp(this, 12));

        ForgeUi.header(this, root, "Terminal — الطرفية",
                "بيئة لينكس (sh) داخل مساحة Sketchware • اكتب help للمساعدة");

        // Quick commands
        HorizontalScrollView chipsScroll = new HorizontalScrollView(this);
        chipsScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        String[] quick = {"ls -la", "pwd", "ls projects", "ls data",
                "du -sh .", "uname -a", "env", "clear", "help"};
        for (String q : quick) {
            Chip chip = new Chip(this);
            chip.setText(q);
            chip.setCheckable(false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, ForgeUi.dp(this, 8), ForgeUi.dp(this, 8));
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> run(q));
            chips.addView(chip);
        }
        chipsScroll.addView(chips);
        root.addView(chipsScroll);

        // Output console: surface container card, monospace text
        scroll = new ScrollView(this);
        scroll.setBackground(ForgeUi.cardBg(root, this));
        scroll.setPadding(ForgeUi.dp(this, 14), ForgeUi.dp(this, 12),
                ForgeUi.dp(this, 14), ForgeUi.dp(this, 12));
        output = new TextView(this);
        output.setTypeface(Typeface.MONOSPACE);
        output.setTextSize(13);
        output.setTextColor(ForgeUi.onSurface(root));
        output.setTextIsSelectable(true);
        scroll.addView(output);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollLp.setMargins(0, ForgeUi.dp(this, 4), 0, ForgeUi.dp(this, 10));
        scroll.setLayoutParams(scrollLp);
        root.addView(scroll);

        prompt = ForgeUi.text(this, root, promptText(), 13, true, true);
        prompt.setTypeface(Typeface.MONOSPACE);
        root.addView(prompt);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        input = new EditText(this);
        input.setHint("اكتب أمرًا… مثال: ls -la");
        input.setSingleLine(true);
        input.setTypeface(Typeface.MONOSPACE);
        input.setTextSize(14);
        input.setTextColor(ForgeUi.onSurface(root));
        input.setHintTextColor(ForgeUi.onSurfaceVariant(root));
        input.setBackground(ForgeUi.rounded(ForgeUi.surfaceContainer(root), 16, this));
        input.setPadding(ForgeUi.dp(this, 14), ForgeUi.dp(this, 12),
                ForgeUi.dp(this, 14), ForgeUi.dp(this, 12));
        input.setImeOptions(EditorInfo.IME_ACTION_SEND);
        input.setOnEditorActionListener((v, actionId, event) -> {
            submit();
            return true;
        });
        LinearLayout.LayoutParams inputLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        inputLp.setMargins(0, 0, ForgeUi.dp(this, 8), 0);
        input.setLayoutParams(inputLp);
        row.addView(input);

        MaterialButton send = new MaterialButton(this, null,
                com.google.android.material.R.attr.materialButtonStyle);
        send.setText("تنفيذ");
        send.setAllCaps(false);
        send.setCornerRadius(ForgeUi.dp(this, 16));
        send.setOnClickListener(v -> submit());
        row.addView(send);

        MaterialButton hist = new MaterialButton(this, null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle);
        hist.setText("↑");
        hist.setCornerRadius(ForgeUi.dp(this, 16));
        LinearLayout.LayoutParams histLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        histLp.setMargins(ForgeUi.dp(this, 8), 0, 0, 0);
        hist.setLayoutParams(histLp);
        hist.setOnClickListener(v -> {
            if (!history.isEmpty()) {
                historyIndex = Math.max(0, historyIndex - 1);
                input.setText(history.get(historyIndex));
                input.setSelection(input.getText().length());
            }
        });
        row.addView(hist);
        root.addView(row);

        setContentView(root);
        ForgeUi.enterTransition(this);
        ForgeUi.staggerChildren(root);
        append(ForgeShell.helpText() + "\n");
    }

    private String promptText() {
        return "forge:" + cwd.getAbsolutePath() + " $";
    }

    private void append(String s) {
        output.append(s);
        scroll.post(() -> scroll.fullScroll(ScrollView.FOCUS_DOWN));
    }

    private void submit() {
        String cmd = input.getText().toString().trim();
        input.setText("");
        if (!cmd.isEmpty()) run(cmd);
    }

    private void run(String cmd) {
        if (busy) {
            append("[مشغول بتنفيذ أمر سابق…]\n");
            return;
        }
        history.add(cmd);
        historyIndex = history.size();
        append("\n$ " + cmd + "\n");
        if (cmd.equals("clear")) {
            output.setText("");
            return;
        }
        if (cmd.equals("help")) {
            append(ForgeShell.helpText() + "\n");
            return;
        }
        if (cmd.equals("exit")) {
            finish();
            return;
        }
        if (cmd.startsWith("cd ") || cmd.equals("cd")) {
            String target = cmd.length() > 3 ? cmd.substring(3).trim() : "~";
            File next = target.equals("~") ? ForgeShell.workspaceDir()
                    : target.startsWith("/") ? new File(target) : new File(cwd, target);
            try {
                next = next.getCanonicalFile();
            } catch (Exception ignored) {
            }
            if (next.isDirectory()) {
                cwd = next;
                prompt.setText(promptText());
            } else {
                append("cd: لا يوجد مجلد: " + target + "\n");
            }
            return;
        }
        busy = true;
        File runCwd = cwd;
        new Thread(() -> {
            try {
                ForgeShell.Result r = ForgeShell.runOwner(cmd, runCwd);
                runOnUiThread(() -> {
                    if (!r.output.isEmpty()) {
                        append(r.output.endsWith("\n") ? r.output : r.output + "\n");
                    }
                    if (r.exitCode != 0) append("[exit " + r.exitCode + "]\n");
                    busy = false;
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    append("خطأ: " + e.getMessage() + "\n");
                    busy = false;
                });
            }
        }).start();
    }
}
