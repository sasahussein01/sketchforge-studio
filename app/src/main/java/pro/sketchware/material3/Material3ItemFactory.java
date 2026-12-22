package pro.sketchware.material3;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.Menu;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.besome.sketch.beans.ViewBean;
import com.besome.sketch.editor.view.ItemView;
import com.besome.sketch.editor.view.item.ItemCardView;
import com.besome.sketch.editor.view.item.ItemTabLayout;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.Chip;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.divider.MaterialDivider;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.navigation.NavigationBarView;
import com.google.android.material.navigation.NavigationView;
import com.google.android.material.navigationrail.NavigationRailView;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.radiobutton.MaterialRadioButton;
import com.google.android.material.search.SearchBar;
import com.google.android.material.slider.Slider;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.appbar.MaterialToolbar;

import a.a.a.wB;
import pro.sketchware.R;

/**
 * Creates the canvas (editor) view for every Material 3 / Forge special
 * widget and reapplies bean state after ViewPane's generic update pass.
 *
 * Real Material views are used wherever the Material library has one, so the
 * canvas matches the built app. Dialog / BottomSheet / Snackbar / pickers /
 * charts / QR / map / camera are calm visual placeholders in the editor; what
 * they generate is documented in Material3Widgets and in Ox's synthetic
 * children (a card / container with real child views).
 */
public final class Material3ItemFactory {

    private Material3ItemFactory() {
    }

    /** Returns null when the bean is not a Material 3 / Forge special type. */
    public static View create(Context context, ViewBean bean) {
        Material3Widgets.Spec spec = Material3Widgets.byType(bean.type);
        if (spec == null) return null;
        View created = switch (spec.kind) {
            case "button", "gradientbutton", "iconbutton" -> new ItemM3Button(context, spec);
            case "fab" -> new ItemM3Fab(context);
            case "extfab" -> new ItemM3ExtendedFab(context);
            case "chip" -> new ItemM3Chip(context, spec);
            case "slider" -> new ItemM3Slider(context);
            case "switch" -> new ItemM3Switch(context);
            case "checkbox" -> new ItemM3CheckBox(context);
            case "radio" -> new ItemM3Radio(context);
            case "textfield" -> new ItemM3TextField(context, spec);
            case "card", "glasscard" -> new ItemM3Card(context, spec);
            case "dialog", "bottomsheet", "snackbar", "datepicker", "timepicker" ->
                    new ItemM3Surface(context, spec);
            case "navbar" -> new ItemM3NavigationBar(context);
            case "navrail" -> new ItemM3NavigationRail(context);
            case "navdrawer" -> new ItemM3NavigationDrawer(context);
            case "tabs" -> new ItemTabLayout(context);
            case "linearprogress" -> new ItemM3LinearProgress(context);
            case "circularprogress" -> new ItemM3CircularProgress(context);
            case "searchbar" -> new ItemM3SearchBar(context);
            case "segmented" -> new ItemM3Segmented(context);
            case "badge", "counter" -> new ItemM3Text(context, spec);
            case "divider" -> new ItemM3Divider(context);
            case "listitem", "audioplayer" -> new ItemM3Row(context, spec);
            case "topappbar" -> new ItemM3TopAppBar(context);
            case "circularpercent", "barchart", "linechart", "qr" ->
                    new ItemM3Canvas(context, spec);
            case "videoplayer", "mapplaceholder", "camera" -> new ItemM3Placeholder(context, spec);
            default -> null;
        };
        if (created != null) applyCalmAccent(created);
        return created;
    }

    /**
     * SketchForge calm accent: Material widgets on the canvas use the
     * champagne-gold signal instead of the baseline purple, matching the
     * app's quiet premium style in light and dark.
     */
    private static final int GOLD = 0xFFC8A96A;
    private static final int ON_GOLD = 0xFF2B2118;

    public static void applyCalmAccent(View view) {
        if (view instanceof MaterialButton button) {
            // Filled buttons get gold; outlined/text keep a gold label only.
            if (button.getStrokeWidth() > 0) {
                button.setTextColor(GOLD);
                button.setStrokeColor(ColorStateList.valueOf(GOLD));
            } else if (button.getBackgroundTintList() != null) {
                button.setBackgroundTintList(ColorStateList.valueOf(GOLD));
                button.setTextColor(ON_GOLD);
                button.setIconTint(ColorStateList.valueOf(ON_GOLD));
            } else {
                button.setTextColor(GOLD);
            }
        } else if (view instanceof Chip chip) {
            chip.setChipBackgroundColor(ColorStateList.valueOf(
                    MaterialColors.getColor(chip,
                            com.google.android.material.R.attr.colorSurfaceContainerHigh,
                            Color.LTGRAY)));
            chip.setTextColor(MaterialColors.getColor(chip, R.attr.colorOnSurface,
                    Color.DKGRAY));
            chip.setChipStrokeColor(ColorStateList.valueOf(
                    MaterialColors.getColor(chip,
                            com.google.android.material.R.attr.colorOutlineVariant,
                            Color.GRAY)));
            chip.setCheckedIconTint(ColorStateList.valueOf(GOLD));
        } else if (view instanceof Slider slider) {
            slider.setTrackActiveTintList(ColorStateList.valueOf(GOLD));
            slider.setThumbTintList(ColorStateList.valueOf(GOLD));
            slider.setTrackInactiveTintList(ColorStateList.valueOf(0xFFD8D2C4));
        } else if (view instanceof MaterialSwitch materialSwitch) {
            materialSwitch.setThumbTintList(new ColorStateList(
                    new int[][]{{android.R.attr.state_checked}, {}},
                    new int[]{ON_GOLD, 0xFF8A8578}));
            materialSwitch.setTrackTintList(new ColorStateList(
                    new int[][]{{android.R.attr.state_checked}, {}},
                    new int[]{GOLD, 0xFFD8D2C4}));
        } else if (view instanceof MaterialCheckBox checkBox) {
            checkBox.setButtonTintList(ColorStateList.valueOf(GOLD));
        } else if (view instanceof MaterialRadioButton radio) {
            radio.setButtonTintList(ColorStateList.valueOf(GOLD));
        } else if (view instanceof LinearProgressIndicator indicator) {
            indicator.setIndicatorColor(GOLD);
            indicator.setTrackColor(0xFFD8D2C4);
        } else if (view instanceof CircularProgressIndicator indicator) {
            indicator.setIndicatorColor(GOLD);
            indicator.setTrackColor(0xFFD8D2C4);
        } else if (view instanceof TextInputLayout layout) {
            layout.setBoxStrokeColor(GOLD);
            layout.setHintTextColor(ColorStateList.valueOf(GOLD));
        } else if (view instanceof FloatingActionButton fab) {
            fab.setBackgroundTintList(ColorStateList.valueOf(GOLD));
            fab.setImageTintList(ColorStateList.valueOf(ON_GOLD));
        } else if (view instanceof ExtendedFloatingActionButton fab) {
            fab.setBackgroundTintList(ColorStateList.valueOf(GOLD));
            fab.setTextColor(ON_GOLD);
            fab.setIconTint(ColorStateList.valueOf(ON_GOLD));
        }
        if (view instanceof android.view.ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                applyCalmAccent(group.getChildAt(i));
            }
        }
    }

    /**
     * Called from ViewPane.updateItemView after the generic pass, which only
     * knows TextView/ImageView/CompoundButton. Restores Material styling that
     * the generic background/text handling would otherwise flatten, and pushes
     * bean state into sliders, progress indicators, toolbars and placeholders.
     */
    public static void applyBean(View view, ViewBean bean) {
        Material3Widgets.Spec spec = Material3Widgets.byType(bean.type);
        if (spec == null) return;
        applyCalmAccent(view);
        String text = bean.text.text == null ? "" : bean.text.text;
        switch (spec.kind) {
            case "button", "iconbutton", "chip", "switch", "checkbox", "radio", "extfab" -> {
                if (view instanceof TextView textView && bean.text.textColor == 0xffffff) {
                    int attr = spec.typeName.equals("M3FilledButton")
                            ? com.google.android.material.R.attr.colorOnPrimary
                            : R.attr.colorOnSurface;
                    textView.setTextColor(MaterialColors.getColor(view, attr, Color.DKGRAY));
                }
            }
            case "slider" -> {
                if (view instanceof Slider slider) {
                    slider.setValue(Math.max(0, Math.min(100, bean.progress)));
                }
            }
            case "linearprogress" -> {
                if (view instanceof LinearProgressIndicator indicator) {
                    indicator.setProgressCompat(Math.max(0, Math.min(100, bean.progress)), false);
                }
            }
            case "circularprogress" -> {
                if (view instanceof CircularProgressIndicator indicator) {
                    indicator.setProgressCompat(Math.max(0, Math.min(100, bean.progress)), false);
                }
            }
            case "searchbar" -> {
                if (view instanceof SearchBar searchBar) searchBar.setText(text);
            }
            case "topappbar" -> {
                if (view instanceof MaterialToolbar toolbar) toolbar.setTitle(text);
            }
            case "dialog", "bottomsheet", "snackbar", "datepicker", "timepicker",
                 "listitem", "audioplayer" -> {
                if (view instanceof M3Labelled labelled) labelled.setLabel(text);
            }
            case "circularpercent" -> {
                if (view instanceof ItemM3Canvas canvasView) {
                    canvasView.setPercent(bean.progress);
                }
            }
            default -> {
            }
        }
    }

    interface M3Labelled {
        void setLabel(String label);
    }

    /** Shared selection-overlay + bean bookkeeping for the item classes below. */
    static final class Selection {
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Rect rect = new Rect();
        ViewBean bean;
        boolean selected;
        boolean fixed;

        Selection() {
            paint.setColor(0x66C8A96A);
        }

        void draw(Canvas canvas, View view) {
            if (selected) {
                rect.set(0, 0, view.getMeasuredWidth(), view.getMeasuredHeight());
                canvas.drawRect(rect, paint);
            }
        }
    }

    private static int dp(Context context, float value) {
        return (int) wB.a(context, value);
    }

    private static TextView label(Context context, String text, float sizeSp, int color, boolean bold) {
        TextView textView = new TextView(context);
        textView.setText(text);
        textView.setTextSize(sizeSp);
        textView.setTextColor(color);
        if (bold) textView.setTypeface(Typeface.DEFAULT_BOLD);
        return textView;
    }

    private static int onSurface(View view) {
        return MaterialColors.getColor(view, R.attr.colorOnSurface, Color.DKGRAY);
    }

    private static int onSurfaceVariant(View view) {
        return MaterialColors.getColor(view,
                com.google.android.material.R.attr.colorOnSurfaceVariant, Color.GRAY);
    }

    // ------------------------------------------------------------------ items

    static class ItemM3Button extends MaterialButton implements ItemView {
        private final Selection selection = new Selection();
        private final float dip;
        private final Material3Widgets.Spec spec;

        ItemM3Button(Context context, Material3Widgets.Spec spec) {
            super(context, null, styleAttr(spec));
            this.spec = spec;
            dip = wB.a(context, 1.0f);
            setFocusable(false);
            setClickable(false);
            if ("iconbutton".equals(spec.kind)) {
                setIconResource(android.R.drawable.ic_menu_search);
                setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
                setIconPadding(0);
                setInsetTop(0);
                setInsetBottom(0);
            }
            if ("gradientbutton".equals(spec.kind)) {
                applyGradient();
            }
        }

        private static int styleAttr(Material3Widgets.Spec spec) {
            return switch (spec.typeName) {
                case "M3TonalButton" ->
                        com.google.android.material.R.attr.materialButtonTonalStyle;
                case "M3OutlinedButton" ->
                        com.google.android.material.R.attr.materialButtonOutlinedStyle;
                case "M3TextButton" ->
                        androidx.appcompat.R.attr.borderlessButtonStyle;
                case "M3ElevatedButton" ->
                        com.google.android.material.R.attr.materialButtonElevatedStyle;
                case "M3IconButton" ->
                        com.google.android.material.R.attr.materialIconButtonStyle;
                default -> com.google.android.material.R.attr.materialButtonStyle;
            };
        }

        private void applyGradient() {
            GradientDrawable gradient = new GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{0xFFB08D4F, Material3Widgets.GOLD, 0xFFDEC08A});
            gradient.setCornerRadius(dp(getContext(), 24));
            setBackgroundTintList(null);
            setBackground(gradient);
            setTextColor(Color.WHITE);
        }

        @Override
        public void setBackgroundColor(int color) {
            // 0xffffff is the bean default sentinel: keep the Material style.
            if (color == 0xffffff) {
                if ("gradientbutton".equals(spec.kind)) applyGradient();
                return;
            }
            setBackgroundTintList(ColorStateList.valueOf(color));
        }

        @Override
        public void setPadding(int left, int top, int right, int bottom) {
            super.setPadding((int) (left * dip), (int) (top * dip),
                    (int) (right * dip), (int) (bottom * dip));
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);
            selection.draw(canvas, this);
        }

        @Override public ViewBean getBean() { return selection.bean; }
        @Override public void setBean(ViewBean bean) { selection.bean = bean; }
        @Override public boolean getFixed() { return selection.fixed; }
        @Override public void setFixed(boolean fixed) { selection.fixed = fixed; }
        @Override public void setSelection(boolean selected) {
            selection.selected = selected;
            invalidate();
        }
    }

    static class ItemM3Fab extends FloatingActionButton implements ItemView {
        private final Selection selection = new Selection();

        ItemM3Fab(Context context) {
            super(context);
            setFocusable(false);
            setClickable(false);
            setImageResource(android.R.drawable.ic_input_add);
        }

        @Override
        public void setBackgroundColor(int color) {
            if (color != 0xffffff) {
                setBackgroundTintList(ColorStateList.valueOf(color));
            }
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);
            selection.draw(canvas, this);
        }

        @Override public ViewBean getBean() { return selection.bean; }
        @Override public void setBean(ViewBean bean) { selection.bean = bean; }
        @Override public boolean getFixed() { return selection.fixed; }
        @Override public void setFixed(boolean fixed) { selection.fixed = fixed; }
        @Override public void setSelection(boolean selected) {
            selection.selected = selected;
            invalidate();
        }
    }

    static class ItemM3ExtendedFab extends ExtendedFloatingActionButton implements ItemView {
        private final Selection selection = new Selection();

        ItemM3ExtendedFab(Context context) {
            super(context);
            setFocusable(false);
            setClickable(false);
            setIconResource(android.R.drawable.ic_input_add);
        }

        @Override
        public void setBackgroundColor(int color) {
            if (color != 0xffffff) {
                setBackgroundTintList(ColorStateList.valueOf(color));
            }
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);
            selection.draw(canvas, this);
        }

        @Override public ViewBean getBean() { return selection.bean; }
        @Override public void setBean(ViewBean bean) { selection.bean = bean; }
        @Override public boolean getFixed() { return selection.fixed; }
        @Override public void setFixed(boolean fixed) { selection.fixed = fixed; }
        @Override public void setSelection(boolean selected) {
            selection.selected = selected;
            invalidate();
        }
    }

    static class ItemM3Chip extends Chip implements ItemView {
        private final Selection selection = new Selection();

        ItemM3Chip(Context context, Material3Widgets.Spec spec) {
            super(context, null, switch (spec.typeName) {
                case "M3FilterChip" -> 0;
                case "M3InputChip" -> 0;
                case "M3SuggestionChip" -> 0;
                default -> 0;
            });
            setFocusable(false);
            setClickable(false);
            setCheckable("M3FilterChip".equals(spec.typeName));
            if ("M3AssistChip".equals(spec.typeName)) {
                setChipIconResource(R.drawable.ic_mtrl_star);
            }
            if ("M3InputChip".equals(spec.typeName)) {
                setCloseIconVisible(true);
            }
        }

        @Override
        public void setBackgroundColor(int color) {
            // Keep the chip's own Material background for the default sentinel.
            if (color != 0xffffff) {
                setChipBackgroundColor(ColorStateList.valueOf(color));
            }
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);
            selection.draw(canvas, this);
        }

        @Override public ViewBean getBean() { return selection.bean; }
        @Override public void setBean(ViewBean bean) { selection.bean = bean; }
        @Override public boolean getFixed() { return selection.fixed; }
        @Override public void setFixed(boolean fixed) { selection.fixed = fixed; }
        @Override public void setSelection(boolean selected) {
            selection.selected = selected;
            invalidate();
        }
    }

    static class ItemM3Slider extends Slider implements ItemView {
        private final Selection selection = new Selection();

        ItemM3Slider(Context context) {
            super(context);
            setFocusable(false);
            setValueFrom(0f);
            setValueTo(100f);
            setValue(40f);
        }

        @Override
        public boolean onTouchEvent(@NonNull MotionEvent event) {
            return false;
        }

        @Override
        public void setBackgroundColor(int color) {
            if (color != 0xffffff) super.setBackgroundColor(color);
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);
            selection.draw(canvas, this);
        }

        @Override public ViewBean getBean() { return selection.bean; }
        @Override public void setBean(ViewBean bean) { selection.bean = bean; }
        @Override public boolean getFixed() { return selection.fixed; }
        @Override public void setFixed(boolean fixed) { selection.fixed = fixed; }
        @Override public void setSelection(boolean selected) {
            selection.selected = selected;
            invalidate();
        }
    }

    static class ItemM3Switch extends MaterialSwitch implements ItemView {
        private final Selection selection = new Selection();

        ItemM3Switch(Context context) {
            super(context);
            setFocusable(false);
            setClickable(false);
        }

        @Override
        public void setBackgroundColor(int color) {
            if (color != 0xffffff) super.setBackgroundColor(color);
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);
            selection.draw(canvas, this);
        }

        @Override public ViewBean getBean() { return selection.bean; }
        @Override public void setBean(ViewBean bean) { selection.bean = bean; }
        @Override public boolean getFixed() { return selection.fixed; }
        @Override public void setFixed(boolean fixed) { selection.fixed = fixed; }
        @Override public void setSelection(boolean selected) {
            selection.selected = selected;
            invalidate();
        }
    }

    static class ItemM3CheckBox extends MaterialCheckBox implements ItemView {
        private final Selection selection = new Selection();

        ItemM3CheckBox(Context context) {
            super(context);
            setFocusable(false);
            setClickable(false);
        }

        @Override
        public void setBackgroundColor(int color) {
            if (color != 0xffffff) super.setBackgroundColor(color);
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);
            selection.draw(canvas, this);
        }

        @Override public ViewBean getBean() { return selection.bean; }
        @Override public void setBean(ViewBean bean) { selection.bean = bean; }
        @Override public boolean getFixed() { return selection.fixed; }
        @Override public void setFixed(boolean fixed) { selection.fixed = fixed; }
        @Override public void setSelection(boolean selected) {
            selection.selected = selected;
            invalidate();
        }
    }

    static class ItemM3Radio extends MaterialRadioButton implements ItemView {
        private final Selection selection = new Selection();

        ItemM3Radio(Context context) {
            super(context);
            setFocusable(false);
            setClickable(false);
        }

        @Override
        public void setBackgroundColor(int color) {
            if (color != 0xffffff) super.setBackgroundColor(color);
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);
            selection.draw(canvas, this);
        }

        @Override public ViewBean getBean() { return selection.bean; }
        @Override public void setBean(ViewBean bean) { selection.bean = bean; }
        @Override public boolean getFixed() { return selection.fixed; }
        @Override public void setFixed(boolean fixed) { selection.fixed = fixed; }
        @Override public void setSelection(boolean selected) {
            selection.selected = selected;
            invalidate();
        }
    }

    static class ItemM3TextField extends TextInputLayout implements ItemView {
        private final Selection selection = new Selection();

        ItemM3TextField(Context context, Material3Widgets.Spec spec) {
            super(context, null, "M3TextFieldFilled".equals(spec.typeName)
                    ? com.google.android.material.R.attr.textInputFilledStyle
                    : com.google.android.material.R.attr.textInputOutlinedStyle);
            setHint("Label");
            setBoxBackgroundMode("M3TextFieldFilled".equals(spec.typeName)
                    ? TextInputLayout.BOX_BACKGROUND_FILLED
                    : TextInputLayout.BOX_BACKGROUND_OUTLINE);
            TextInputEditText editText = new TextInputEditText(context);
            editText.setFocusable(false);
            editText.setClickable(false);
            addView(editText, new LayoutParams(
                    LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        }

        @Override
        public void setBackgroundColor(int color) {
            if (color != 0xffffff) super.setBackgroundColor(color);
        }

        @Override
        protected void dispatchDraw(@NonNull Canvas canvas) {
            super.dispatchDraw(canvas);
            selection.draw(canvas, this);
        }

        @Override public ViewBean getBean() { return selection.bean; }
        @Override public void setBean(ViewBean bean) { selection.bean = bean; }
        @Override public boolean getFixed() { return selection.fixed; }
        @Override public void setFixed(boolean fixed) { selection.fixed = fixed; }
        @Override public void setSelection(boolean selected) {
            selection.selected = selected;
            invalidate();
        }
    }

    static class ItemM3Card extends ItemCardView {
        private final Material3Widgets.Spec spec;

        ItemM3Card(Context context, Material3Widgets.Spec spec) {
            super(context);
            this.spec = spec;
            setRadius(dp(context, "glasscard".equals(spec.kind) ? 24 : 16));
            switch (spec.typeName) {
                case "M3FilledCard" -> {
                    setCardElevation(0);
                    setCardBackgroundColor(MaterialColors.getColor(this,
                            com.google.android.material.R.attr.colorSurfaceContainerHighest,
                            Color.LTGRAY));
                }
                case "M3OutlinedCard" -> {
                    setCardElevation(0);
                    setStrokeWidth(dp(context, 1));
                    setStrokeColor(MaterialColors.getColor(this,
                            com.google.android.material.R.attr.colorOutlineVariant, Color.GRAY));
                }
                case "ForgeGlassCard" -> {
                    setCardElevation(0);
                    setCardBackgroundColor(0x33FFFFFF);
                    setStrokeWidth(dp(context, 1));
                    setStrokeColor(0x66FFFFFF);
                }
                default -> setCardElevation(dp(context, 2));
            }
        }

        @Override
        public void setBackgroundColor(int color) {
            // Keep the card variant's surface for the default sentinel.
            if (color != 0xffffff) {
                setCardBackgroundColor(color);
            }
        }
    }

    /** Dialog / BottomSheet / Snackbar / date & time picker placeholders. */
    static class ItemM3Surface extends ItemCardView implements M3Labelled {
        private final Material3Widgets.Spec spec;
        private TextView titleView;

        ItemM3Surface(Context context, Material3Widgets.Spec spec) {
            super(context);
            this.spec = spec;
            boolean snackbar = "snackbar".equals(spec.kind);
            setRadius(dp(context, snackbar ? 12 : 28));
            setCardElevation(dp(context, 6));
            if (snackbar) setCardBackgroundColor(0xFF2B2620);

            LinearLayout column = new LinearLayout(context);
            column.setOrientation(LinearLayout.VERTICAL);
            int pad = dp(context, 20);
            column.setPadding(pad, pad, pad, pad);
            addView(column, new LayoutParams(
                    LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

            if ("bottomsheet".equals(spec.kind)) {
                View handle = new View(context);
                GradientDrawable handleBg = new GradientDrawable();
                handleBg.setColor(onSurfaceVariant(this));
                handleBg.setCornerRadius(dp(context, 2));
                handle.setBackground(handleBg);
                LinearLayout.LayoutParams handleParams =
                        new LinearLayout.LayoutParams(dp(context, 32), dp(context, 4));
                handleParams.gravity = Gravity.CENTER_HORIZONTAL;
                handleParams.bottomMargin = dp(context, 16);
                column.addView(handle, handleParams);
            }

            int titleColor = snackbar ? Color.WHITE : onSurface(this);
            int bodyColor = snackbar ? 0xFFD8CFC0 : onSurfaceVariant(this);
            titleView = label(context, spec.defaultText, 18, titleColor, false);
            column.addView(titleView);

            String body = switch (spec.kind) {
                case "dialog" -> "Supporting text for this dialog.";
                case "bottomsheet" -> "Sheet content goes here.";
                case "datepicker" -> "Mon, Jan 1";
                case "timepicker" -> "12:00 PM";
                default -> "";
            };
            if (!body.isEmpty()) {
                TextView bodyView = label(context, body, 14, bodyColor, false);
                LinearLayout.LayoutParams bodyParams = new LinearLayout.LayoutParams(
                        LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
                bodyParams.topMargin = dp(context, 8);
                column.addView(bodyView, bodyParams);
            }

            if ("dialog".equals(spec.kind) || "snackbar".equals(spec.kind)
                    || "datepicker".equals(spec.kind) || "timepicker".equals(spec.kind)) {
                LinearLayout actions = new LinearLayout(context);
                actions.setOrientation(LinearLayout.HORIZONTAL);
                actions.setGravity(Gravity.END);
                LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(
                        LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
                actionParams.topMargin = dp(context, 16);
                if (!snackbar) {
                    TextView cancel = label(context, "Cancel", 14,
                            MaterialColors.getColor(this, R.attr.colorPrimary, Material3Widgets.GOLD), true);
                    cancel.setPadding(dp(context, 12), dp(context, 8), dp(context, 12), dp(context, 8));
                    actions.addView(cancel);
                }
                TextView ok = label(context, snackbar ? "Action" : "OK", 14,
                        snackbar ? Material3Widgets.GOLD
                                : MaterialColors.getColor(this, R.attr.colorPrimary, Material3Widgets.GOLD), true);
                ok.setPadding(dp(context, 12), dp(context, 8), dp(context, 12), dp(context, 8));
                actions.addView(ok);
                column.addView(actions, actionParams);
            }
        }

        @Override
        public void setLabel(String label) {
            if (titleView != null && !label.isEmpty()) titleView.setText(label);
        }

        @Override
        public void setBackgroundColor(int color) {
            if (color != 0xffffff) setCardBackgroundColor(color);
        }
    }

    private static void addNavMenu(Menu menu) {
        menu.add(Menu.NONE, 1, Menu.NONE, "Home").setIcon(R.drawable.ic_mtrl_home);
        menu.add(Menu.NONE, 2, Menu.NONE, "Chat").setIcon(R.drawable.ic_mtrl_chat);
        menu.add(Menu.NONE, 3, Menu.NONE, "Profile").setIcon(R.drawable.ic_mtrl_profile);
    }

    static class ItemM3NavigationBar extends com.google.android.material.bottomnavigation.BottomNavigationView implements ItemView {
        private final Selection selection = new Selection();

        ItemM3NavigationBar(Context context) {
            super(context);
            setFocusable(false);
            setLabelVisibilityMode(NavigationBarView.LABEL_VISIBILITY_LABELED);
            addNavMenu(getMenu());
            setSelectedItemId(1);
        }

        @Override public boolean onInterceptTouchEvent(MotionEvent event) { return true; }

        @Override
        public void setBackgroundColor(int color) {
            if (color != 0xffffff) super.setBackgroundColor(color);
        }

        @Override
        protected void dispatchDraw(@NonNull Canvas canvas) {
            super.dispatchDraw(canvas);
            selection.draw(canvas, this);
        }

        @Override public ViewBean getBean() { return selection.bean; }
        @Override public void setBean(ViewBean bean) { selection.bean = bean; }
        @Override public boolean getFixed() { return selection.fixed; }
        @Override public void setFixed(boolean fixed) { selection.fixed = fixed; }
        @Override public void setSelection(boolean selected) {
            selection.selected = selected;
            invalidate();
        }
    }

    static class ItemM3NavigationRail extends NavigationRailView implements ItemView {
        private final Selection selection = new Selection();

        ItemM3NavigationRail(Context context) {
            super(context);
            setFocusable(false);
            setLabelVisibilityMode(NavigationBarView.LABEL_VISIBILITY_LABELED);
            addNavMenu(getMenu());
            setSelectedItemId(1);
        }

        @Override public boolean onInterceptTouchEvent(MotionEvent event) { return true; }

        @Override
        public void setBackgroundColor(int color) {
            if (color != 0xffffff) super.setBackgroundColor(color);
        }

        @Override
        protected void dispatchDraw(@NonNull Canvas canvas) {
            super.dispatchDraw(canvas);
            selection.draw(canvas, this);
        }

        @Override public ViewBean getBean() { return selection.bean; }
        @Override public void setBean(ViewBean bean) { selection.bean = bean; }
        @Override public boolean getFixed() { return selection.fixed; }
        @Override public void setFixed(boolean fixed) { selection.fixed = fixed; }
        @Override public void setSelection(boolean selected) {
            selection.selected = selected;
            invalidate();
        }
    }

    static class ItemM3NavigationDrawer extends NavigationView implements ItemView {
        private final Selection selection = new Selection();

        ItemM3NavigationDrawer(Context context) {
            super(context);
            setFocusable(false);
            addNavMenu(getMenu());
            getMenu().add(Menu.NONE, 4, Menu.NONE, "Settings")
                    .setIcon(R.drawable.ic_mtrl_settings);
            setCheckedItem(1);
        }

        @Override public boolean onInterceptTouchEvent(MotionEvent event) { return true; }

        @Override
        public void setBackgroundColor(int color) {
            if (color != 0xffffff) super.setBackgroundColor(color);
        }

        @Override
        protected void dispatchDraw(@NonNull Canvas canvas) {
            super.dispatchDraw(canvas);
            selection.draw(canvas, this);
        }

        @Override public ViewBean getBean() { return selection.bean; }
        @Override public void setBean(ViewBean bean) { selection.bean = bean; }
        @Override public boolean getFixed() { return selection.fixed; }
        @Override public void setFixed(boolean fixed) { selection.fixed = fixed; }
        @Override public void setSelection(boolean selected) {
            selection.selected = selected;
            invalidate();
        }
    }

    static class ItemM3LinearProgress extends LinearProgressIndicator implements ItemView {
        private final Selection selection = new Selection();

        ItemM3LinearProgress(Context context) {
            super(context);
            setIndeterminate(false);
            setProgressCompat(60, false);
            setTrackCornerRadius(dp(context, 4));
        }

        @Override
        public void setBackgroundColor(int color) {
            if (color != 0xffffff) super.setBackgroundColor(color);
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);
            selection.draw(canvas, this);
        }

        @Override public ViewBean getBean() { return selection.bean; }
        @Override public void setBean(ViewBean bean) { selection.bean = bean; }
        @Override public boolean getFixed() { return selection.fixed; }
        @Override public void setFixed(boolean fixed) { selection.fixed = fixed; }
        @Override public void setSelection(boolean selected) {
            selection.selected = selected;
            invalidate();
        }
    }

    static class ItemM3CircularProgress extends CircularProgressIndicator implements ItemView {
        private final Selection selection = new Selection();

        ItemM3CircularProgress(Context context) {
            super(context);
            setIndeterminate(false);
            setProgressCompat(60, false);
        }

        @Override
        public void setBackgroundColor(int color) {
            if (color != 0xffffff) super.setBackgroundColor(color);
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);
            selection.draw(canvas, this);
        }

        @Override public ViewBean getBean() { return selection.bean; }
        @Override public void setBean(ViewBean bean) { selection.bean = bean; }
        @Override public boolean getFixed() { return selection.fixed; }
        @Override public void setFixed(boolean fixed) { selection.fixed = fixed; }
        @Override public void setSelection(boolean selected) {
            selection.selected = selected;
            invalidate();
        }
    }

    static class ItemM3SearchBar extends SearchBar implements ItemView {
        private final Selection selection = new Selection();

        ItemM3SearchBar(Context context) {
            super(context);
            setFocusable(false);
            setText("Search");
        }

        @Override public boolean onInterceptTouchEvent(MotionEvent event) { return true; }

        @Override
        public void setBackgroundColor(int color) {
            if (color != 0xffffff) super.setBackgroundColor(color);
        }

        @Override
        protected void dispatchDraw(@NonNull Canvas canvas) {
            super.dispatchDraw(canvas);
            selection.draw(canvas, this);
        }

        @Override public ViewBean getBean() { return selection.bean; }
        @Override public void setBean(ViewBean bean) { selection.bean = bean; }
        @Override public boolean getFixed() { return selection.fixed; }
        @Override public void setFixed(boolean fixed) { selection.fixed = fixed; }
        @Override public void setSelection(boolean selected) {
            selection.selected = selected;
            invalidate();
        }
    }

    static class ItemM3Segmented extends MaterialButtonToggleGroup implements ItemView {
        private final Selection selection = new Selection();

        ItemM3Segmented(Context context) {
            super(context);
            setSingleSelection(true);
            setSelectionRequired(true);
            String[] labels = {"Day", "Week", "Month"};
            int firstId = View.generateViewId();
            for (int i = 0; i < labels.length; i++) {
                MaterialButton button = new MaterialButton(context, null,
                        com.google.android.material.R.attr.materialButtonOutlinedStyle);
                button.setId(i == 0 ? firstId : View.generateViewId());
                button.setText(labels[i]);
                button.setFocusable(false);
                button.setClickable(false);
                addView(button, new LayoutParams(
                        LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
            }
            check(firstId);
        }

        @Override public boolean onInterceptTouchEvent(MotionEvent event) { return true; }

        @Override
        public void setBackgroundColor(int color) {
            if (color != 0xffffff) super.setBackgroundColor(color);
        }

        @Override
        protected void dispatchDraw(@NonNull Canvas canvas) {
            super.dispatchDraw(canvas);
            selection.draw(canvas, this);
        }

        @Override public ViewBean getBean() { return selection.bean; }
        @Override public void setBean(ViewBean bean) { selection.bean = bean; }
        @Override public boolean getFixed() { return selection.fixed; }
        @Override public void setFixed(boolean fixed) { selection.fixed = fixed; }
        @Override public void setSelection(boolean selected) {
            selection.selected = selected;
            invalidate();
        }
    }

    /** Badge and number counter. */
    static class ItemM3Text extends TextView implements ItemView {
        private final Selection selection = new Selection();
        private final float dip;

        ItemM3Text(Context context, Material3Widgets.Spec spec) {
            super(context);
            dip = wB.a(context, 1.0f);
            setGravity(Gravity.CENTER);
            if ("badge".equals(spec.kind)) {
                GradientDrawable pill = new GradientDrawable();
                pill.setColor(MaterialColors.getColor(this, R.attr.colorPrimary,
                        Material3Widgets.GOLD));
                pill.setCornerRadius(dp(context, 12));
                setBackground(pill);
                setTextColor(Color.WHITE);
                setMinWidth(dp(context, 24));
                setMinHeight(dp(context, 24));
            } else {
                setTextColor(Material3Widgets.GOLD);
                setTypeface(Typeface.DEFAULT_BOLD);
            }
        }

        @Override
        public void setBackgroundColor(int color) {
            if (color != 0xffffff) super.setBackgroundColor(color);
        }

        @Override
        public void setPadding(int left, int top, int right, int bottom) {
            super.setPadding((int) (left * dip), (int) (top * dip),
                    (int) (right * dip), (int) (bottom * dip));
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);
            selection.draw(canvas, this);
        }

        @Override public ViewBean getBean() { return selection.bean; }
        @Override public void setBean(ViewBean bean) { selection.bean = bean; }
        @Override public boolean getFixed() { return selection.fixed; }
        @Override public void setFixed(boolean fixed) { selection.fixed = fixed; }
        @Override public void setSelection(boolean selected) {
            selection.selected = selected;
            invalidate();
        }
    }

    static class ItemM3Divider extends MaterialDivider implements ItemView {
        private final Selection selection = new Selection();

        ItemM3Divider(Context context) {
            super(context);
            setDividerInsetStart(dp(context, 16));
            setDividerInsetEnd(dp(context, 16));
            setMinimumHeight(dp(context, 12));
        }

        @Override
        public void setBackgroundColor(int color) {
            if (color != 0xffffff) super.setBackgroundColor(color);
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);
            selection.draw(canvas, this);
        }

        @Override public ViewBean getBean() { return selection.bean; }
        @Override public void setBean(ViewBean bean) { selection.bean = bean; }
        @Override public boolean getFixed() { return selection.fixed; }
        @Override public void setFixed(boolean fixed) { selection.fixed = fixed; }
        @Override public void setSelection(boolean selected) {
            selection.selected = selected;
            invalidate();
        }
    }

    /** List item and audio player rows. */
    static class ItemM3Row extends LinearLayout implements ItemView, M3Labelled {
        private final Selection selection = new Selection();
        private TextView titleView;

        ItemM3Row(Context context, Material3Widgets.Spec spec) {
            super(context);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            int pad = dp(context, 16);
            setPadding(pad, dp(context, 12), pad, dp(context, 12));

            ImageView icon = new ImageView(context);
            icon.setImageResource("audioplayer".equals(spec.kind)
                    ? R.drawable.ic_mtrl_circle_play : R.drawable.ic_mtrl_star);
            icon.setColorFilter(Material3Widgets.GOLD);
            int iconSize = dp(context, "audioplayer".equals(spec.kind) ? 44 : 40);
            LayoutParams iconParams = new LayoutParams(iconSize, iconSize);
            iconParams.rightMargin = dp(context, 16);
            addView(icon, iconParams);

            LinearLayout column = new LinearLayout(context);
            column.setOrientation(VERTICAL);
            titleView = label(context, spec.defaultText, 16, onSurface(this), false);
            column.addView(titleView);
            TextView subtitle = label(context,
                    "audioplayer".equals(spec.kind) ? "0:42 / 3:15" : "Supporting text",
                    14, onSurfaceVariant(this), false);
            column.addView(subtitle);
            if ("audioplayer".equals(spec.kind)) {
                LinearProgressIndicator progress = new LinearProgressIndicator(context);
                progress.setIndeterminate(false);
                progress.setProgressCompat(35, false);
                LayoutParams progressParams = new LayoutParams(
                        LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
                progressParams.topMargin = dp(context, 8);
                column.addView(progress, progressParams);
            }
            addView(column, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

            if ("listitem".equals(spec.kind)) {
                ImageView chevron = new ImageView(context);
                chevron.setImageResource(R.drawable.ic_mtrl_chevron_right_24);
                chevron.setColorFilter(onSurfaceVariant(this));
                addView(chevron, new LayoutParams(dp(context, 24), dp(context, 24)));
            }
        }

        @Override
        public void setLabel(String label) {
            if (titleView != null && !label.isEmpty()) titleView.setText(label);
        }

        @Override
        public void setBackgroundColor(int color) {
            if (color != 0xffffff) super.setBackgroundColor(color);
        }

        @Override
        public void setPadding(int left, int top, int right, int bottom) {
            // Row keeps its own internal padding; bean padding is applied as
            // extra inset only when the user explicitly sets it beyond default.
            if (left > 8 || top > 8 || right > 8 || bottom > 8) {
                super.setPadding(dp(getContext(), left), dp(getContext(), top),
                        dp(getContext(), right), dp(getContext(), bottom));
            }
        }

        @Override
        protected void dispatchDraw(@NonNull Canvas canvas) {
            super.dispatchDraw(canvas);
            selection.draw(canvas, this);
        }

        @Override public ViewBean getBean() { return selection.bean; }
        @Override public void setBean(ViewBean bean) { selection.bean = bean; }
        @Override public boolean getFixed() { return selection.fixed; }
        @Override public void setFixed(boolean fixed) { selection.fixed = fixed; }
        @Override public void setSelection(boolean selected) {
            selection.selected = selected;
            invalidate();
        }
    }

    static class ItemM3TopAppBar extends MaterialToolbar implements ItemView {
        private final Selection selection = new Selection();

        ItemM3TopAppBar(Context context) {
            super(context);
            setTitle("Title");
            setNavigationIcon(R.drawable.ic_mtrl_arrow_left);
            getMenu().add(Menu.NONE, 1, Menu.NONE, "Search")
                    .setIcon(R.drawable.ic_mtrl_search)
                    .setShowAsAction(MenuItemShowAsAction());
            getMenu().add(Menu.NONE, 2, Menu.NONE, "More")
                    .setIcon(R.drawable.ic_mtrl_more_vertical)
                    .setShowAsAction(MenuItemShowAsAction());
        }

        private static int MenuItemShowAsAction() {
            return android.view.MenuItem.SHOW_AS_ACTION_ALWAYS;
        }

        @Override public boolean onInterceptTouchEvent(MotionEvent event) { return true; }

        @Override
        public void setBackgroundColor(int color) {
            if (color != 0xffffff) super.setBackgroundColor(color);
        }

        @Override
        protected void dispatchDraw(@NonNull Canvas canvas) {
            super.dispatchDraw(canvas);
            selection.draw(canvas, this);
        }

        @Override public ViewBean getBean() { return selection.bean; }
        @Override public void setBean(ViewBean bean) { selection.bean = bean; }
        @Override public boolean getFixed() { return selection.fixed; }
        @Override public void setFixed(boolean fixed) { selection.fixed = fixed; }
        @Override public void setSelection(boolean selected) {
            selection.selected = selected;
            invalidate();
        }
    }

    /** Circular percent, bar/line charts and QR: drawn calmly on canvas. */
    static class ItemM3Canvas extends View implements ItemView {
        private final Selection selection = new Selection();
        private final Material3Widgets.Spec spec;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int percent = 75;

        ItemM3Canvas(Context context, Material3Widgets.Spec spec) {
            super(context);
            this.spec = spec;
            setMinimumHeight(dp(context, 80));
        }

        void setPercent(int percent) {
            this.percent = Math.max(0, Math.min(100, percent));
            invalidate();
        }

        @Override
        public void setBackgroundColor(int color) {
            if (color != 0xffffff) super.setBackgroundColor(color);
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);
            switch (spec.kind) {
                case "circularpercent" -> drawCircularPercent(canvas);
                case "barchart" -> drawBarChart(canvas);
                case "linechart" -> drawLineChart(canvas);
                case "qr" -> drawQr(canvas);
                default -> {
                }
            }
            selection.draw(canvas, this);
        }

        private void drawCircularPercent(Canvas canvas) {
            float size = Math.min(getWidth(), getHeight());
            float stroke = dp(getContext(), 10);
            RectF oval = new RectF((getWidth() - size) / 2f + stroke,
                    (getHeight() - size) / 2f + stroke,
                    (getWidth() + size) / 2f - stroke,
                    (getHeight() + size) / 2f - stroke);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(stroke);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(MaterialColors.getColor(this,
                    com.google.android.material.R.attr.colorSurfaceContainerHighest, Color.LTGRAY));
            canvas.drawArc(oval, 0, 360, false, paint);
            paint.setColor(Material3Widgets.GOLD);
            canvas.drawArc(oval, -90, 360f * percent / 100f, false, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(onSurface(this));
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextSize(dp(getContext(), 24));
            canvas.drawText(percent + "%", getWidth() / 2f,
                    getHeight() / 2f + dp(getContext(), 8), paint);
        }

        private void drawBarChart(Canvas canvas) {
            float[] values = {0.45f, 0.7f, 0.55f, 0.9f, 0.65f, 0.8f};
            float pad = dp(getContext(), 16);
            float chartH = getHeight() - pad * 2;
            float slot = (getWidth() - pad * 2) / values.length;
            float barW = slot * 0.55f;
            paint.setStyle(Paint.Style.FILL);
            for (int i = 0; i < values.length; i++) {
                float left = pad + i * slot + (slot - barW) / 2f;
                float top = pad + chartH * (1f - values[i]);
                paint.setColor(i == 3 ? Material3Widgets.GOLD
                        : MaterialColors.getColor(this,
                                com.google.android.material.R.attr.colorSurfaceContainerHighest,
                                Color.LTGRAY));
                canvas.drawRoundRect(new RectF(left, top, left + barW, pad + chartH),
                        dp(getContext(), 6), dp(getContext(), 6), paint);
            }
        }

        private void drawLineChart(Canvas canvas) {
            float[] values = {0.35f, 0.55f, 0.45f, 0.75f, 0.6f, 0.85f};
            float pad = dp(getContext(), 16);
            float chartW = getWidth() - pad * 2;
            float chartH = getHeight() - pad * 2;
            Path path = new Path();
            for (int i = 0; i < values.length; i++) {
                float x = pad + chartW * i / (values.length - 1);
                float y = pad + chartH * (1f - values[i]);
                if (i == 0) path.moveTo(x, y);
                else path.lineTo(x, y);
            }
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(getContext(), 3));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(Material3Widgets.GOLD);
            canvas.drawPath(path, paint);
            paint.setStyle(Paint.Style.FILL);
            for (int i = 0; i < values.length; i++) {
                float x = pad + chartW * i / (values.length - 1);
                float y = pad + chartH * (1f - values[i]);
                canvas.drawCircle(x, y, dp(getContext(), 4), paint);
            }
        }

        private void drawQr(Canvas canvas) {
            int modules = 21;
            float size = Math.min(getWidth(), getHeight()) - dp(getContext(), 16);
            float cell = size / modules;
            float left = (getWidth() - size) / 2f;
            float top = (getHeight() - size) / 2f;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.WHITE);
            canvas.drawRoundRect(new RectF(left - dp(getContext(), 8), top - dp(getContext(), 8),
                    left + size + dp(getContext(), 8), top + size + dp(getContext(), 8)),
                    dp(getContext(), 12), dp(getContext(), 12), paint);
            paint.setColor(0xFF211D16);
            // Deterministic pseudo-random modules; finder squares in 3 corners.
            long seed = 0x5DEECE66DL;
            for (int y = 0; y < modules; y++) {
                for (int x = 0; x < modules; x++) {
                    seed = seed * 25214903917L + 11;
                    boolean filled = ((seed >>> 16) & 1) == 1;
                    if (inFinder(x, y, modules)) filled = finderFilled(x, y, modules);
                    if (filled) {
                        canvas.drawRect(left + x * cell, top + y * cell,
                                left + (x + 1) * cell, top + (y + 1) * cell, paint);
                    }
                }
            }
        }

        private boolean inFinder(int x, int y, int modules) {
            return (x < 8 && y < 8) || (x >= modules - 8 && y < 8) || (x < 8 && y >= modules - 8);
        }

        private boolean finderFilled(int x, int y, int modules) {
            int fx = x >= modules - 8 ? x - (modules - 7) : x;
            int fy = y >= modules - 8 ? y - (modules - 7) : y;
            if (fx < 0 || fx > 6 || fy < 0 || fy > 6) return false;
            boolean border = fx == 0 || fx == 6 || fy == 0 || fy == 6;
            boolean core = fx >= 2 && fx <= 4 && fy >= 2 && fy <= 4;
            return border || core;
        }

        @Override public ViewBean getBean() { return selection.bean; }
        @Override public void setBean(ViewBean bean) { selection.bean = bean; }
        @Override public boolean getFixed() { return selection.fixed; }
        @Override public void setFixed(boolean fixed) { selection.fixed = fixed; }
        @Override public void setSelection(boolean selected) {
            selection.selected = selected;
            invalidate();
        }
    }

    /** Video / map / camera placeholders with a calm framed look. */
    static class ItemM3Placeholder extends FrameLayout implements ItemView {
        private final Selection selection = new Selection();

        ItemM3Placeholder(Context context, Material3Widgets.Spec spec) {
            super(context);
            GradientDrawable bg = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{0xFF2B2620, 0xFF171410});
            bg.setCornerRadius(dp(context, 16));
            setBackground(bg);
            setClipToOutline(true);

            if ("mapplaceholder".equals(spec.kind)) {
                // Faint street grid drawn as thin dividers.
                for (int i = 1; i < 4; i++) {
                    View vLine = new View(context);
                    vLine.setBackgroundColor(0x22FFFFFF);
                    LayoutParams vParams = new LayoutParams(dp(context, 1), LayoutParams.MATCH_PARENT);
                    vParams.leftMargin = dp(context, 60 * i);
                    addView(vLine, vParams);
                    View hLine = new View(context);
                    hLine.setBackgroundColor(0x22FFFFFF);
                    LayoutParams hParams = new LayoutParams(LayoutParams.MATCH_PARENT, dp(context, 1));
                    hParams.topMargin = dp(context, 50 * i);
                    addView(hLine, hParams);
                }
            }

            ImageView icon = new ImageView(context);
            icon.setImageResource(switch (spec.kind) {
                case "videoplayer" -> R.drawable.ic_mtrl_circle_play;
                case "mapplaceholder" -> R.drawable.ic_mtrl_location;
                default -> R.drawable.ic_mtrl_camera;
            });
            icon.setColorFilter(Material3Widgets.GOLD);
            LayoutParams iconParams = new LayoutParams(dp(context, 56), dp(context, 56));
            iconParams.gravity = Gravity.CENTER;
            addView(icon, iconParams);

            TextView caption = label(context, switch (spec.kind) {
                case "videoplayer" -> "Video";
                case "mapplaceholder" -> "Map";
                default -> "Camera";
            }, 14, 0xFFD8CFC0, false);
            LayoutParams captionParams = new LayoutParams(
                    LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            captionParams.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
            captionParams.bottomMargin = dp(context, 16);
            addView(caption, captionParams);

            if ("camera".equals(spec.kind)) {
                View shutter = new View(context);
                GradientDrawable ring = new GradientDrawable();
                ring.setShape(GradientDrawable.OVAL);
                ring.setStroke(dp(context, 3), Color.WHITE);
                shutter.setBackground(ring);
                LayoutParams shutterParams = new LayoutParams(dp(context, 56), dp(context, 56));
                shutterParams.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
                shutterParams.bottomMargin = dp(context, 40);
                addView(shutter, shutterParams);
            }
        }

        @Override
        public void setBackgroundColor(int color) {
            if (color != 0xffffff) super.setBackgroundColor(color);
        }

        @Override
        protected void dispatchDraw(@NonNull Canvas canvas) {
            super.dispatchDraw(canvas);
            selection.draw(canvas, this);
        }

        @Override public ViewBean getBean() { return selection.bean; }
        @Override public void setBean(ViewBean bean) { selection.bean = bean; }
        @Override public boolean getFixed() { return selection.fixed; }
        @Override public void setFixed(boolean fixed) { selection.fixed = fixed; }
        @Override public void setSelection(boolean selected) {
            selection.selected = selected;
            invalidate();
        }
    }
}
