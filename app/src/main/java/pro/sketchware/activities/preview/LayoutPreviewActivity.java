package pro.sketchware.activities.preview;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.besome.sketch.beans.ViewBean;
import com.besome.sketch.editor.view.ItemView;
import com.besome.sketch.editor.view.ViewPane;
import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.color.MaterialColors;

import java.util.ArrayList;

import a.a.a.jC;
import a.a.a.mB;
import pro.sketchware.R;
import pro.sketchware.tools.ViewBeanParser;
import pro.sketchware.utility.SketchwareUtil;

/**
 * Professional layout preview: phone frame with status bar, project / dark /
 * light theme, LTR / RTL direction, and multiple device sizes scaled to fit.
 * The preview itself is the editor's ViewPane, so Material 3 and Forge
 * special widgets render exactly as on the design canvas.
 */
public class LayoutPreviewActivity extends BaseAppCompatActivity {

    private static final String[] THEME_LABELS = {"Project", "Dark", "Light"};
    private static final String[] DIRECTION_LABELS = {"LTR", "RTL"};
    private static final String[] SIZE_LABELS = {
            "Compact 360\u00d7640", "Phone 393\u00d7852", "Large 412\u00d7915",
            "Tablet 800\u00d71280", "Landscape 852\u00d7393"};
    private static final int[][] SIZES = {
            {360, 640}, {393, 852}, {412, 915}, {800, 1280}, {852, 393}};

    private ViewPane pane;
    private String content;
    private String scId;
    private String title;
    private Boolean forceDark;
    private boolean rtl;
    private int sizeIndex = 1;

    private FrameLayout stage;
    private MaterialCardView phoneFrame;
    private FrameLayout paneContainer;
    private View statusBar;
    private TextView statusTime;
    private TextView statusIcons;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        enableEdgeToEdgeNoContrast();
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_layout_preview);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Layout Preview");
            getSupportActionBar().setSubtitle(getIntent().getStringExtra("title"));
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowTitleEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> {
            if (!mB.a()) {
                onBackPressed();
            }
        });

        content = getIntent().getStringExtra("xml");
        scId = getIntent().getStringExtra("sc_id");
        title = getIntent().getStringExtra("title");

        stage = findViewById(R.id.stage);
        phoneFrame = findViewById(R.id.phoneFrame);
        paneContainer = findViewById(R.id.paneContainer);
        statusBar = findViewById(R.id.statusBar);
        statusTime = findViewById(R.id.statusTime);
        statusIcons = findViewById(R.id.statusIcons);

        buildChips(findViewById(R.id.themeGroup), THEME_LABELS, 0, index -> {
            forceDark = index == 0 ? null : index == 1;
            reloadPane();
        });
        buildChips(findViewById(R.id.directionGroup), DIRECTION_LABELS, 0, index -> {
            rtl = index == 1;
            reloadPane();
        });
        buildChips(findViewById(R.id.sizeGroup), SIZE_LABELS, sizeIndex, index -> {
            sizeIndex = index;
            applyFrameSize();
        });

        stage.addOnLayoutChangeListener((v, left, top, right, bottom,
                                         oldLeft, oldTop, oldRight, oldBottom) -> applyFrameScale());
        applyFrameSize();
        reloadPane();
    }

    private interface ChipIndexListener {
        void onSelected(int index);
    }

    private void buildChips(ChipGroup group, String[] labels, int checkedIndex,
                            ChipIndexListener listener) {
        for (int i = 0; i < labels.length; i++) {
            Chip chip = new Chip(this, null,
                    com.google.android.material.R.attr.chipFilterStyle);
            chip.setId(View.generateViewId());
            chip.setText(labels[i]);
            chip.setCheckable(true);
            final int index = i;
            chip.setOnClickListener(v -> listener.onSelected(index));
            group.addView(chip);
            if (i == checkedIndex) {
                group.check(chip.getId());
            }
        }
    }

    private void applyFrameSize() {
        int widthDp = SIZES[sizeIndex][0];
        int heightDp = SIZES[sizeIndex][1];
        ViewGroup.LayoutParams params = phoneFrame.getLayoutParams();
        params.width = dp(widthDp);
        params.height = dp(heightDp);
        phoneFrame.setLayoutParams(params);
        phoneFrame.setRadius(dp(sizeIndex == 3 ? 24 : 36));
        applyFrameScale();
    }

    private void applyFrameScale() {
        if (stage.getWidth() == 0 || stage.getHeight() == 0) return;
        float availableWidth = stage.getWidth() - stage.getPaddingLeft() - stage.getPaddingRight();
        float availableHeight = stage.getHeight() - stage.getPaddingTop() - stage.getPaddingBottom();
        float scale = Math.min(1f, Math.min(
                availableWidth / dp(SIZES[sizeIndex][0]),
                availableHeight / dp(SIZES[sizeIndex][1])));
        phoneFrame.setScaleX(scale);
        phoneFrame.setScaleY(scale);
    }

    private void reloadPane() {
        paneContainer.removeAllViews();
        pane = new ViewPane(this);
        pane.setLayoutDirection(rtl ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        paneContainer.addView(pane, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        try {
            pane.initialize(scId, true, forceDark);
            pane.updateRootLayout(scId, title);
            pane.setVerticalScrollBarEnabled(true);
            pane.setResourceManager(jC.d(scId));
        } catch (Exception e) {
            SketchwareUtil.toastError(e.toString());
            return;
        }
        applyStatusBarColors();
        if (content == null) {
            SketchwareUtil.toastError("content is null");
            return;
        }
        try {
            var parser = new ViewBeanParser(content);
            loadViews(parser.parse());
        } catch (Exception e) {
            SketchwareUtil.toastError(e.toString());
        }
    }

    private void applyStatusBarColors() {
        int surface = MaterialColors.getColor(statusBar, R.attr.colorSurface, Color.WHITE);
        double luminance = (0.299 * Color.red(surface)
                + 0.587 * Color.green(surface) + 0.114 * Color.blue(surface)) / 255.0;
        boolean dark = forceDark != null ? forceDark : luminance < 0.5;
        int background = forceDark == null
                ? MaterialColors.getColor(statusBar, R.attr.colorSurface, Color.WHITE)
                : dark ? 0xFF141218 : 0xFFFEF7FF;
        int foreground = dark ? Color.WHITE : 0xFF1D1B20;
        statusBar.setBackgroundColor(background);
        statusTime.setTextColor(foreground);
        statusIcons.setTextColor(foreground);
        phoneFrame.setCardBackgroundColor(background);
    }

    private ItemView loadView(ViewBean view) {
        var itemView = pane.createItemView(view);
        pane.addViewAndUpdateIndex(itemView);
        if (itemView instanceof ItemView sy) {
            sy.setFixed(true);
            return sy;
        }
        return null;
    }

    private ItemView loadViews(ArrayList<ViewBean> views) {
        ItemView itemView = null;
        for (ViewBean view : views) {
            if (views.indexOf(view) == 0) {
                view.parent = "root";
                view.parentType = 0;
                view.preParent = null;
                view.preParentType = -1;
                itemView = loadView(view);
            } else {
                loadView(view);
            }
        }
        return itemView;
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}
