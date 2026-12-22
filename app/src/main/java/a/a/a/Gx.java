package a.a.a;

import mod.hilal.saif.components.ComponentsHandler;

public class Gx {
    public String className;
    public String[] classPath;

    public Gx(String classInfo) {
        className = classInfo;
        classPath = null;
        initializeClassPath();
    }

    public String getClassName() {
        return className;
    }

    // keeping this method, because it's used in a.a.a.eC
    public String a() {
        return className;
    }

    public boolean a(Gx gx) {
        return a(gx.className);
    }

    public boolean a(String classInfo) {
        if (classInfo.equals("!") || classInfo.equals(className)) {
            return true;
        } else {
            for (String s : classPath) {
                if (s.equals(classInfo)) return true;
            }
            return false;
        }
    }

    public boolean b() {
        return a("List");
    }

    public boolean b(String classInfo) {
        return className.equals(classInfo);
    }

    public boolean c() {
        return a("Var");
    }

    public boolean d() {
        return a("View");
    }

    private void initializeClassPath() {
        String classInfos = "";
        switch (className) {
            case "boolean":
                classInfos = "Var.boolean";
                break;

            case "double":
                classInfos = "Var.double";
                break;

            case "String":
                classInfos = "Var.String";
                break;

            case "Map":
                classInfos = "Var.Map";
                break;

            case "ListInt":
                classInfos = "List.ListInt";
                break;

            case "ListString":
                classInfos = "List.ListString";
                break;

            case "ListMap":
                classInfos = "List.ListMap";
                break;

            case "List":
                classInfos = "List";
                break;

            case "View":
                break;

            case "TextView":
                classInfos = "View.Clickable.TextView";
                break;

            case "Button":
                classInfos = "View.Clickable.TextView.Button";
                break;

            case "EditText":
                classInfos = "View.Clickable.TextView.EditText";
                break;

            case "ImageView":
                classInfos = "View.Clickable.ImageView";
                break;

            case "CheckBox":
                classInfos = "View.Clickable.TextView.Button.CompoundButton.CheckBox";
                break;

            case "Spinner":
                classInfos = "View.AdapterView.AbsSpinner.Spinner";
                break;

            case "ListView":
                classInfos = "View.AdapterView.AbsListView.ListView";
                break;

            case "WebView":
                classInfos = "View.AbsoluteLayout.WebView";
                break;

            case "Switch":
                classInfos = "View.Clickable.TextView.Button.CompoundButton.Switch";
                break;

            case "SeekBar":
                classInfos = "View.SeekBar";
                break;

            case "CalendarView":
                classInfos = "View.ViewGroup.FrameLayout.CalendarView";
                break;

            case "AdView":
                classInfos = "View.AdView";
                break;

            case "MapView":
                classInfos = "View.MapView";
                break;

            case "FloatingActionButton":
                classInfos = "View.Clickable.FloatingActionButton";
                break;

            case "LinearLayout":
                classInfos = "View.Clickable.ViewGroup.LinearLayout";
                break;

            case "RelativeLayout":
                classInfos = "View.Clickable.ViewGroup.RelativeLayout";
                break;

            case "ScrollView":
                classInfos = "View.ViewGroup.FrameLayout.ScrollView";
                break;

            case "HorizontalScrollView":
                classInfos = "View.ViewGroup.FrameLayout.HorizontalScrollView";
                break;

            case "ProgressBar":
                classInfos = "View.SeekBar.ProgressBar";
                break;

            case "RadioButton":
                classInfos = "View.Clickable.TextView.Button.CompoundButton.RadioButton";
                break;

            case "RatingBar":
                classInfos = "View.Clickable.RatingBar";
                break;

            case "SearchView":
                classInfos = "View.ViewGroup.LinearLayoutCompat.SearchView";
                break;

            case "VideoView":
                classInfos = "View.VideoView";
                break;

            case "AutoCompleteTextView":
                classInfos = "View.Clickable.TextView.EditText.AutoCompleteTextView";
                break;

            case "MultiAutoCompleteTextView":
                classInfos = "View.Clickable.TextView.EditText.MultiAutoCompleteTextView";
                break;

            case "GridView":
                classInfos = "View.ViewGroup.AdapterView.AbsListView.GridView";
                break;

            case "AnalogClock":
                classInfos = "View.Clickable.AnalogClock";
                break;

            case "DigitalClock":
                classInfos = "View.Clickable.DigitalClock";
                break;

            case "DatePicker":
                classInfos = "View.Clickable.DatePicker";
                break;

            case "TimePicker":
                classInfos = "View.Clickable.TimePicker";
                break;

            case "TabLayout":
                classInfos = "View.ViewGroup.FrameLayout.HorizontalScrollView.TabLayout";
                break;

            case "ViewPager":
                classInfos = "View.ViewGroup.ViewPager";
                break;

            case "BottomNavigationView":
                classInfos = "View.ViewGroup.BottomNavigationView";
                break;

            case "BadgeView":
                classInfos = "View.Clickable.FrameLayout.BadgeView";
                break;

            case "PatternLockView":
                classInfos = "View.PatternLockView";
                break;

            case "WaveSideBar":
                classInfos = "View.FrameLayout.RelativeLayout.WaveSideBar";
                break;

            case "SignInButton":
                classInfos = "View.Clickable.Button.SignInButton";
                break;

            case "MaterialButton":
                classInfos = "View.Clickable.TextView.Button";
                break;

            case "CircleImageView":
                classInfos = "View.Clickable.ImageView.CircleImageView";
                break;

            case "CollapsingToolbarLayout":
                classInfos = "View.ViewGroup.FrameLayout.CollapsingToolbarLayout";
                break;

            case "SwipeRefreshLayout":
                classInfos = "View.ViewGroup.SwipeRefreshLayout";
                break;

            case "TextInputLayout":
                classInfos = "View.ViewGroup.TextInputLayout";
                break;

            case "RadioGroup":
                classInfos = "View.ViewGroup.LinearLayout.RadioGroup";
                break;

            case "CardView":
                classInfos = "View.Clickable.ViewGroup.FrameLayout.CardView";
                break;

            case "LottieAnimationView":
                classInfos = "View.Clickable.LottieAnimation";
                break;

            case "YoutubePlayerView":
                classInfos = "View.Clickable.YoutubePlayer";
                break;

            case "OTPView":
                classInfos = "View.Clickable.OTPView";
                break;

            case "RecyclerView":
                classInfos = "View.ViewGroup.RecyclerView";
                break;

            case "TextToSpeech":
                classInfos = "Component.TextToSpeech";
                break;

            case "SpeechToText":
                classInfos = "Component.SpeechToText";
                break;

            case "BluetoothConnect":
                classInfos = "Component.BluetoothConnect";
                break;

            case "LocationManager":
                classInfos = "Component.LocationManager";
                break;

            case "Videos":
                classInfos = "Component.Videos";
                break;

            case "FirebaseCloudMessage":
                classInfos = "Component.FirebaseCloudMessage";
                break;

            case "TimePickerDialog":
                classInfos = "Component.TimePickerDialog";
                break;

            case "Notification":
                classInfos = "Component.Notification";
                break;

            case "ProgressDialog":
                classInfos = "Component.ProgressDialog";
                break;

            case "FirebaseGoogleLogin":
                classInfos = "Component.FirebaseGoogleLogin";
                break;

            case "PopupMenu":
                classInfos = "Component.PopupMenu";
                break;

            case "DatePickerDialog":
                classInfos = "Component.DatePickerDialog";
                break;

            case "FirebasePhoneAuth":
                classInfos = "Component.FirebasePhoneAuth";
                break;

            case "MediaController":
                classInfos = "Component.MediaController";
                break;

            case "Intent":
                classInfos = "Component.Intent";
                break;

            case "SharedPreferences":
                classInfos = "Component.SharedPreferences";
                break;

            case "Calendar":
                classInfos = "Component.Calendar";
                break;

            case "Vibrator":
                classInfos = "Component.Vibrator";
                break;

            case "Timer":
                classInfos = "Component.Timer";
                break;

            case "Dialog":
                classInfos = "Component.Dialog";
                break;

            case "MediaPlayer":
                classInfos = "Component.MediaPlayer";
                break;

            case "SoundPool":
                classInfos = "Component.SoundPool";
                break;

            case "ObjectAnimator":
                classInfos = "Component.ObjectAnimator";
                break;

            case "FirebaseDB":
                classInfos = "Component.FirebaseDB";
                break;

            case "FirebaseAuth":
                classInfos = "Component.FirebaseAuth";
                break;

            case "Gyroscope":
                classInfos = "Component.Gyroscope";
                break;

            case "FirebaseStorage":
                classInfos = "Component.FirebaseStorage";
                break;

            case "Camera":
                classInfos = "Component.Camera";
                break;

            case "FilePicker":
                classInfos = "Component.FilePicker";
                break;

            case "RequestNetwork":
                classInfos = "Component.RequestNetwork";
                break;

            case "M3FilledButton":
                classInfos = "View.Clickable.TextView.Button.M3FilledButton";
                break;

            case "M3TonalButton":
                classInfos = "View.Clickable.TextView.Button.M3TonalButton";
                break;

            case "M3OutlinedButton":
                classInfos = "View.Clickable.TextView.Button.M3OutlinedButton";
                break;

            case "M3TextButton":
                classInfos = "View.Clickable.TextView.Button.M3TextButton";
                break;

            case "M3ElevatedButton":
                classInfos = "View.Clickable.TextView.Button.M3ElevatedButton";
                break;

            case "M3Fab":
                classInfos = "View.Clickable.M3Fab";
                break;

            case "M3ExtendedFab":
                classInfos = "View.Clickable.TextView.Button.M3ExtendedFab";
                break;

            case "M3IconButton":
                classInfos = "View.Clickable.TextView.Button.M3IconButton";
                break;

            case "M3AssistChip":
                classInfos = "View.Clickable.TextView.Button.CompoundButton.M3AssistChip";
                break;

            case "M3FilterChip":
                classInfos = "View.Clickable.TextView.Button.CompoundButton.M3FilterChip";
                break;

            case "M3InputChip":
                classInfos = "View.Clickable.TextView.Button.CompoundButton.M3InputChip";
                break;

            case "M3SuggestionChip":
                classInfos = "View.Clickable.TextView.Button.CompoundButton.M3SuggestionChip";
                break;

            case "M3Slider":
                classInfos = "View.Clickable.M3Slider";
                break;

            case "MaterialSwitch":
                classInfos = "View.Clickable.TextView.Button.CompoundButton.MaterialSwitch";
                break;

            case "MaterialCheckBox":
                classInfos = "View.Clickable.TextView.Button.CompoundButton.MaterialCheckBox";
                break;

            case "MaterialRadioButton":
                classInfos = "View.Clickable.TextView.Button.CompoundButton.MaterialRadioButton";
                break;

            case "M3TextFieldOutlined":
                classInfos = "View.ViewGroup.M3TextFieldOutlined";
                break;

            case "M3TextFieldFilled":
                classInfos = "View.ViewGroup.M3TextFieldFilled";
                break;

            case "M3ElevatedCard":
                classInfos = "View.Clickable.ViewGroup.FrameLayout.M3ElevatedCard";
                break;

            case "M3FilledCard":
                classInfos = "View.Clickable.ViewGroup.FrameLayout.M3FilledCard";
                break;

            case "M3OutlinedCard":
                classInfos = "View.Clickable.ViewGroup.FrameLayout.M3OutlinedCard";
                break;

            case "M3Dialog":
                classInfos = "View.Clickable.ViewGroup.FrameLayout.M3Dialog";
                break;

            case "M3BottomSheet":
                classInfos = "View.Clickable.ViewGroup.FrameLayout.M3BottomSheet";
                break;

            case "M3NavigationBar":
                classInfos = "View.ViewGroup.M3NavigationBar";
                break;

            case "M3NavigationRail":
                classInfos = "View.ViewGroup.M3NavigationRail";
                break;

            case "M3NavigationDrawer":
                classInfos = "View.ViewGroup.M3NavigationDrawer";
                break;

            case "M3Tabs":
                classInfos = "View.ViewGroup.FrameLayout.HorizontalScrollView.M3Tabs";
                break;

            case "M3LinearProgress":
                classInfos = "View.Clickable.M3LinearProgress";
                break;

            case "M3CircularProgress":
                classInfos = "View.Clickable.M3CircularProgress";
                break;

            case "M3Snackbar":
                classInfos = "View.Clickable.ViewGroup.FrameLayout.M3Snackbar";
                break;

            case "M3SearchBar":
                classInfos = "View.ViewGroup.M3SearchBar";
                break;

            case "M3SegmentedButton":
                classInfos = "View.ViewGroup.M3SegmentedButton";
                break;

            case "M3Badge":
                classInfos = "View.Clickable.TextView.M3Badge";
                break;

            case "M3Divider":
                classInfos = "View.M3Divider";
                break;

            case "M3ListItem":
                classInfos = "View.Clickable.ViewGroup.LinearLayout.M3ListItem";
                break;

            case "M3TopAppBar":
                classInfos = "View.ViewGroup.M3TopAppBar";
                break;

            case "M3DatePicker":
                classInfos = "View.Clickable.ViewGroup.FrameLayout.M3DatePicker";
                break;

            case "M3TimePicker":
                classInfos = "View.Clickable.ViewGroup.FrameLayout.M3TimePicker";
                break;

            case "ForgeGlassCard":
                classInfos = "View.Clickable.ViewGroup.FrameLayout.ForgeGlassCard";
                break;

            case "ForgeGradientButton":
                classInfos = "View.Clickable.TextView.Button.ForgeGradientButton";
                break;

            case "ForgeCircularPercent":
                classInfos = "View.Clickable.ForgeCircularPercent";
                break;

            case "ForgeCounter":
                classInfos = "View.Clickable.TextView.ForgeCounter";
                break;

            case "ForgeBarChart":
                classInfos = "View.Clickable.ForgeBarChart";
                break;

            case "ForgeLineChart":
                classInfos = "View.Clickable.ForgeLineChart";
                break;

            case "ForgeAudioPlayer":
                classInfos = "View.Clickable.ViewGroup.LinearLayout.ForgeAudioPlayer";
                break;

            case "ForgeVideoPlayer":
                classInfos = "View.Clickable.ForgeVideoPlayer";
                break;

            case "ForgeQrCode":
                classInfos = "View.Clickable.ForgeQrCode";
                break;

            case "ForgeMapPlaceholder":
                classInfos = "View.ViewGroup.FrameLayout.ForgeMapPlaceholder";
                break;

            case "ForgeCameraPreview":
                classInfos = "View.Clickable.ForgeCameraPreview";
                break;

            default:
                classInfos = ComponentsHandler.c(className);
        }

        classPath = classInfos.split("\\.");
    }
}
