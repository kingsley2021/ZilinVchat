package io.github.zilinhero.zilinvchat;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.widget.TextView;
import android.widget.ImageView;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;

/** Phase 1: read-only structural probe. No text payload, click, or layout mutation. */
final class DeviceLoginProbe implements Application.ActivityLifecycleCallbacks,
        ViewTreeObserver.OnGlobalLayoutListener, View.OnAttachStateChangeListener {
    static final String TAG = "ZilinDeviceLogin";
    private static final int MAX_SCAN = 1600, MAX_DUMP = 110;
    private final Activity activity;
    private final View decor;
    private final WeChatCompatibility.Adapter adapter;
    private final ChatListCompatibility mapping;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private ViewTreeObserver observer;
    private boolean resumed, disposed, scheduled;
    private long lastScan;
    private String lastSignature;
    private int remaining, dumpRemaining;
    private final int[] origin = new int[2];
    private final int[] position = new int[2];
    private final Runnable task = () -> { scheduled = false; scanSafely(); };
    private final Runnable settle = this::schedule;

    DeviceLoginProbe(Activity activity, WeChatCompatibility.Adapter adapter) {
        this.activity = activity;
        this.adapter = adapter;
        mapping = ChatListCompatibility.forAdapter(adapter);
        decor = activity.getWindow().getDecorView();
        activity.registerActivityLifecycleCallbacks(this);
        decor.addOnAttachStateChangeListener(this);
    }
    void resume() {
        if (disposed) return;
        resumed = true;
        bind();
        schedule();
        handler.removeCallbacks(settle);
        handler.postDelayed(settle, 450);
        handler.postDelayed(settle, 1500);
        handler.postDelayed(settle, 3500);
    }
    private void bind() {
        if (observer != null && observer.isAlive()) return;
        if (!decor.isAttachedToWindow()) return;
        observer = decor.getViewTreeObserver();
        if (observer.isAlive()) observer.addOnGlobalLayoutListener(this);
    }
    private void unbind() {
        if (observer != null && observer.isAlive()) observer.removeOnGlobalLayoutListener(this);
        observer = null;
    }
    private void pause() {
        resumed = false;
        unbind();
        handler.removeCallbacks(task);
        handler.removeCallbacks(settle);
        scheduled = false;
    }
    private void schedule() {
        if (!resumed || disposed || scheduled || !decor.isAttachedToWindow()) return;
        scheduled = true;
        handler.postDelayed(task, Math.max(0L, 300L - (SystemClock.uptimeMillis() - lastScan)));
    }
    @Override public void onGlobalLayout() { schedule(); }
    @Override public void onViewAttachedToWindow(View v) { if (resumed) { bind(); schedule(); } }
    @Override public void onViewDetachedFromWindow(View v) { unbind(); handler.removeCallbacks(task); scheduled = false; }
    @Override public void onActivityResumed(Activity a) { if (a == activity) resume(); }
    @Override public void onActivityPaused(Activity a) { if (a == activity) pause(); }
    @Override public void onActivityStopped(Activity a) { if (a == activity) pause(); }
    @Override public void onActivityDestroyed(Activity a) {
        if (a != activity) return;
        dispose();
    }
    void dispose() {
        if (disposed) return;
        disposed = true;
        pause();
        decor.removeOnAttachStateChangeListener(this);
        activity.unregisterActivityLifecycleCallbacks(this);
    }
    @Override public void onActivityCreated(Activity a, Bundle b) {}
    @Override public void onActivityStarted(Activity a) {}
    @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}

    private void scanSafely() {
        if (!resumed || disposed || activity.isDestroyed() || !decor.isAttachedToWindow() || decor.getWidth() <= 0) return;
        lastScan = SystemClock.uptimeMillis();
        try { scan(); }
        catch (Throwable t) { Log.w(TAG, "PROBE_SCAN_FAILED kind=" + t.getClass().getSimpleName()); }
    }
    private int dp(float value) { return Math.round(value * decor.getResources().getDisplayMetrics().density); }
    private String role(View v) {
        CharSequence text = v instanceof TextView ? ((TextView) v).getText() : null;
        if (text == null && "com.tencent.mm.ui.base.NoMeasuredTextView".equals(v.getClass().getName())) {
            try { Object result = v.getClass().getMethod("getText").invoke(v); if (result instanceof CharSequence) text = (CharSequence) result; }
            catch (Throwable ignored) {}
        }
        String r = DeviceLoginLabels.role(text);
        return "none".equals(r) ? DeviceLoginLabels.role(v.getContentDescription()) : r;
    }
    private boolean conversationRow(View v) {
        return (mapping != null && v.getId() == mapping.row)
                || v.getClass().getName().contains("ConversationFolderItemView");
    }
    private boolean listHost(View v) {
        return (mapping != null && v.getId() == mapping.list)
                || v.getClass().getName().contains("ConversationListView");
    }
    private boolean visible(View v) {
        return v.isShown() && v.getAlpha() > 0.01f && v.getWidth() > 0 && v.getHeight() > 0;
    }
    private int top(View v) { v.getLocationOnScreen(position); return position[1] - origin[1]; }
    private boolean topArea(View v) { return top(v) < dp(240) && top(v) + v.getHeight() > 0; }
    private void find(View v, int depth, List<View> labels, List<View> titles, List<View> lists) {
        if (depth > 60 || --remaining < 0 || !visible(v) || conversationRow(v)) return;
        if (listHost(v)) lists.add(v);
        if (!topArea(v)) return;
        String r = role(v);
        if ("device_login".equals(r)) labels.add(v);
        if ("title".equals(r) || "search".equals(r) || "more".equals(r)) titles.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) v;
            for (int i = 0; i < group.getChildCount() && remaining > 0; i++) find(group.getChildAt(i), depth + 1, labels, titles, lists);
        }
    }
    private String rect(View v) {
        v.getLocationOnScreen(position);
        return (position[0]-origin[0]) + "," + (position[1]-origin[1]) + "," + v.getWidth() + "," + v.getHeight();
    }
    private String id(View v) { return "0x" + Integer.toHexString(v.getId()); }
    private String identity(View v) { return v.getClass().getName() + ":" + id(v); }
    private String describe(View v) {
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        return identity(v) + " bounds=" + rect(v) + " vis=" + v.getVisibility() + " shown=" + v.isShown()
                + " clickable=" + v.isClickable() + " listener=" + v.hasOnClickListeners() + " enabled=" + v.isEnabled()
                + " role=" + role(v) + " image=" + (v instanceof ImageView)
                + " drawable=" + (v instanceof ImageView && ((ImageView) v).getDrawable() != null)
                + " lp=" + (lp == null ? "null" : lp.getClass().getSimpleName()+":"+lp.width+","+lp.height)
                + " minH=" + v.getMinimumHeight() + " pad=" + v.getPaddingLeft()+","+v.getPaddingTop()+","+v.getPaddingRight()+","+v.getPaddingBottom();
    }
    private View parent(View v) { ViewParent p = v.getParent(); return p instanceof View ? (View) p : null; }
    private void scan() {
        decor.getLocationOnScreen(origin);
        remaining = MAX_SCAN;
        List<View> labels = new ArrayList<>(), titles = new ArrayList<>(), lists = new ArrayList<>();
        find(decor, 0, labels, titles, lists);
        StringBuilder signature = new StringBuilder().append(!lists.isEmpty()).append(':').append(labels.size());
        for (View v : labels) signature.append(':').append(identity(v)).append(':').append(rect(v));
        // Log only structural state changes, not every layout/scroll frame.
        String next = signature.toString();
        if (next.equals(lastSignature)) return;
        lastSignature = next;
        Log.i(TAG, "PROBE_STATE adapter=" + adapter.name() + " root=" + decor.getWidth()+","+decor.getHeight()
                + " density="+decor.getResources().getDisplayMetrics().density+" list="+lists.size()+" device_labels="+labels.size()+" toolbar_roles="+titles.size()+" budget_left="+remaining);
        for (View v : lists) Log.i(TAG, "LIST " + describe(v));
        for (View v : titles) logAncestors("TOOLBAR", v, 5);
        for (View v : labels) logAncestors("DEVICE", v, 8);
        // Top region only, skip chat rows; include sibling icon/container and hidden views.
        dumpRemaining = MAX_DUMP;
        dump(decor, 0, new IdentityHashMap<>());
        Log.i(TAG, "PROBE_END adapter="+adapter.name()+" dump_left="+dumpRemaining);
    }
    private void logAncestors(String type, View v, int max) {
        for (int i = 0; i < max && v != null; i++, v = parent(v)) Log.i(TAG, type + " ancestor="+i+" " + describe(v));
    }
    private void dump(View v, int depth, IdentityHashMap<View, Boolean> seen) {
        if (depth > 50 || dumpRemaining <= 0 || seen.put(v, Boolean.TRUE) != null || conversationRow(v)) return;
        if (v.getWidth() > 0 && v.getHeight() > 0 && !topArea(v)) return;
        if (depth > 0 && !v.isShown() && v.getWidth() == 0) return;
        dumpRemaining--;
        Log.i(TAG, "TOP depth="+depth+" "+describe(v));
        if (v instanceof ViewGroup && (v.isShown() || depth == 0)) {
            ViewGroup group=(ViewGroup)v;
            for (int i=0; i<group.getChildCount() && dumpRemaining>0; i++) dump(group.getChildAt(i), depth+1, seen);
        }
    }
}
