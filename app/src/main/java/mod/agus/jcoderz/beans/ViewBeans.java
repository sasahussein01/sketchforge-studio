package mod.agus.jcoderz.beans;

import com.google.common.collect.BiMap;
import com.google.common.collect.ImmutableBiMap;

import pro.sketchware.R;

public class ViewBeans {

    public static final int VIEW_TYPE_WIDGET_RADIOBUTTON = 19;
    public static final int VIEW_TYPE_WIDGET_RATINGBAR = 20;
    public static final int VIEW_TYPE_WIDGET_VIDEOVIEW = 21;
    public static final int VIEW_TYPE_WIDGET_SEARCHVIEW = 22;
    public static final int VIEW_TYPE_WIDGET_AUTOCOMPLETETEXTVIEW = 23;
    public static final int VIEW_TYPE_WIDGET_MULTIAUTOCOMPLETETEXTVIEW = 24;
    public static final int VIEW_TYPE_WIDGET_GRIDVIEW = 25;
    public static final int VIEW_TYPE_WIDGET_ANALOGCLOCK = 26;
    public static final int VIEW_TYPE_WIDGET_DATEPICKER = 27;
    public static final int VIEW_TYPE_WIDGET_TIMEPICKER = 28;
    public static final int VIEW_TYPE_WIDGET_DIGITALCLOCK = 29;
    public static final int VIEW_TYPE_LAYOUT_TABLAYOUT = 30;
    public static final int VIEW_TYPE_LAYOUT_VIEWPAGER = 31;
    public static final int VIEW_TYPE_LAYOUT_BOTTOMNAVIGATIONVIEW = 32;
    public static final int VIEW_TYPE_WIDGET_BADGEVIEW = 33;
    public static final int VIEW_TYPE_WIDGET_PATTERNLOCKVIEW = 34;
    public static final int VIEW_TYPE_WIDGET_WAVESIDEBAR = 35;
    public static final int VIEW_TYPE_LAYOUT_CARDVIEW = 36;
    public static final int VIEW_TYPE_LAYOUT_COLLAPSINGTOOLBARLAYOUT = 37;
    public static final int VIEW_TYPE_LAYOUT_TEXTINPUTLAYOUT = 38;
    public static final int VIEW_TYPE_LAYOUT_SWIPEREFRESHLAYOUT = 39;
    public static final int VIEW_TYPE_LAYOUT_RADIOGROUP = 40;
    public static final int VIEW_TYPE_WIDGET_MATERIALBUTTON = 41;
    public static final int VIEW_TYPE_WIDGET_SIGNINBUTTON = 42;
    public static final int VIEW_TYPE_WIDGET_CIRCLEIMAGEVIEW = 43;
    public static final int VIEW_TYPE_WIDGET_LOTTIEANIMATIONVIEW = 44;
    public static final int VIEW_TYPE_WIDGET_YOUTUBEPLAYERVIEW = 45;
    public static final int VIEW_TYPE_WIDGET_OTPVIEW = 46;
    public static final int VIEW_TYPE_WIDGET_CODEVIEW = 47;
    public static final int VIEW_TYPE_WIDGET_RECYCLERVIEW = 48;
    // SketchForge: Material 3 + Forge special widgets (49-97)
    public static final int VIEW_TYPE_M3_FILLED_BUTTON = 49;
    public static final int VIEW_TYPE_M3_TONAL_BUTTON = 50;
    public static final int VIEW_TYPE_M3_OUTLINED_BUTTON = 51;
    public static final int VIEW_TYPE_M3_TEXT_BUTTON = 52;
    public static final int VIEW_TYPE_M3_ELEVATED_BUTTON = 53;
    public static final int VIEW_TYPE_M3_FAB = 54;
    public static final int VIEW_TYPE_M3_EXTENDED_FAB = 55;
    public static final int VIEW_TYPE_M3_ICON_BUTTON = 56;
    public static final int VIEW_TYPE_M3_ASSIST_CHIP = 57;
    public static final int VIEW_TYPE_M3_FILTER_CHIP = 58;
    public static final int VIEW_TYPE_M3_INPUT_CHIP = 59;
    public static final int VIEW_TYPE_M3_SUGGESTION_CHIP = 60;
    public static final int VIEW_TYPE_M3_SLIDER = 61;
    public static final int VIEW_TYPE_M3_SWITCH = 62;
    public static final int VIEW_TYPE_M3_CHECKBOX = 63;
    public static final int VIEW_TYPE_M3_RADIO = 64;
    public static final int VIEW_TYPE_M3_TEXTFIELD_OUTLINED = 65;
    public static final int VIEW_TYPE_M3_TEXTFIELD_FILLED = 66;
    public static final int VIEW_TYPE_M3_ELEVATED_CARD = 67;
    public static final int VIEW_TYPE_M3_FILLED_CARD = 68;
    public static final int VIEW_TYPE_M3_OUTLINED_CARD = 69;
    public static final int VIEW_TYPE_M3_DIALOG = 70;
    public static final int VIEW_TYPE_M3_BOTTOM_SHEET = 71;
    public static final int VIEW_TYPE_M3_NAV_BAR = 72;
    public static final int VIEW_TYPE_M3_NAV_RAIL = 73;
    public static final int VIEW_TYPE_M3_NAV_DRAWER = 74;
    public static final int VIEW_TYPE_M3_TABS = 75;
    public static final int VIEW_TYPE_M3_LINEAR_PROGRESS = 76;
    public static final int VIEW_TYPE_M3_CIRCULAR_PROGRESS = 77;
    public static final int VIEW_TYPE_M3_SNACKBAR = 78;
    public static final int VIEW_TYPE_M3_SEARCH_BAR = 79;
    public static final int VIEW_TYPE_M3_SEGMENTED = 80;
    public static final int VIEW_TYPE_M3_BADGE = 81;
    public static final int VIEW_TYPE_M3_DIVIDER = 82;
    public static final int VIEW_TYPE_M3_LIST_ITEM = 83;
    public static final int VIEW_TYPE_M3_TOP_APP_BAR = 84;
    public static final int VIEW_TYPE_M3_DATE_PICKER = 85;
    public static final int VIEW_TYPE_M3_TIME_PICKER = 86;
    public static final int VIEW_TYPE_FORGE_GLASS_CARD = 87;
    public static final int VIEW_TYPE_FORGE_GRADIENT_BUTTON = 88;
    public static final int VIEW_TYPE_FORGE_CIRCULAR_PERCENT = 89;
    public static final int VIEW_TYPE_FORGE_COUNTER = 90;
    public static final int VIEW_TYPE_FORGE_BAR_CHART = 91;
    public static final int VIEW_TYPE_FORGE_LINE_CHART = 92;
    public static final int VIEW_TYPE_FORGE_AUDIO_PLAYER = 93;
    public static final int VIEW_TYPE_FORGE_VIDEO_PLAYER = 94;
    public static final int VIEW_TYPE_FORGE_QR_CODE = 95;
    public static final int VIEW_TYPE_FORGE_MAP = 96;
    public static final int VIEW_TYPE_FORGE_CAMERA = 97;

    /**
     * Map that stores both a view's type and type name.
     */
    static BiMap<Integer, String> views = new ImmutableBiMap.Builder<Integer, String>()
            .put(VIEW_TYPE_WIDGET_RADIOBUTTON, "RadioButton")
            .put(VIEW_TYPE_WIDGET_RATINGBAR, "RatingBar")
            .put(VIEW_TYPE_WIDGET_VIDEOVIEW, "VideoView")
            .put(VIEW_TYPE_WIDGET_SEARCHVIEW, "SearchView")
            .put(VIEW_TYPE_WIDGET_AUTOCOMPLETETEXTVIEW, "AutoCompleteTextView")
            .put(VIEW_TYPE_WIDGET_MULTIAUTOCOMPLETETEXTVIEW, "MultiAutoCompleteTextView")
            .put(VIEW_TYPE_WIDGET_GRIDVIEW, "GridView")
            .put(VIEW_TYPE_WIDGET_ANALOGCLOCK, "AnalogClock")
            .put(VIEW_TYPE_WIDGET_DATEPICKER, "DatePicker")
            .put(VIEW_TYPE_WIDGET_TIMEPICKER, "TimePicker")
            .put(VIEW_TYPE_WIDGET_DIGITALCLOCK, "DigitalClock")
            .put(VIEW_TYPE_LAYOUT_TABLAYOUT, "TabLayout")
            .put(VIEW_TYPE_LAYOUT_VIEWPAGER, "ViewPager")
            .put(VIEW_TYPE_LAYOUT_BOTTOMNAVIGATIONVIEW, "BottomNavigationView")
            .put(VIEW_TYPE_WIDGET_BADGEVIEW, "BadgeView")
            .put(VIEW_TYPE_WIDGET_PATTERNLOCKVIEW, "PatternLockView")
            .put(VIEW_TYPE_WIDGET_WAVESIDEBAR, "WaveSideBar")
            .put(VIEW_TYPE_LAYOUT_CARDVIEW, "CardView")
            .put(VIEW_TYPE_LAYOUT_COLLAPSINGTOOLBARLAYOUT, "CollapsingToolbarLayout")
            .put(VIEW_TYPE_LAYOUT_TEXTINPUTLAYOUT, "TextInputLayout")
            .put(VIEW_TYPE_LAYOUT_SWIPEREFRESHLAYOUT, "SwipeRefreshLayout")
            .put(VIEW_TYPE_LAYOUT_RADIOGROUP, "RadioGroup")
            .put(VIEW_TYPE_WIDGET_MATERIALBUTTON, "MaterialButton")
            .put(VIEW_TYPE_WIDGET_SIGNINBUTTON, "SignInButton")
            .put(VIEW_TYPE_WIDGET_CIRCLEIMAGEVIEW, "CircleImageView")
            .put(VIEW_TYPE_WIDGET_LOTTIEANIMATIONVIEW, "LottieAnimationView")
            .put(VIEW_TYPE_WIDGET_YOUTUBEPLAYERVIEW, "YoutubePlayerView")
            .put(VIEW_TYPE_WIDGET_OTPVIEW, "OTPView")
            .put(VIEW_TYPE_WIDGET_CODEVIEW, "CodeView")
            .put(VIEW_TYPE_WIDGET_RECYCLERVIEW, "RecyclerView")
            .put(VIEW_TYPE_M3_FILLED_BUTTON, "M3FilledButton")
            .put(VIEW_TYPE_M3_TONAL_BUTTON, "M3TonalButton")
            .put(VIEW_TYPE_M3_OUTLINED_BUTTON, "M3OutlinedButton")
            .put(VIEW_TYPE_M3_TEXT_BUTTON, "M3TextButton")
            .put(VIEW_TYPE_M3_ELEVATED_BUTTON, "M3ElevatedButton")
            .put(VIEW_TYPE_M3_FAB, "M3Fab")
            .put(VIEW_TYPE_M3_EXTENDED_FAB, "M3ExtendedFab")
            .put(VIEW_TYPE_M3_ICON_BUTTON, "M3IconButton")
            .put(VIEW_TYPE_M3_ASSIST_CHIP, "M3AssistChip")
            .put(VIEW_TYPE_M3_FILTER_CHIP, "M3FilterChip")
            .put(VIEW_TYPE_M3_INPUT_CHIP, "M3InputChip")
            .put(VIEW_TYPE_M3_SUGGESTION_CHIP, "M3SuggestionChip")
            .put(VIEW_TYPE_M3_SLIDER, "M3Slider")
            .put(VIEW_TYPE_M3_SWITCH, "MaterialSwitch")
            .put(VIEW_TYPE_M3_CHECKBOX, "MaterialCheckBox")
            .put(VIEW_TYPE_M3_RADIO, "MaterialRadioButton")
            .put(VIEW_TYPE_M3_TEXTFIELD_OUTLINED, "M3TextFieldOutlined")
            .put(VIEW_TYPE_M3_TEXTFIELD_FILLED, "M3TextFieldFilled")
            .put(VIEW_TYPE_M3_ELEVATED_CARD, "M3ElevatedCard")
            .put(VIEW_TYPE_M3_FILLED_CARD, "M3FilledCard")
            .put(VIEW_TYPE_M3_OUTLINED_CARD, "M3OutlinedCard")
            .put(VIEW_TYPE_M3_DIALOG, "M3Dialog")
            .put(VIEW_TYPE_M3_BOTTOM_SHEET, "M3BottomSheet")
            .put(VIEW_TYPE_M3_NAV_BAR, "M3NavigationBar")
            .put(VIEW_TYPE_M3_NAV_RAIL, "M3NavigationRail")
            .put(VIEW_TYPE_M3_NAV_DRAWER, "M3NavigationDrawer")
            .put(VIEW_TYPE_M3_TABS, "M3Tabs")
            .put(VIEW_TYPE_M3_LINEAR_PROGRESS, "M3LinearProgress")
            .put(VIEW_TYPE_M3_CIRCULAR_PROGRESS, "M3CircularProgress")
            .put(VIEW_TYPE_M3_SNACKBAR, "M3Snackbar")
            .put(VIEW_TYPE_M3_SEARCH_BAR, "M3SearchBar")
            .put(VIEW_TYPE_M3_SEGMENTED, "M3SegmentedButton")
            .put(VIEW_TYPE_M3_BADGE, "M3Badge")
            .put(VIEW_TYPE_M3_DIVIDER, "M3Divider")
            .put(VIEW_TYPE_M3_LIST_ITEM, "M3ListItem")
            .put(VIEW_TYPE_M3_TOP_APP_BAR, "M3TopAppBar")
            .put(VIEW_TYPE_M3_DATE_PICKER, "M3DatePicker")
            .put(VIEW_TYPE_M3_TIME_PICKER, "M3TimePicker")
            .put(VIEW_TYPE_FORGE_GLASS_CARD, "ForgeGlassCard")
            .put(VIEW_TYPE_FORGE_GRADIENT_BUTTON, "ForgeGradientButton")
            .put(VIEW_TYPE_FORGE_CIRCULAR_PERCENT, "ForgeCircularPercent")
            .put(VIEW_TYPE_FORGE_COUNTER, "ForgeCounter")
            .put(VIEW_TYPE_FORGE_BAR_CHART, "ForgeBarChart")
            .put(VIEW_TYPE_FORGE_LINE_CHART, "ForgeLineChart")
            .put(VIEW_TYPE_FORGE_AUDIO_PLAYER, "ForgeAudioPlayer")
            .put(VIEW_TYPE_FORGE_VIDEO_PLAYER, "ForgeVideoPlayer")
            .put(VIEW_TYPE_FORGE_QR_CODE, "ForgeQrCode")
            .put(VIEW_TYPE_FORGE_MAP, "ForgeMapPlaceholder")
            .put(VIEW_TYPE_FORGE_CAMERA, "ForgeCameraPreview")
            .build();

    public static String buildClassInfo(int id) {
        return getViewTypeName(id);
    }

    public static int getViewTypeByTypeName(String typeName) {
        return views.inverse().containsKey(typeName) ? views.inverse().get(typeName) : 0;
    }

    public static String getViewTypeName(int id) {
        return views.containsKey(id) ? views.get(id) : "";
    }

    public static int getViewTypeResId(int id) {
        return switch (id) {
            case VIEW_TYPE_WIDGET_RADIOBUTTON -> R.drawable.ic_mtrl_radio_btn;
            case VIEW_TYPE_WIDGET_RATINGBAR -> R.drawable.ic_mtrl_star;
            case VIEW_TYPE_WIDGET_VIDEOVIEW -> R.drawable.ic_mtrl_video;
            case VIEW_TYPE_WIDGET_SEARCHVIEW -> R.drawable.ic_mtrl_search;
            case VIEW_TYPE_WIDGET_AUTOCOMPLETETEXTVIEW, VIEW_TYPE_WIDGET_MULTIAUTOCOMPLETETEXTVIEW,
                 VIEW_TYPE_LAYOUT_TEXTINPUTLAYOUT -> R.drawable.ic_mtrl_edittext;
            case VIEW_TYPE_WIDGET_GRIDVIEW -> R.drawable.ic_mtrl_grid;
            case VIEW_TYPE_WIDGET_RECYCLERVIEW -> R.drawable.ic_mtrl_list;
            case VIEW_TYPE_WIDGET_ANALOGCLOCK, VIEW_TYPE_WIDGET_TIMEPICKER,
                 VIEW_TYPE_WIDGET_DIGITALCLOCK -> R.drawable.ic_mtrl_time;
            case VIEW_TYPE_WIDGET_DATEPICKER -> R.drawable.ic_mtrl_calendar;
            case VIEW_TYPE_LAYOUT_TABLAYOUT -> R.drawable.ic_mtrl_tabs;
            case VIEW_TYPE_LAYOUT_VIEWPAGER -> R.drawable.ic_mtrl_viewpager;
            case VIEW_TYPE_LAYOUT_BOTTOMNAVIGATIONVIEW -> R.drawable.ic_mtrl_bottom_navigation;
            case VIEW_TYPE_WIDGET_BADGEVIEW -> R.drawable.ic_mtrl_badge;
            case VIEW_TYPE_WIDGET_PATTERNLOCKVIEW -> R.drawable.ic_mtrl_pattern;
            case VIEW_TYPE_WIDGET_WAVESIDEBAR -> R.drawable.ic_mtrl_sidebar;
            case VIEW_TYPE_LAYOUT_CARDVIEW -> R.drawable.ic_mtrl_rectangle;
            case VIEW_TYPE_LAYOUT_COLLAPSINGTOOLBARLAYOUT -> R.drawable.ic_mtrl_collapsing_toolbar;
            case VIEW_TYPE_LAYOUT_SWIPEREFRESHLAYOUT -> R.drawable.ic_mtrl_refresh;
            case VIEW_TYPE_LAYOUT_RADIOGROUP -> R.drawable.ic_mtrl_radio_partitial;
            case VIEW_TYPE_WIDGET_MATERIALBUTTON -> R.drawable.ic_mtrl_button_click;
            case VIEW_TYPE_WIDGET_SIGNINBUTTON -> R.drawable.ic_mtrl_login;
            case VIEW_TYPE_WIDGET_CIRCLEIMAGEVIEW -> R.drawable.ic_mtrl_camera;
            case VIEW_TYPE_WIDGET_LOTTIEANIMATIONVIEW -> R.drawable.ic_mtrl_animation;
            case VIEW_TYPE_WIDGET_YOUTUBEPLAYERVIEW -> R.drawable.ic_mtrl_youtube;
            case VIEW_TYPE_WIDGET_OTPVIEW -> R.drawable.ic_mtrl_password;
            case VIEW_TYPE_WIDGET_CODEVIEW -> R.drawable.ic_mtrl_terminal;
            case VIEW_TYPE_M3_FILLED_BUTTON -> R.drawable.ic_mtrl_button_click;
            case VIEW_TYPE_M3_TONAL_BUTTON -> R.drawable.ic_mtrl_button_click;
            case VIEW_TYPE_M3_OUTLINED_BUTTON -> R.drawable.ic_mtrl_button_click;
            case VIEW_TYPE_M3_TEXT_BUTTON -> R.drawable.ic_mtrl_button_click;
            case VIEW_TYPE_M3_ELEVATED_BUTTON -> R.drawable.ic_mtrl_button_click;
            case VIEW_TYPE_M3_FAB -> R.drawable.ic_mtrl_fab;
            case VIEW_TYPE_M3_EXTENDED_FAB -> R.drawable.ic_mtrl_fab;
            case VIEW_TYPE_M3_ICON_BUTTON -> R.drawable.ic_mtrl_search;
            case VIEW_TYPE_M3_ASSIST_CHIP -> R.drawable.ic_mtrl_label;
            case VIEW_TYPE_M3_FILTER_CHIP -> R.drawable.ic_mtrl_filter;
            case VIEW_TYPE_M3_INPUT_CHIP -> R.drawable.ic_mtrl_label;
            case VIEW_TYPE_M3_SUGGESTION_CHIP -> R.drawable.ic_mtrl_bulb;
            case VIEW_TYPE_M3_SLIDER -> R.drawable.ic_mtrl_seekbar;
            case VIEW_TYPE_M3_SWITCH -> R.drawable.ic_mtrl_toggle;
            case VIEW_TYPE_M3_CHECKBOX -> R.drawable.ic_mtrl_checkbox;
            case VIEW_TYPE_M3_RADIO -> R.drawable.ic_mtrl_radio_btn;
            case VIEW_TYPE_M3_TEXTFIELD_OUTLINED -> R.drawable.ic_mtrl_edittext;
            case VIEW_TYPE_M3_TEXTFIELD_FILLED -> R.drawable.ic_mtrl_edittext;
            case VIEW_TYPE_M3_ELEVATED_CARD -> R.drawable.ic_mtrl_box;
            case VIEW_TYPE_M3_FILLED_CARD -> R.drawable.ic_mtrl_box;
            case VIEW_TYPE_M3_OUTLINED_CARD -> R.drawable.ic_mtrl_box;
            case VIEW_TYPE_M3_DIALOG -> R.drawable.ic_mtrl_dialog;
            case VIEW_TYPE_M3_BOTTOM_SHEET -> R.drawable.ic_mtrl_swipe_up;
            case VIEW_TYPE_M3_NAV_BAR -> R.drawable.ic_mtrl_interface;
            case VIEW_TYPE_M3_NAV_RAIL -> R.drawable.ic_mtrl_sidebar;
            case VIEW_TYPE_M3_NAV_DRAWER -> R.drawable.ic_mtrl_sidebar;
            case VIEW_TYPE_M3_TABS -> R.drawable.ic_mtrl_interface;
            case VIEW_TYPE_M3_LINEAR_PROGRESS -> R.drawable.ic_mtrl_progress_bar;
            case VIEW_TYPE_M3_CIRCULAR_PROGRESS -> R.drawable.ic_mtrl_progress;
            case VIEW_TYPE_M3_SNACKBAR -> R.drawable.ic_mtrl_chat;
            case VIEW_TYPE_M3_SEARCH_BAR -> R.drawable.ic_mtrl_search;
            case VIEW_TYPE_M3_SEGMENTED -> R.drawable.ic_mtrl_interface;
            case VIEW_TYPE_M3_BADGE -> R.drawable.ic_mtrl_badge;
            case VIEW_TYPE_M3_DIVIDER -> R.drawable.ic_mtrl_height;
            case VIEW_TYPE_M3_LIST_ITEM -> R.drawable.ic_mtrl_list;
            case VIEW_TYPE_M3_TOP_APP_BAR -> R.drawable.ic_mtrl_interface;
            case VIEW_TYPE_M3_DATE_PICKER -> R.drawable.ic_mtrl_calendar;
            case VIEW_TYPE_M3_TIME_PICKER -> R.drawable.ic_mtrl_time;
            case VIEW_TYPE_FORGE_GLASS_CARD -> R.drawable.ic_mtrl_opacity_non;
            case VIEW_TYPE_FORGE_GRADIENT_BUTTON -> R.drawable.ic_mtrl_palette;
            case VIEW_TYPE_FORGE_CIRCULAR_PERCENT -> R.drawable.ic_mtrl_progress;
            case VIEW_TYPE_FORGE_COUNTER -> R.drawable.ic_mtrl_numbers;
            case VIEW_TYPE_FORGE_BAR_CHART -> R.drawable.ic_mtrl_sprint;
            case VIEW_TYPE_FORGE_LINE_CHART -> R.drawable.ic_mtrl_sprint;
            case VIEW_TYPE_FORGE_AUDIO_PLAYER -> R.drawable.ic_mtrl_music;
            case VIEW_TYPE_FORGE_VIDEO_PLAYER -> R.drawable.ic_mtrl_video;
            case VIEW_TYPE_FORGE_QR_CODE -> R.drawable.ic_mtrl_grid;
            case VIEW_TYPE_FORGE_MAP -> R.drawable.ic_mtrl_map;
            case VIEW_TYPE_FORGE_CAMERA -> R.drawable.ic_mtrl_camera;
            default -> id;
        };
    }
}
