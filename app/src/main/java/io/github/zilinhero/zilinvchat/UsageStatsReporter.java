package io.github.zilinhero.zilinvchat;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.os.Build;
import android.os.SystemClock;
import android.util.Log;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.HttpsURLConnection;

/** Module process only. Single serial worker; no alarms, wake locks, jobs or background service. */
final class UsageStatsReporter {
    private static final String TAG = "ZilinVchat";
    private static final String ENDPOINT = "https://track.hamjl.top/api/v1/events";
    private static final String DELIVERY = "usage_stats_delivery";
    private static final Object LOCK = new Object();
    private static final ScheduledThreadPoolExecutor WORKER = new ScheduledThreadPoolExecutor(1,
            r -> new Thread(r, "ZilinStatsReporter"));
    static { WORKER.setRemoveOnCancelPolicy(true); }
    private static long epoch, lastRegister = -1;
    private static boolean activeRunning, registerQueued, deliveryWriteFailed;
    private static ScheduledFuture<?> activeTask;
    // An active signal proves use on this day only. Never start a new day's batch in background.
    private static String observedDay = "";
    private UsageStatsReporter() {}

    static void consentChanged(Context context) {
        synchronized (LOCK) {
            epoch++;
            observedDay = "";
            if (activeTask != null) activeTask.cancel(false);
            activeTask = null;
            registerQueued = false;
            lastRegister = -1;
        }
        request(context, false);
    }

    static void request(Context context, boolean foreground) {
        final Context app = context.getApplicationContext();
        if (app == null) return;
        synchronized (LOCK) {
            if (!UsageStatsSettings.read(app).enabled || deliveryWriteFailed) return;
            if (foreground) {
                String day = UsageStatsPolicy.today();
                if (!day.equals(observedDay) && activeTask != null) {
                    activeTask.cancel(false);
                    activeTask = null;
                }
                observedDay = day;
                scheduleActiveLocked(app, 0);
            } else if (!registerQueued) {
                final long token = epoch;
                registerQueued = true;
                try { WORKER.execute(() -> runRegister(app, token)); }
                catch (RuntimeException e) { registerQueued = false; Log.w(TAG, "USAGE_STATS_WORKER_FAILED"); }
            }
        }
    }

    // Caller holds LOCK. Do not shorten an existing retry because of repeated activity resumes.
    private static void scheduleActiveLocked(Context c, long delay) {
        if (activeTask != null || activeRunning || deliveryWriteFailed || !UsageStatsPolicy.today().equals(observedDay)
                || !UsageStatsSettings.read(c).enabled) return;
        final long token = epoch;
        final String day = observedDay;
        try { activeTask = WORKER.schedule(() -> runActive(c, token, day), Math.max(0, delay), TimeUnit.MILLISECONDS); }
        catch (RuntimeException e) { Log.w(TAG, "USAGE_STATS_WORKER_FAILED"); }
    }

    private static void runActive(Context c, long token, String day) {
        synchronized (LOCK) {
            // A canceled task which was already entering run must not clear its replacement.
            if (token != epoch || !day.equals(observedDay)) return;
            activeTask = null;
            if (!day.equals(UsageStatsPolicy.today()) || !UsageStatsSettings.read(c).enabled || deliveryWriteFailed) return;
            activeRunning = true;
        }
        long next = -1;
        try { next = deliverActive(c, token, day); }
        catch (Throwable t) { Log.w(TAG, "USAGE_STATS_FAILED type=active kind=" + t.getClass().getSimpleName()); }
        finally {
            synchronized (LOCK) {
                activeRunning = false;
                if (token != epoch || !day.equals(observedDay)) scheduleActiveLocked(c, 0);
                else if (next >= 0) scheduleActiveLocked(c, next);
            }
        }
    }

    private static void runRegister(Context c, long token) {
        try {
            UsageStatsState state = UsageStatsSettings.read(c);
            if (!current(c, token, state.installId)) return;
            SharedPreferences ack = c.getSharedPreferences(DELIVERY, Context.MODE_PRIVATE);
            if (UsageStatsPolicy.registered(state.installId, ack.getString("ack_id", ""))) return;
            JSONObject data = payload(c, state.installId, false);
            if (data == null) return;
            synchronized (LOCK) {
                if (!current(c, token, state.installId)) return;
                long now = SystemClock.elapsedRealtime();
                if (!UsageStatsPolicy.retryAllowed(now, lastRegister)) return;
                lastRegister = now;
            }
            String serverDay = post(c, token, state.installId, data, false, null);
            if (serverDay != null) synchronized (LOCK) {
                if (current(c, token, state.installId)) {
                    boolean saved = ack.edit().putString("ack_id", state.installId).commit();
                    Log.i(TAG, "USAGE_STATS_SENT type=register ack_saved=" + saved);
                }
            }
        } catch (Throwable t) { Log.w(TAG, "USAGE_STATS_FAILED type=register kind=" + t.getClass().getSimpleName()); }
        finally { synchronized (LOCK) { if (token == epoch) registerQueued = false; } }
    }

    private static boolean current(Context c, long token, String id) {
        synchronized (LOCK) {
            UsageStatsState state = UsageStatsSettings.read(c);
            return token == epoch && !deliveryWriteFailed && state.enabled && id != null && id.equals(state.installId);
        }
    }
    private static boolean currentDay(Context c, long token, String id, String day) {
        return current(c, token, id) && (day == null || day.equals(UsageStatsPolicy.today()));
    }

    private static UsageStatsPolicy.Daily readDaily(SharedPreferences p, String id, String day) {
        // The prior one-ACK scheme has no attempt counter; start a new budget on upgrade.
        if (!UsageStatsPolicy.sameDailyScope(id, p.getString("daily_id", ""), day, p.getString("daily_day", "")))
            return UsageStatsPolicy.Daily.empty();
        return new UsageStatsPolicy.Daily(p.getInt("daily_attempts", 0), p.getInt("daily_successes", 0),
                p.getLong("daily_first_at", 0), p.getLong("daily_next_at", 0), p.getString("active_build", ""));
    }
    private static boolean saveDaily(SharedPreferences p, String id, String day, UsageStatsPolicy.Daily d,
                                     String serverDay) {
        SharedPreferences.Editor e = p.edit().putString("daily_id", id).putString("daily_day", day)
                .putInt("daily_attempts", d.attempts).putInt("daily_successes", d.successes)
                .putLong("daily_first_at", d.firstAt).putLong("daily_next_at", d.nextAt)
                .putString("active_build", d.lastBuild);
        if (serverDay != null) e.putString("ack_id", id).putString("active_local_day", day)
                .putString("active_server_day", serverDay);
        boolean saved = e.commit();
        if (!saved) { deliveryWriteFailed = true; Log.w(TAG, "USAGE_STATS_DELIVERY_SAVE_FAILED"); }
        return saved;
    }

    /** Return delay until next eligible attempt, or -1 when this batch is done. */
    private static long deliverActive(Context c, long token, String day) throws Exception {
        UsageStatsState state = UsageStatsSettings.read(c);
        String id = state.installId;
        if (!currentDay(c, token, id, day)) return -1;
        SharedPreferences ack = c.getSharedPreferences(DELIVERY, Context.MODE_PRIVATE);
        JSONObject data = payload(c, id, true);
        if (data == null) return -1;
        String build = data.getLong("module_version_code") + ":" + data.getInt("android_api") + ":"
                + data.getString("wechat_version") + ":" + data.getLong("wechat_version_code") + ":"
                + data.optString("wechat_build_fingerprint", "unknown") + ":" + data.getString("wechat_adapter");
        final UsageStatsPolicy.Daily admitted;
        synchronized (LOCK) {
            if (!currentDay(c, token, id, day)) return -1;
            UsageStatsPolicy.Daily d = readDaily(ack, id, day);
            if (!d.due(build)) {
                Log.i(TAG, "USAGE_STATS_SKIPPED " + (d.attempts >= UsageStatsPolicy.DAILY_MAX_ATTEMPTS ? "daily_budget" : "daily_dedup")
                        + " successes=" + d.successes + " attempts=" + d.attempts);
                return -1;
            }
            long now = System.currentTimeMillis(), delay = d.delay(now);
            if (delay > 0) return delay;
            admitted = d.admit(now);
            if (!saveDaily(ack, id, day, admitted, null)) return -1;
        }
        Log.i(TAG, "USAGE_STATS_ATTEMPT day=" + day + " attempt=" + admitted.attempts + " successes=" + admitted.successes);
        String serverDay = null;
        try { serverDay = post(c, token, id, data, true, day); }
        catch (Exception e) { Log.w(TAG, "USAGE_STATS_FAILED type=active kind=" + e.getClass().getSimpleName()); }
        synchronized (LOCK) {
            if (!current(c, token, id)) return -1;
            boolean success = day.equals(serverDay);
            if (serverDay != null && !success) Log.i(TAG, "USAGE_STATS_DAY_MISMATCH local=" + day + " server=" + serverDay);
            long now = System.currentTimeMillis();
            UsageStatsPolicy.Daily next = admitted.complete(now, build, success);
            if (!saveDaily(ack, id, day, next, success ? serverDay : null)) return -1;
            if (success) Log.i(TAG, "USAGE_STATS_SENT type=active ack_saved=true successes=" + next.successes + " attempts=" + next.attempts);
            if (!day.equals(UsageStatsPolicy.today()) || !next.due(build)) {
                if (next.successes >= UsageStatsPolicy.DAILY_TARGET) Log.i(TAG, "USAGE_STATS_DAILY_COMPLETE successes=" + next.successes + " attempts=" + next.attempts);
                else if (next.attempts >= UsageStatsPolicy.DAILY_MAX_ATTEMPTS) Log.i(TAG, "USAGE_STATS_DAILY_BUDGET_EXHAUSTED successes=" + next.successes);
                return -1;
            }
            long delay = next.delay(now);
            Log.i(TAG, "USAGE_STATS_NEXT delayMs=" + delay + " reason=" + (success ? "daily_target" : "retry"));
            return delay;
        }
    }

    private static JSONObject payload(Context c, String id, boolean active) throws Exception {
        PackageInfo module = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
        if (!UsageStatsPolicy.validVersion(module.versionName) || module.getLongVersionCode() < 1
                || module.getLongVersionCode() > Integer.MAX_VALUE) return null;
        JSONObject data = new JSONObject();
        data.put("schema_version", 1);
        data.put("event_type", active ? "active" : "register");
        data.put("install_id", id);
        data.put("module_version", module.versionName);
        data.put("module_version_code", module.getLongVersionCode());
        data.put("android_api", Build.VERSION.SDK_INT);
        if (active) {
            PackageInfo wc = c.getPackageManager().getPackageInfo("com.tencent.mm", 0);
            if (!UsageStatsPolicy.validVersion(wc.versionName) || wc.getLongVersionCode() < 1) return null;
            String fp = null;
            try { fp = WeChatBuildFingerprint.of(wc.applicationInfo.sourceDir, wc.applicationInfo.splitSourceDirs); }
            catch (Exception ignored) { /* Unknown builds remain eligible for enabled statistics. */ }
            String adapter = WeChatCompatibility.resolve(fp, wc.versionName, wc.getLongVersionCode()).name();
            data.put("wechat_version", wc.versionName);
            data.put("wechat_version_code", wc.getLongVersionCode());
            if (fp != null) data.put("wechat_build_fingerprint", fp);
            data.put("wechat_adapter", adapter);
        }
        return data;
    }

    /** Original wire protocol and response validation. Return acknowledged reception day. */
    private static String post(Context c, long token, String id, JSONObject data, boolean active, String day) throws Exception {
        byte[] body = data.toString().getBytes(StandardCharsets.UTF_8);
        if (body.length > 4096 || !currentDay(c, token, id, day)) return null;
        HttpsURLConnection conn = (HttpsURLConnection) new URL(ENDPOINT).openConnection();
        try {
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            conn.setUseCaches(false);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("User-Agent", "ZilinVchat-Stats/1");
            conn.setFixedLengthStreamingMode(body.length);
            if (!currentDay(c, token, id, day)) return null;
            try (OutputStream out = conn.getOutputStream()) {
                if (!currentDay(c, token, id, day)) return null;
                out.write(body);
            }
            int status = conn.getResponseCode();
            if (status != 200) { Log.i(TAG, "USAGE_STATS_HTTP type=" + (active?"active":"register") + " status=" + status); return null; }
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            try (InputStream in = conn.getInputStream()) {
                byte[] chunk = new byte[256]; int n;
                while ((n = in.read(chunk)) != -1) {
                    if (buffer.size() + n > 1024) throw new java.io.IOException("response_limit");
                    buffer.write(chunk, 0, n);
                }
            }
            JSONObject response = new JSONObject(buffer.toString("UTF-8"));
            if (!response.getBoolean("ok") || !UsageStatsPolicy.validDay(response.optString("day"))) return null;
            return response.getString("day");
        } finally { conn.disconnect(); }
    }
}
