package pro.sketchware.material3;

import android.graphics.Color;
import android.view.Gravity;
import android.widget.LinearLayout;

import com.besome.sketch.beans.ViewBean;

import java.util.ArrayList;
import java.util.List;

import mod.agus.jcoderz.beans.ViewBeans;
import pro.sketchware.R;

/**
 * SketchForge Material 3 widget registry.
 *
 * One spec drives the palette entry, the canvas item (see
 * {@link Material3ItemFactory}) and the generated layout XML: the bean's
 * convert is the fully-qualified view class written to the built
 * project's layout and inject carries its Material 3 style/attrs.
 * Type ids 49-97 are declared in {@link ViewBeans}; their class hierarchy
 * for the property/block editors lives in a.a.a.Gx.
 */
public final class Material3Widgets {

    /** Calm champagne-gold accent used across SketchForge. */
    public static final int GOLD = 0xFFC8A96A;

    public static final class Spec {
        public final int type;
        public final String title;
        public final String typeName;
        public final String convert;
        public final String inject;
        public final int iconRes;
        public final String category;
        public final String defaultText;
        public final int width;
        public final int height;
        public final String kind;
        public final boolean layoutPalette;
        public final int checked;
        public final int progress;
        public final int textSize;
        public final String textColorMode;

        Spec(int type, String title, String typeName, String convert, String inject,
             int iconRes, String category, String defaultText, int width, int height,
             String kind, boolean layoutPalette, int checked, int progress,
             int textSize, String textColorMode) {
            this.type = type;
            this.title = title;
            this.typeName = typeName;
            this.convert = convert;
            this.inject = inject;
            this.iconRes = iconRes;
            this.category = category;
            this.defaultText = defaultText;
            this.width = width;
            this.height = height;
            this.kind = kind;
            this.layoutPalette = layoutPalette;
            this.checked = checked;
            this.progress = progress;
            this.textSize = textSize;
            this.textColorMode = textColorMode;
        }

        public ViewBean createBean() {
            ViewBean bean = new ViewBean();
            bean.type = type;
            bean.convert = convert;
            bean.inject = inject;
            bean.checked = checked;
            bean.progress = progress;
            bean.max = 100;
            bean.layout.width = width;
            bean.layout.height = height;
            bean.layout.orientation = ("listitem".equals(kind) || "audioplayer".equals(kind))
                    ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL;
            bean.layout.gravity = switch (kind) {
                case "button", "gradientbutton", "iconbutton", "badge", "counter",
                     "chip", "extfab" -> Gravity.CENTER;
                default -> Gravity.NO_GRAVITY;
            };
            int pad = switch (kind) {
                case "card", "glasscard", "dialog", "bottomsheet", "snackbar",
                     "datepicker", "timepicker" -> 16;
                case "navbar", "navrail", "navdrawer", "tabs", "topappbar",
                     "textfield", "divider", "slider", "searchbar" -> 0;
                default -> 8;
            };
            bean.layout.paddingLeft = pad;
            bean.layout.paddingTop = pad;
            bean.layout.paddingRight = pad;
            bean.layout.paddingBottom = pad;
            bean.layout.marginLeft = 8;
            bean.layout.marginTop = 8;
            bean.layout.marginRight = 8;
            bean.layout.marginBottom = 8;
            bean.text.text = defaultText;
            bean.text.textSize = textSize;
            bean.text.textColor = switch (textColorMode) {
                case "white" -> Color.WHITE;
                case "gold" -> GOLD;
                // 0xffffff is Sketchware's "use theme default" sentinel.
                default -> 0xffffff;
            };
            if ("counter".equals(kind)) {
                bean.text.textType = 1; // bold
            }
            return bean;
        }
    }

    public static final List<Spec> SPECS = List.of(
            new Spec(ViewBeans.VIEW_TYPE_M3_FILLED_BUTTON, "M3 Filled Button", "M3FilledButton", "com.google.android.material.button.MaterialButton", "style=\"@style/Widget.Material3.Button\"\napp:cornerRadius=\"20dp\"", R.drawable.ic_mtrl_button_click, "Buttons", "Button", -2, -2, "button", false, 0, 0, 14, "white"),
            new Spec(ViewBeans.VIEW_TYPE_M3_TONAL_BUTTON, "M3 Tonal Button", "M3TonalButton", "com.google.android.material.button.MaterialButton", "style=\"@style/Widget.Material3.Button.TonalButton\"\napp:cornerRadius=\"20dp\"", R.drawable.ic_mtrl_button_click, "Buttons", "Button", -2, -2, "button", false, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_OUTLINED_BUTTON, "M3 Outlined Button", "M3OutlinedButton", "com.google.android.material.button.MaterialButton", "style=\"@style/Widget.Material3.Button.OutlinedButton\"\napp:cornerRadius=\"20dp\"", R.drawable.ic_mtrl_button_click, "Buttons", "Button", -2, -2, "button", false, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_TEXT_BUTTON, "M3 Text Button", "M3TextButton", "com.google.android.material.button.MaterialButton", "style=\"@style/Widget.Material3.Button.TextButton\"", R.drawable.ic_mtrl_button_click, "Buttons", "Button", -2, -2, "button", false, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_ELEVATED_BUTTON, "M3 Elevated Button", "M3ElevatedButton", "com.google.android.material.button.MaterialButton", "style=\"@style/Widget.Material3.Button.ElevatedButton\"\napp:cornerRadius=\"20dp\"", R.drawable.ic_mtrl_button_click, "Buttons", "Button", -2, -2, "button", false, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_FAB, "M3 FAB", "M3Fab", "com.google.android.material.floatingactionbutton.FloatingActionButton", "app:srcCompat=\"@android:drawable/ic_input_add\"", R.drawable.ic_mtrl_fab, "Buttons", "", -2, -2, "fab", false, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_EXTENDED_FAB, "M3 Extended FAB", "M3ExtendedFab", "com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton", "app:icon=\"@android:drawable/ic_input_add\"", R.drawable.ic_mtrl_fab, "Buttons", "Create", -2, -2, "extfab", false, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_ICON_BUTTON, "M3 IconButton", "M3IconButton", "com.google.android.material.button.MaterialButton", "style=\"@style/Widget.Material3.Button.IconButton\"\napp:icon=\"@android:drawable/ic_menu_search\"\napp:iconGravity=\"textStart\"", R.drawable.ic_mtrl_search, "Buttons", "", 48, 48, "iconbutton", false, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_ASSIST_CHIP, "Assist Chip", "M3AssistChip", "com.google.android.material.chip.Chip", "style=\"@style/Widget.Material3.Chip.Assist\"", R.drawable.ic_mtrl_label, "Chips & Selection", "Assist", -2, -2, "chip", false, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_FILTER_CHIP, "Filter Chip", "M3FilterChip", "com.google.android.material.chip.Chip", "style=\"@style/Widget.Material3.Chip.Filter\"\nandroid:checkable=\"true\"", R.drawable.ic_mtrl_filter, "Chips & Selection", "Filter", -2, -2, "chip", false, 1, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_INPUT_CHIP, "Input Chip", "M3InputChip", "com.google.android.material.chip.Chip", "style=\"@style/Widget.Material3.Chip.Input\"", R.drawable.ic_mtrl_label, "Chips & Selection", "Input", -2, -2, "chip", false, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_SUGGESTION_CHIP, "Suggestion Chip", "M3SuggestionChip", "com.google.android.material.chip.Chip", "style=\"@style/Widget.Material3.Chip.Suggestion\"", R.drawable.ic_mtrl_bulb, "Chips & Selection", "Suggestion", -2, -2, "chip", false, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_SLIDER, "M3 Slider", "M3Slider", "com.google.android.material.slider.Slider", "app:valueFrom=\"0\"\napp:valueTo=\"100\"\napp:value=\"40\"", R.drawable.ic_mtrl_seekbar, "Chips & Selection", "", -1, -2, "slider", false, 0, 40, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_SWITCH, "Material Switch", "MaterialSwitch", "com.google.android.material.materialswitch.MaterialSwitch", "android:checked=\"true\"", R.drawable.ic_mtrl_toggle, "Chips & Selection", "Switch", -2, -2, "switch", false, 1, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_CHECKBOX, "Material Checkbox", "MaterialCheckBox", "com.google.android.material.checkbox.MaterialCheckBox", "android:checked=\"true\"", R.drawable.ic_mtrl_checkbox, "Chips & Selection", "Checkbox", -2, -2, "checkbox", false, 1, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_RADIO, "Material Radio", "MaterialRadioButton", "com.google.android.material.radiobutton.MaterialRadioButton", "android:checked=\"true\"", R.drawable.ic_mtrl_radio_btn, "Chips & Selection", "Radio", -2, -2, "radio", false, 1, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_TEXTFIELD_OUTLINED, "TextField Outlined", "M3TextFieldOutlined", "com.google.android.material.textfield.TextInputLayout", "style=\"@style/Widget.Material3.TextInputLayout.OutlinedBox\"\napp:hint=\"Label\"", R.drawable.ic_mtrl_edittext, "Text Fields", "Label", -1, -2, "textfield", true, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_TEXTFIELD_FILLED, "TextField Filled", "M3TextFieldFilled", "com.google.android.material.textfield.TextInputLayout", "style=\"@style/Widget.Material3.TextInputLayout.FilledBox\"\napp:hint=\"Label\"", R.drawable.ic_mtrl_edittext, "Text Fields", "Label", -1, -2, "textfield", true, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_ELEVATED_CARD, "Elevated Card", "M3ElevatedCard", "com.google.android.material.card.MaterialCardView", "style=\"@style/Widget.Material3.CardView.Elevated\"\napp:cardCornerRadius=\"16dp\"", R.drawable.ic_mtrl_box, "Cards & Surfaces", "", -1, 120, "card", true, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_FILLED_CARD, "Filled Card", "M3FilledCard", "com.google.android.material.card.MaterialCardView", "style=\"@style/Widget.Material3.CardView.Filled\"\napp:cardCornerRadius=\"16dp\"", R.drawable.ic_mtrl_box, "Cards & Surfaces", "", -1, 120, "card", true, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_OUTLINED_CARD, "Outlined Card", "M3OutlinedCard", "com.google.android.material.card.MaterialCardView", "style=\"@style/Widget.Material3.CardView.Outlined\"\napp:cardCornerRadius=\"16dp\"", R.drawable.ic_mtrl_box, "Cards & Surfaces", "", -1, 120, "card", true, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_DIALOG, "M3 Dialog", "M3Dialog", "com.google.android.material.card.MaterialCardView", "app:cardCornerRadius=\"28dp\"\napp:cardElevation=\"6dp\"", R.drawable.ic_mtrl_dialog, "Cards & Surfaces", "Dialog title", -1, -2, "dialog", true, 0, 0, 16, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_BOTTOM_SHEET, "Bottom Sheet", "M3BottomSheet", "com.google.android.material.card.MaterialCardView", "app:cardCornerRadius=\"28dp\"\napp:cardElevation=\"4dp\"", R.drawable.ic_mtrl_swipe_up, "Cards & Surfaces", "Bottom sheet", -1, -2, "bottomsheet", true, 0, 0, 16, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_NAV_BAR, "Navigation Bar", "M3NavigationBar", "com.google.android.material.navigation.NavigationBarView", "app:labelVisibilityMode=\"labeled\"", R.drawable.ic_mtrl_interface, "Navigation", "", -1, -2, "navbar", true, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_NAV_RAIL, "Navigation Rail", "M3NavigationRail", "com.google.android.material.navigationrail.NavigationRailView", "app:labelVisibilityMode=\"labeled\"", R.drawable.ic_mtrl_sidebar, "Navigation", "", 80, 320, "navrail", true, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_NAV_DRAWER, "Navigation Drawer", "M3NavigationDrawer", "com.google.android.material.navigation.NavigationView", "", R.drawable.ic_mtrl_sidebar, "Navigation", "", 280, 400, "navdrawer", true, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_TABS, "M3 Tabs", "M3Tabs", "com.google.android.material.tabs.TabLayout", "style=\"@style/Widget.Material3.TabLayout\"\napp:tabMode=\"fixed\"\napp:tabGravity=\"fill\"", R.drawable.ic_mtrl_interface, "Navigation", "", -1, -2, "tabs", true, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_LINEAR_PROGRESS, "Linear Progress", "M3LinearProgress", "com.google.android.material.progressindicator.LinearProgressIndicator", "app:indeterminate=\"false\"", R.drawable.ic_mtrl_progress_bar, "Communication", "", -1, -2, "linearprogress", false, 0, 60, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_CIRCULAR_PROGRESS, "Circular Progress", "M3CircularProgress", "com.google.android.material.progressindicator.CircularProgressIndicator", "app:indeterminate=\"false\"", R.drawable.ic_mtrl_progress, "Communication", "", 56, 56, "circularprogress", false, 0, 60, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_SNACKBAR, "Snackbar", "M3Snackbar", "com.google.android.material.card.MaterialCardView", "app:cardCornerRadius=\"12dp\"\napp:cardBackgroundColor=\"#FF2B2620\"\napp:cardElevation=\"6dp\"", R.drawable.ic_mtrl_chat, "Communication", "Message sent", -1, -2, "snackbar", false, 0, 0, 14, "white"),
            new Spec(ViewBeans.VIEW_TYPE_M3_SEARCH_BAR, "Search Bar", "M3SearchBar", "com.google.android.material.search.SearchBar", "android:hint=\"Search\"", R.drawable.ic_mtrl_search, "Communication", "Search", -1, -2, "searchbar", false, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_SEGMENTED, "Segmented Button", "M3SegmentedButton", "com.google.android.material.button.MaterialButtonToggleGroup", "app:singleSelection=\"true\"\napp:selectionRequired=\"true\"", R.drawable.ic_mtrl_interface, "Chips & Selection", "", -2, -2, "segmented", false, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_BADGE, "Badge", "M3Badge", "TextView", "android:background=\"?attr/colorPrimary\"\nandroid:gravity=\"center\"", R.drawable.ic_mtrl_badge, "Communication", "3", -2, -2, "badge", false, 0, 0, 12, "white"),
            new Spec(ViewBeans.VIEW_TYPE_M3_DIVIDER, "Divider", "M3Divider", "com.google.android.material.divider.MaterialDivider", "app:dividerInsetStart=\"16dp\"\napp:dividerInsetEnd=\"16dp\"", R.drawable.ic_mtrl_height, "Cards & Surfaces", "", -1, -2, "divider", false, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_LIST_ITEM, "List Item", "M3ListItem", "LinearLayout", "android:orientation=\"horizontal\"\nandroid:gravity=\"center_vertical\"", R.drawable.ic_mtrl_list, "Cards & Surfaces", "List item title", -1, -2, "listitem", false, 0, 0, 16, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_TOP_APP_BAR, "Top App Bar", "M3TopAppBar", "com.google.android.material.appbar.MaterialToolbar", "app:title=\"Title\"", R.drawable.ic_mtrl_interface, "Navigation", "Title", -1, -2, "topappbar", true, 0, 0, 16, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_DATE_PICKER, "M3 Date Picker", "M3DatePicker", "com.google.android.material.card.MaterialCardView", "app:cardCornerRadius=\"28dp\"\napp:cardElevation=\"6dp\"", R.drawable.ic_mtrl_calendar, "Pickers", "Select date", -1, -2, "datepicker", false, 0, 0, 16, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_M3_TIME_PICKER, "M3 Time Picker", "M3TimePicker", "com.google.android.material.card.MaterialCardView", "app:cardCornerRadius=\"28dp\"\napp:cardElevation=\"6dp\"", R.drawable.ic_mtrl_time, "Pickers", "Select time", -1, -2, "timepicker", false, 0, 0, 16, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_FORGE_GLASS_CARD, "Glass Card", "ForgeGlassCard", "com.google.android.material.card.MaterialCardView", "app:cardCornerRadius=\"24dp\"\napp:cardElevation=\"0dp\"\napp:cardBackgroundColor=\"#33FFFFFF\"\napp:strokeColor=\"#66FFFFFF\"\napp:strokeWidth=\"1dp\"", R.drawable.ic_mtrl_opacity_non, "Forge Special", "", -1, 140, "glasscard", true, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_FORGE_GRADIENT_BUTTON, "Gradient Button", "ForgeGradientButton", "com.google.android.material.button.MaterialButton", "app:backgroundTint=\"#C8A96A\"\napp:cornerRadius=\"24dp\"", R.drawable.ic_mtrl_palette, "Forge Special", "Gradient", -2, -2, "gradientbutton", false, 0, 0, 14, "white"),
            new Spec(ViewBeans.VIEW_TYPE_FORGE_CIRCULAR_PERCENT, "Circular Percent", "ForgeCircularPercent", "com.google.android.material.progressindicator.CircularProgressIndicator", "app:indeterminate=\"false\"\napp:indicatorSize=\"96dp\"\napp:trackThickness=\"8dp\"", R.drawable.ic_mtrl_progress, "Forge Special", "75%", 110, 110, "circularpercent", false, 0, 75, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_FORGE_COUNTER, "Number Counter", "ForgeCounter", "TextView", "android:gravity=\"center\"", R.drawable.ic_mtrl_numbers, "Forge Special", "1,248", -2, -2, "counter", false, 0, 0, 32, "gold"),
            new Spec(ViewBeans.VIEW_TYPE_FORGE_BAR_CHART, "Bar Chart", "ForgeBarChart", "LinearLayout", "android:background=\"?attr/colorSurfaceContainer\"", R.drawable.ic_mtrl_sprint, "Forge Special", "", -1, 180, "barchart", false, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_FORGE_LINE_CHART, "Line Chart", "ForgeLineChart", "LinearLayout", "android:background=\"?attr/colorSurfaceContainer\"", R.drawable.ic_mtrl_sprint, "Forge Special", "", -1, 180, "linechart", false, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_FORGE_AUDIO_PLAYER, "Audio Player", "ForgeAudioPlayer", "LinearLayout", "android:orientation=\"horizontal\"\nandroid:gravity=\"center_vertical\"", R.drawable.ic_mtrl_music, "Forge Special", "Audio title", -1, -2, "audioplayer", false, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_FORGE_VIDEO_PLAYER, "Video Player", "ForgeVideoPlayer", "android.widget.VideoView", "", R.drawable.ic_mtrl_video, "Forge Special", "", -1, 200, "videoplayer", false, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_FORGE_QR_CODE, "QR Code", "ForgeQrCode", "android.widget.ImageView", "android:contentDescription=\"QR code\"", R.drawable.ic_mtrl_grid, "Forge Special", "", 160, 160, "qr", false, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_FORGE_MAP, "Map Placeholder", "ForgeMapPlaceholder", "FrameLayout", "android:background=\"?attr/colorSurfaceContainer\"", R.drawable.ic_mtrl_map, "Forge Special", "", -1, 220, "mapplaceholder", false, 0, 0, 14, "sentinel"),
            new Spec(ViewBeans.VIEW_TYPE_FORGE_CAMERA, "Camera Preview", "ForgeCameraPreview", "android.view.TextureView", "", R.drawable.ic_mtrl_camera, "Forge Special", "", -1, 240, "camera", false, 0, 0, 14, "sentinel")
    );

    private Material3Widgets() {
    }

    public static Spec byTitle(String title) {
        for (Spec spec : SPECS) {
            if (spec.title.equals(title)) return spec;
        }
        return null;
    }

    public static Spec byType(int type) {
        for (Spec spec : SPECS) {
            if (spec.type == type) return spec;
        }
        return null;
    }

    public static boolean isMaterial3Type(int type) {
        return byType(type) != null;
    }

    public static List<String> categories(boolean layoutPalette) {
        List<String> result = new ArrayList<>();
        for (Spec spec : SPECS) {
            if (spec.layoutPalette == layoutPalette && !result.contains(spec.category)) {
                result.add(spec.category);
            }
        }
        return result;
    }

    public static List<Spec> byCategory(String category, boolean layoutPalette) {
        List<Spec> result = new ArrayList<>();
        for (Spec spec : SPECS) {
            if (spec.layoutPalette == layoutPalette && spec.category.equals(category)) {
                result.add(spec);
            }
        }
        return result;
    }
}
