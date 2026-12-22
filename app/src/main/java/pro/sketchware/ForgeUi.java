package pro.sketchware;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.color.MaterialColors;

/**
 * Shared SketchForge UI kit. Every Forge screen (Hub, MCP, Terminal)
 * uses the app's own Material 3 theme colors so it looks like the rest
 * of the app in light and dark: calm surfaces, tonal buttons, and the
 * champagne-gold accent only as a rare signal (a thin rule / dot),
 * never as filled button backgrounds.
 */
public final class ForgeUi {

    /** Rare accent signal only. */
    public static final int GOLD = 0xFFC8A96A;

    private ForgeUi() {
    }

    public static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static int surface(View v) {
        return MaterialColors.getColor(v, com.google.android.material.R.attr.colorSurface,
                Color.WHITE);
    }

    public static int surfaceContainer(View v) {
        return MaterialColors.getColor(v,
                com.google.android.material.R.attr.colorSurfaceContainer, Color.LTGRAY);
    }

    public static int onSurface(View v) {
        return MaterialColors.getColor(v, com.google.android.material.R.attr.colorOnSurface,
                Color.BLACK);
    }

    public static int onSurfaceVariant(View v) {
        return MaterialColors.getColor(v,
                com.google.android.material.R.attr.colorOnSurfaceVariant, Color.GRAY);
    }

    public static int primary(View v) {
        return MaterialColors.getColor(v, com.google.android.material.R.attr.colorPrimary,
                Color.BLUE);
    }

    public static int outlineVariant(View v) {
        return MaterialColors.getColor(v,
                com.google.android.material.R.attr.colorOutlineVariant, Color.LTGRAY);
    }

    public static GradientDrawable rounded(int color, int radiusDp, Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static GradientDrawable cardBg(View anchor, Context c) {
        GradientDrawable d = rounded(surfaceContainer(anchor), 20, c);
        d.setStroke(Math.max(1, dp(c, 1) / 2), outlineVariant(anchor));
        return d;
    }

    public static TextView text(Context c, View anchor, String s, float size,
                                boolean bold, boolean variant) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(variant ? onSurfaceVariant(anchor) : onSurface(anchor));
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLineSpacing(0, 1.25f);
        return t;
    }

    /** Tonal Material button matching the rest of the app. */
    public static MaterialButton button(Context c, String label,
                                        View.OnClickListener listener) {
        MaterialButton b = new MaterialButton(c, null,
                com.google.android.material.R.attr.materialButtonTonalStyle);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(15);
        b.setCornerRadius(dp(c, 16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(c, 52));
        lp.setMargins(0, dp(c, 5), 0, dp(c, 5));
        b.setLayoutParams(lp);
        b.setOnClickListener(listener);
        return b;
    }

    /** Outlined Material button for secondary actions. */
    public static MaterialButton outlinedButton(Context c, String label,
                                                View.OnClickListener listener) {
        MaterialButton b = new MaterialButton(c, null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(15);
        b.setCornerRadius(dp(c, 16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(c, 52));
        lp.setMargins(0, dp(c, 5), 0, dp(c, 5));
        b.setLayoutParams(lp);
        b.setOnClickListener(listener);
        return b;
    }

    /** Section card: surface container, hairline outline, small gold rule. */
    public static LinearLayout section(Context c, LinearLayout parent, String title) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(c, 18), dp(c, 16), dp(c, 18), dp(c, 16));
        box.setBackground(cardBg(parent, c));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(c, 8), 0, dp(c, 8));
        box.setLayoutParams(lp);
        TextView h = text(c, parent, title, 17, true, false);
        box.addView(h);
        View rule = new View(c);
        rule.setBackgroundColor(GOLD);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(dp(c, 36), dp(c, 3));
        rp.setMargins(0, dp(c, 6), 0, dp(c, 10));
        rule.setLayoutParams(rp);
        box.addView(rule);
        parent.addView(box);
        return box;
    }

    /** Page header matching app screens: title + quiet subtitle. */
    public static void header(Context c, LinearLayout root, String title, String subtitle) {
        TextView t = text(c, root, title, 24, true, false);
        root.addView(t);
        TextView s = text(c, root, subtitle, 14, false, true);
        s.setPadding(0, dp(c, 4), 0, dp(c, 12));
        root.addView(s);
    }
}
