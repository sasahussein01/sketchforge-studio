package pro.sketchware.material3.icons;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Keyword-based categories for the bundled Material icon pack
 * (assets/icons/icon_pack.zip, 2,191 icons x 5 styles). The pack itself has
 * no category metadata, so icons are grouped by name keywords, mirroring the
 * official Material Symbols categories as closely as names allow.
 */
public final class MaterialIconCategories {

    public static final String ALL = "All";

    private static final Map<String, String[]> RULES = new LinkedHashMap<>();

    static {
        RULES.put("Communication", new String[]{
                "chat", "message", "mail", "email", "call", "phone", "forum", "comment",
                "send", "inbox", "contact", "voicemail", "sms", "textsms", "dialer",
                "ring_volume", "perm_phone", "speaker_phone", "tty", "mark_email",
                "alternate_email", "forward_to_inbox", "unsubscribe", "drafts"});
        RULES.put("Maps & Places", new String[]{
                "map", "location", "place", "pin", "navigation", "directions", "route",
                "compass", "explore", "gps", "near_me", "my_location", "restaurant",
                "hotel", "store", "local_", "travel", "flight", "train", "directions_car",
                "directions_bus", "directions_bike", "directions_walk", "subway", "tram",
                "airport", "beach", "park", "museum", "church", "mosque", "synagogue",
                "temple", "castle", "stadium", "warehouse", "factory", "apartment",
                "house", "home", "cottage", "villa", "bedroom", "bathroom", "kitchen",
                "living", "door", "window", "garage", "fence", "deck", "balcony"});
        RULES.put("Image & Camera", new String[]{
                "photo", "image", "camera", "picture", "gallery", "crop", "filter_",
                "brightness", "contrast", "exposure", "flash", "lens", "panorama",
                "burst", "hdr", "iso", "shutter", "timer_10", "timer_3", "switch_camera",
                "add_a_photo", "photo_camera", "collections", "wallpaper", "texture",
                "gradient", "palette", "color_lens", "brush", "draw", "edit_"});
        RULES.put("Media", new String[]{
                "play", "pause", "stop", "skip", "replay", "shuffle", "repeat",
                "volume", "music", "audio", "video", "movie", "mic", "headphone",
                "speaker", "radio", "podcast", "album", "queue_music", "library_music",
                "equalizer", "graphic_eq", "subtitles", "closed_caption", "airplay",
                "cast", "screen_share", "fiber_", "slow_motion", "speed", "fast_forward",
                "fast_rewind", "forward_10", "forward_30", "replay_10", "replay_30"});
        RULES.put("File & Folder", new String[]{
                "folder", "file", "document", "description", "article", "note", "notes",
                "attachment", "attach", "archive", "download", "upload", "save",
                "content_copy", "content_paste", "content_cut", "library_books",
                "menu_book", "book", "receipt", "invoice", "summarize", "snippet",
                "text_snippet", "feed", "newspaper", "assignment", "task", "checklist"});
        RULES.put("Device & Hardware", new String[]{
                "phone_android", "phone_iphone", "tablet", "laptop", "computer",
                "desktop", "monitor", "keyboard", "mouse", "watch", "tv", "router",
                "usb", "sd_card", "sim_card", "battery", "power", "charging", "cable",
                "headset", "earbuds", "smartphone", "devices", "device_", "memory",
                "storage", "print", "scanner", "fax", "gamepad", "joystick", "speaker_"});
        RULES.put("Connectivity", new String[]{
                "wifi", "bluetooth", "signal", "network", "cellular", "data", "sync",
                "cloud", "vpn", "nfc", "cast_connected", "portable_wifi", "airplanemode",
                "satellite", "5g", "4g", "3g", "lte", "mobiledata", "hotspot", "rss",
                "share", "link", "qr_code", "barcode"});
        RULES.put("Social & People", new String[]{
                "person", "people", "group", "face", "account", "profile", "emoji",
                "sentiment", "mood", "thumb", "favorite", "heart", "star", "like",
                "share_", "public", "diversity", "family", "child", "elderly",
                "accessible", "wheelchair", "pregnant", "sports", "fitness", "self_improvement"});
        RULES.put("Shopping & Money", new String[]{
                "shopping", "cart", "bag", "storefront", "sell", "price", "money",
                "payment", "credit_card", "wallet", "account_balance", "attach_money",
                "currency", "euro", "pound", "yen", "rupee", "paid", "receipt_long",
                "redeem", "card_giftcard", "loyalty", "discount", "percent", "savings",
                "trending", "analytics", "bar_chart", "pie_chart", "show_chart"});
        RULES.put("Time & Calendar", new String[]{
                "calendar", "event", "schedule", "clock", "time", "timer", "alarm",
                "watch_later", "history", "today", "date_range", "hourglass", "snooze",
                "access_time", "av_timer", "update", "pending_actions"});
        RULES.put("Weather & Nature", new String[]{
                "wb_sunny", "wb_cloudy", "cloud", "rain", "snow", "thunderstorm",
                "foggy", "wind", "thermostat", "water_drop", "waves", "eco", "leaf",
                "park_", "forest", "grass", "flower", "pets", "bug_report", "cruelty"});
        RULES.put("Security", new String[]{
                "lock", "security", "shield", "key", "password", "fingerprint",
                "verified", "gpp_", "privacy", "vpn_key", "admin_panel", "policy",
                "fact_check", "health_and_safety", "enhanced_encryption", "no_encryption"});
        RULES.put("Editor & Text", new String[]{
                "format_", "text_fields", "title", "font", "spellcheck", "translate",
                "language", "abc", "sort_by_alpha", "wrap_text", "short_text",
                "subject", "align_", "list", "checklist_", "rule", "table", "grid",
                "view_column", "view_module", "dashboard", "splitscreen"});
        RULES.put("Navigation", new String[]{
                "arrow", "chevron", "expand", "menu", "more_", "apps", "grid_view",
                "view_", "first_page", "last_page", "navigate", "back", "forward",
                "undo", "redo", "refresh", "close", "check", "done", "add", "remove",
                "search", "settings", "tune", "filter_list", "sort", "swap", "drag",
                "open_in", "launch", "exit", "login", "logout", "home_"});
        RULES.put("Notification", new String[]{
                "notification", "notifications", "bell", "alert", "warning", "error",
                "info", "help", "report", "announcement", "campaign", "priority",
                "new_releases", "label", "bookmark", "flag", "push_pin"});
    }

    private MaterialIconCategories() {
    }

    public static String[] categories() {
        String[] result = new String[RULES.size() + 2];
        result[0] = ALL;
        int i = 1;
        for (String category : RULES.keySet()) {
            result[i++] = category;
        }
        result[i] = "Other";
        return result;
    }

    public static String categoryOf(String iconName) {
        String name = iconName.toLowerCase();
        for (Map.Entry<String, String[]> rule : RULES.entrySet()) {
            for (String keyword : rule.getValue()) {
                if (name.contains(keyword)) {
                    return rule.getKey();
                }
            }
        }
        return "Other";
    }
}
