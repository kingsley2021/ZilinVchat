package io.github.zilinhero.zilinvchat;

import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.Log;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/** WeChat main process: only local, payload-free signals while an Activity is resumed. */
final class UsageStatsForeground {
    private static final long CHECK_MS = 60_000L;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    // Accessed only on main thread. Weak keys do not retain destroyed activities.
    private static final WeakHashMap<Activity, Boolean> RESUMED = new WeakHashMap<>();
    private static final AtomicBoolean busy = new AtomicBoolean();
    private static long lastSignal = -1;
    private static final Runnable CHECK = UsageStatsForeground::check;
    private UsageStatsForeground() {}

    static void resumed(Activity activity) {
        if (Looper.myLooper() != Looper.getMainLooper()) return;
        if (activity.isFinishing() || activity.isDestroyed()) return;
        RESUMED.put(activity, Boolean.TRUE);
        signal(activity.getApplicationContext());
        MAIN.removeCallbacks(CHECK);
        MAIN.postDelayed(CHECK, CHECK_MS);
    }

    static void paused(Activity activity) {
        if (Looper.myLooper() != Looper.getMainLooper()) return;
        RESUMED.remove(activity);
        if (RESUMED.isEmpty()) MAIN.removeCallbacks(CHECK);
    }

    private static void check() {
        try {
            RESUMED.keySet().removeIf(a -> a == null || a.isFinishing() || a.isDestroyed());
            // No new day can start from a locked screen or background-only message delivery.
            for (Activity activity : RESUMED.keySet()) {
                if (activity == null) continue;
                PowerManager pm = activity.getSystemService(PowerManager.class);
                if (pm != null && pm.isInteractive()) signal(activity.getApplicationContext());
                break;
            }
        } catch (Throwable t) {
            Log.w("ZilinVchat", "USAGE_STATS_FOREGROUND_CHECK_FAILED kind=" + t.getClass().getSimpleName());
        } finally {
            // Also recovers a killed module process during an uninterrupted foreground session.
            if (!RESUMED.isEmpty()) MAIN.postDelayed(CHECK, CHECK_MS);
        }
    }

    private static void signal(Context app) {
        if (app == null) return;
        long now = SystemClock.elapsedRealtime();
        if (lastSignal >= 0 && now - lastSignal < 1000) return;
        if (!busy.compareAndSet(false, true)) return;
        lastSignal = now;
        try {
            new Thread(() -> {
                try {
                    app.getContentResolver().call(android.net.Uri.parse("content://io.github.zilinhero.zilinvchat.usage_stats"), "foreground", null, null);
                } catch (Throwable t) {
                    Log.w("ZilinVchat", "USAGE_STATS_SIGNAL_FAILED kind=" + t.getClass().getSimpleName());
                } finally { busy.set(false); }
            }, "ZilinStatsSignal").start();
        } catch (Throwable t) { busy.set(false); }
    }
}
