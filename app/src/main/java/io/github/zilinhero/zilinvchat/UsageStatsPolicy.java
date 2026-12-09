package io.github.zilinhero.zilinvchat;

import java.time.LocalDate;
import java.time.ZoneOffset;

/** Pure delivery policy. Server reception day is authoritative; client day is a traffic budget. */
final class UsageStatsPolicy {
    // Registration retains its original process-local throttle.
    static final long RETRY_MS = 60_000L;
    // Active retry intervals by cumulative unsuccessful admission within the Beijing day.
    // The final tier also bounds a crash reservation for attempt 12 (no retry after the cap).
    private static final int[] ACTIVE_BACKOFF_MINUTES = {1, 2, 5, 10, 20, 30, 60, 90, 120, 180, 240};
    static long activeRetryMs(int failures) {
        int index = Math.max(1, Math.min(ACTIVE_BACKOFF_MINUTES.length, failures)) - 1;
        return ACTIVE_BACKOFF_MINUTES[index] * 60_000L;
    }
    static final long SECOND_MS = 5_000L, THIRD_MS = 15_000L;
    static final int DAILY_TARGET = 3, DAILY_MAX_ATTEMPTS = 12;
    private UsageStatsPolicy() {}
    static String today() { return LocalDate.now(ZoneOffset.ofHours(8)).toString(); }
    static boolean registered(String id, String ackId) { return id != null && id.equals(ackId); }
    static boolean retryAllowed(long now, long last) { return last < 0 || now - last >= RETRY_MS; }
    static boolean validVersion(String s) { return s != null && s.matches("[0-9][0-9A-Za-z._+\\-]{0,39}"); }
    static boolean validDay(String s) {
        if (s == null || !s.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) return false;
        try { LocalDate.parse(s); return true; } catch (RuntimeException e) { return false; }
    }

    static boolean sameDailyScope(String id, String savedId, String day, String savedDay) {
        return id != null && id.equals(savedId) && validDay(day) && day.equals(savedDay);
    }

    /** Persisted per installation and Beijing day, not per process or per build. */
    static final class Daily {
        final int attempts, successes;
        final long firstAt, nextAt;
        final String lastBuild;
        Daily(int attempts, int successes, long firstAt, long nextAt, String lastBuild) {
            this.attempts = Math.max(0, Math.min(DAILY_MAX_ATTEMPTS, attempts));
            this.successes = Math.max(0, Math.min(this.attempts, successes));
            this.firstAt = this.attempts == 0 ? 0 : Math.max(0, firstAt);
            this.nextAt = this.attempts == 0 ? 0 : Math.max(0, nextAt);
            this.lastBuild = lastBuild == null ? "" : lastBuild;
        }
        static Daily empty() { return new Daily(0, 0, 0, 0, ""); }
        boolean due(String build) {
            return attempts < DAILY_MAX_ATTEMPTS && (successes < DAILY_TARGET || !build.equals(lastBuild));
        }
        long delay(long now) {
            // A backwards wall-clock adjustment must not postpone attempts indefinitely.
            // The persisted daily budget still applies even when this timestamp is stale.
            long delta = nextAt - now;
            // A valid progressive deadline may be several hours away. Only treat
            // a delay beyond the current tier as a backwards clock adjustment.
            return delta > activeRetryMs(attempts - successes) ? 0 : Math.max(0, delta);
        }
        Daily admit(long now) {
            if (attempts >= DAILY_MAX_ATTEMPTS) throw new IllegalStateException("daily_budget");
            // Reserve budget and a crash-safe retry deadline BEFORE opening a connection.
            return new Daily(attempts + 1, successes, attempts == 0 ? now : firstAt,
                    now + activeRetryMs(attempts + 1 - successes), lastBuild);
        }
        Daily complete(long now, String build, boolean success) {
            if (!success) return new Daily(attempts, successes, firstAt,
                    now + activeRetryMs(attempts - successes), lastBuild);
            int count = successes + 1;
            long next = Math.max(now + SECOND_MS, firstAt + (count == 1 ? SECOND_MS : THIRD_MS));
            // After quota, the timestamp still throttles a possible version-change update.
            return new Daily(attempts, count, firstAt, next, build);
        }
    }
}
