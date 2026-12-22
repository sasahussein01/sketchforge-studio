package pro.sketchware.material3.icons;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Pair;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import a.a.a.KB;
import a.a.a.oB;
import a.a.a.wq;
import pro.sketchware.R;
import pro.sketchware.activities.importicon.adapters.IconAdapter;
import pro.sketchware.material3.Material3Widgets;
import pro.sketchware.utility.SketchwareUtil;

/**
 * SketchForge Material icon library: search + categories + styles over the
 * bundled Material icon pack (2,191 icons, round/outline/baseline/sharp/
 * two-tone), rendered from the extracted SVGs.
 *
 * Two modes:
 *  - return_icon=true (from Manage Image): picking an icon asks for a name
 *    and returns iconName/iconPath/iconColor/iconColorHex, the same result
 *    contract as ImportIconActivity, so the icon is added to the project and
 *    can be used by ImageView/FAB/buttons (app:icon / app:srcCompat).
 *  - browse mode (from the design palette): picking shows the icon name and
 *    copies it, with a hint on importing it into the project.
 */
public class MaterialIconLibraryActivity extends BaseAppCompatActivity
        implements IconAdapter.OnIconSelectedListener {

    private static final String[] STYLES = {"round", "outline", "baseline", "sharp", "twotone"};
    private static final String[] STYLE_LABELS = {"Round", "Outline", "Baseline", "Sharp", "Two tone"};

    private final List<Pair<String, String>> allIcons = new ArrayList<>();
    private IconAdapter adapter;
    private TextView countView;
    private LinearProgressIndicator progress;
    private String selectedStyle = "round";
    private String selectedCategory = MaterialIconCategories.ALL;
    private String query = "";
    private int selectedColor = Material3Widgets.GOLD;
    private boolean returnIcon;
    private ArrayList<String> alreadyAddedImageNames;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        enableEdgeToEdgeNoContrast();
        super.onCreate(savedInstanceState);
        returnIcon = getIntent().getBooleanExtra("return_icon", false);
        alreadyAddedImageNames = getIntent().getStringArrayListExtra("imageNames");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        MaterialToolbar toolbar = new MaterialToolbar(this);
        toolbar.setTitle("Material Icons");
        toolbar.setSubtitle(returnIcon ? "Pick an icon to add to the project"
                : "2,191 icons \\u00b7 search, categories, styles");
        toolbar.setNavigationIcon(R.drawable.ic_mtrl_arrow_left);
        toolbar.setNavigationOnClickListener(v -> finish());
        root.addView(toolbar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        progress = new LinearProgressIndicator(this);
        progress.setIndeterminate(true);
        root.addView(progress, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        int pad = dp(16);
        TextInputLayout searchLayout = new TextInputLayout(this, null,
                com.google.android.material.R.attr.textInputOutlinedStyle);
        searchLayout.setHint("Search icons (e.g. home, arrow, cart)");
        searchLayout.setBoxBackgroundMode(TextInputLayout.BOX_BACKGROUND_OUTLINE);
        TextInputEditText searchInput = new TextInputEditText(this);
        searchLayout.addView(searchInput, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        searchParams.setMargins(pad, dp(8), pad, 0);
        root.addView(searchLayout, searchParams);
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override
            public void afterTextChanged(Editable s) {
                query = s.toString().trim().toLowerCase(Locale.ROOT).replace(' ', '_');
                applyFilter();
            }
        });

        root.addView(chipScroller(MaterialIconCategories.categories(), 0, label -> {
            selectedCategory = label;
            applyFilter();
        }));
        root.addView(chipScroller(STYLE_LABELS, 0, label -> {
            for (int i = 0; i < STYLE_LABELS.length; i++) {
                if (STYLE_LABELS[i].equals(label)) selectedStyle = STYLES[i];
            }
            adapter.setSelectedIconType(selectedStyle);
            adapter.notifyDataSetChanged();
        }));
        root.addView(chipScroller(new String[]{"Gold", "Neutral", "White", "Black"}, 0, label -> {
            selectedColor = switch (label) {
                case "Neutral" -> 0xFF9E9E9E;
                case "White" -> Color.WHITE;
                case "Black" -> Color.BLACK;
                default -> Material3Widgets.GOLD;
            };
            adapter.setSelectedColor(selectedColor);
            adapter.notifyDataSetChanged();
        }));

        countView = new TextView(this);
        countView.setTextSize(12);
        countView.setTextColor(MaterialColors.getColor(countView,
                com.google.android.material.R.attr.colorOnSurfaceVariant, Color.GRAY));
        LinearLayout.LayoutParams countParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        countParams.setMargins(pad, dp(4), pad, dp(4));
        root.addView(countView, countParams);

        RecyclerView recyclerView = new RecyclerView(this);
        int columns = Math.max(4, getResources().getDisplayMetrics().widthPixels / dp(84));
        recyclerView.setLayoutManager(new GridLayoutManager(this, columns));
        adapter = new IconAdapter(this, selectedStyle, selectedColor, this);
        recyclerView.setAdapter(adapter);
        root.addView(recyclerView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
        loadIcons();
    }

    private interface ChipListener {
        void onChip(String label);
    }

    private HorizontalScrollView chipScroller(String[] labels, int checkedIndex, ChipListener listener) {
        ChipGroup group = new ChipGroup(this);
        group.setSingleSelection(true);
        group.setSelectionRequired(true);
        group.setChipSpacingHorizontal(dp(8));
        int pad = dp(16);
        group.setPadding(pad, dp(8), pad, 0);
        for (int i = 0; i < labels.length; i++) {
            Chip chip = new Chip(this, null,
                    com.google.android.material.R.attr.chipFilterStyle);
            chip.setId(ViewGroup.generateViewId());
            chip.setText(labels[i]);
            chip.setCheckable(true);
            final String label = labels[i];
            chip.setOnClickListener(v -> listener.onChip(label));
            group.addView(chip);
            if (i == checkedIndex) group.check(chip.getId());
        }
        HorizontalScrollView scroller = new HorizontalScrollView(this);
        scroller.setHorizontalScrollBarEnabled(false);
        scroller.addView(group, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return scroller;
    }

    private void loadIcons() {
        new Thread(() -> {
            try {
                String storeLocation = wq.getExtractedIconPackStoreLocation();
                if (!new oB().e(storeLocation)) {
                    KB.a(this, "icons" + File.separator + "icon_pack.zip", storeLocation);
                }
                File svgDir = new File(storeLocation, "svg");
                File[] folders = svgDir.listFiles(File::isDirectory);
                List<Pair<String, String>> icons = new ArrayList<>();
                if (folders != null) {
                    for (File folder : folders) {
                        icons.add(new Pair<>(folder.getName(), folder.getAbsolutePath()));
                    }
                }
                Collections.sort(icons, (a, b) -> a.first.compareTo(b.first));
                runOnUiThread(() -> {
                    allIcons.clear();
                    allIcons.addAll(icons);
                    progress.setVisibility(android.view.View.GONE);
                    applyFilter();
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    progress.setVisibility(android.view.View.GONE);
                    SketchwareUtil.toastError("Could not load icon pack: " + e.getMessage());
                });
            }
        }).start();
    }

    private void applyFilter() {
        List<Pair<String, String>> filtered = new ArrayList<>();
        for (Pair<String, String> icon : allIcons) {
            if (!query.isEmpty() && !icon.first.toLowerCase(Locale.ROOT).contains(query)) {
                continue;
            }
            if (!MaterialIconCategories.ALL.equals(selectedCategory)
                    && !MaterialIconCategories.categoryOf(icon.first).equals(selectedCategory)) {
                continue;
            }
            filtered.add(icon);
        }
        adapter.submitList(filtered);
        countView.setText(filtered.size() + " icons \\u00b7 " + selectedCategory
                + (query.isEmpty() ? "" : " \\u00b7 \\u201c" + query + "\\u201d"));
    }

    @Override
    public void onIconSelected(int position) {
        if (position < 0 || position >= adapter.getCurrentList().size()) return;
        Pair<String, String> icon = adapter.getCurrentList().get(position);
        String iconPath = icon.second + File.separator + selectedStyle + ".svg";
        String defaultName = ("icon_" + icon.first + "_" + selectedStyle)
                .replaceAll("[^a-z0-9_]", "_");
        if (!returnIcon) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(icon.first)
                    .setMessage("Category: " + MaterialIconCategories.categoryOf(icon.first)
                            + "\\nStyle: " + selectedStyle
                            + "\\n\\nTo use it in this project, import it from "
                            + "Manage Image \\u203a Import icon, then reference it from an "
                            + "ImageView, FAB, or a Material button's app:icon.")
                    .setPositiveButton("Copy name", (dialog, which) -> {
                        ClipboardManager clipboard =
                                (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                        if (clipboard != null) {
                            clipboard.setPrimaryClip(ClipData.newPlainText("icon", defaultName));
                        }
                        SketchwareUtil.toast("Copied " + defaultName);
                    })
                    .setNegativeButton("Close", null)
                    .show();
            return;
        }

        EditText nameInput = new EditText(this);
        nameInput.setText(defaultName);
        nameInput.setSelectAllOnFocus(true);
        int pad = dp(20);
        nameInput.setPadding(pad, dp(8), pad, dp(8));
        new MaterialAlertDialogBuilder(this)
                .setTitle("Add " + icon.first)
                .setMessage("Name in project resources:")
                .setView(nameInput)
                .setPositiveButton("Add", (dialog, which) -> {
                    String name = nameInput.getText().toString().trim()
                            .toLowerCase(Locale.ROOT);
                    if (!name.matches("[a-z][a-z0-9_]*")) {
                        SketchwareUtil.toastError(
                                "Name must start with a letter and use a-z, 0-9, _");
                        return;
                    }
                    if (alreadyAddedImageNames != null && alreadyAddedImageNames.contains(name)) {
                        SketchwareUtil.toastError("An image with this name already exists");
                        return;
                    }
                    Intent intent = new Intent();
                    intent.putExtra("iconName", name);
                    intent.putExtra("iconPath", iconPath);
                    intent.putExtra("iconColor", selectedColor);
                    intent.putExtra("iconColorHex",
                            "#" + String.format("%06X", selectedColor & 0xFFFFFF));
                    setResult(Activity.RESULT_OK, intent);
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}
