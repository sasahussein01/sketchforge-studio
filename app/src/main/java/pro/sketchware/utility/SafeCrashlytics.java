package pro.sketchware.utility;

import com.google.firebase.FirebaseApp;

import pro.sketchware.SketchApplication;
import com.google.firebase.crashlytics.FirebaseCrashlytics;

/** Crashlytics access that never crashes when Firebase is not configured. */
public final class SafeCrashlytics {
    private static final SafeCrashlytics INSTANCE = new SafeCrashlytics();

    private SafeCrashlytics() {
    }

    public static SafeCrashlytics getInstance() {
        return INSTANCE;
    }

    private FirebaseCrashlytics delegate() {
        try {
            if (FirebaseApp.getApps(SketchApplication.getContext()).isEmpty()) {
                return null;
            }
            return FirebaseCrashlytics.getInstance();
        } catch (Throwable ignored) {
            return null;
        }
    }

    public void log(String message) {
        FirebaseCrashlytics d = delegate();
        if (d != null) {
            d.log(message);
        }
    }

    public void recordException(Throwable throwable) {
        FirebaseCrashlytics d = delegate();
        if (d != null) {
            d.recordException(throwable);
        }
    }
}
