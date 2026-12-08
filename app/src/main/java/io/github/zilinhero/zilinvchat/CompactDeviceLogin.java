package io.github.zilinhero.zilinvchat;

import android.app.Activity;
import android.app.Application;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import java.util.Arrays;

/** Exact Play/CN mappings. Layout and login state are independent. */
final class CompactDeviceLogin implements Application.ActivityLifecycleCallbacks,
        ViewTreeObserver.OnGlobalLayoutListener, ViewTreeObserver.OnPreDrawListener,
        View.OnAttachStateChangeListener {
    static final String TAG = "ZilinDeviceLogin";
    private static final int TOOLBAR = 0x7f0a00ce, BAR = 0x7f0a0153, BACK = 0x7f0a0157, TITLE = 0x01020014;
    private final ChatBuildMapping mapping = ChatBuildMapping.current();
    private final Activity activity;
    private final View decor;
    private final int[] xy = new int[2], origin = new int[2];
    private ViewTreeObserver observer;
    private boolean resumed, disposed, hierarchyChanged = true, layoutChanged;
    private int cancelledFrames;
    private View row, inner, wrapper, list;
    private ImageView source, proxy;
    private TextView label;
    private RelativeLayout host;
    private int originalHeight;
    private boolean collapsed;
    private int lastCnMeasuredHeight = -1;
    private Drawable renderedDrawable;
    private ColorFilter renderedFilter;
    private int[] renderedState;
    private int renderedLevel, renderedAlpha, renderedNight, renderedSize;
    private Integer proxyTint;
    private String lastState = "";

    CompactDeviceLogin(Activity a) {
        activity = a;
        decor = a.getWindow().getDecorView();
        a.registerActivityLifecycleCallbacks(this);
        decor.addOnAttachStateChangeListener(this);
    }
    void resume() {
        if (disposed) return;
        resumed = true;
        hierarchyChanged = true;
        bind();
        decor.postInvalidateOnAnimation();
    }
    private void bind() {
        if (observer != null && observer.isAlive()) return;
        if (!decor.isAttachedToWindow()) return;
        observer = decor.getViewTreeObserver();
        if (observer.isAlive()) {
            observer.addOnGlobalLayoutListener(this);
            observer.addOnPreDrawListener(this);
        }
    }
    private void unbind() {
        if (observer != null && observer.isAlive()) {
            observer.removeOnGlobalLayoutListener(this);
            observer.removeOnPreDrawListener(this);
        }
        observer = null;
    }
    private void pause() {
        resumed = false;
        unbind();
        // LauncherUI remains alive behind chat/settings. Do not expand its header on return.
        hideProxy();
        state("paused", " retained=" + collapsed);
    }
    @Override public void onGlobalLayout() { hierarchyChanged = true; }
    @Override public boolean onPreDraw() {
        if (!resumed || disposed || activity.isDestroyed() || !decor.isAttachedToWindow() || decor.getWidth() <= 0) return true;
        layoutChanged = false;
        try { reconcile(); }
        catch (Throwable t) {
            Log.w(TAG, "COMPACT_FAILED kind=" + t.getClass().getSimpleName());
            clearSafely("error");
            cancelledFrames = 0;
            return true;
        }
        // Request one new layout before drawing the old, full-height header. Bound retries
        // so a hostile or conflicting layout can never indefinitely prevent a frame.
        if (layoutChanged && cancelledFrames < 2) {
            cancelledFrames++;
            decor.postInvalidateOnAnimation();
            Log.i(TAG, "PREDRAW_RELAYOUT count=" + cancelledFrames);
            return false;
        }
        cancelledFrames = 0;
        return true;
    }
    @Override public void onViewAttachedToWindow(View v) { if (resumed) { hierarchyChanged = true; bind(); decor.postInvalidateOnAnimation(); } }
    @Override public void onViewDetachedFromWindow(View v) {
        unbind();
        clearSafely("detached");
        list = null;
        hierarchyChanged = true;
    }
    @Override public void onActivityResumed(Activity a) { if (a == activity) resume(); }
    @Override public void onActivityPaused(Activity a) { if (a == activity) pause(); }
    @Override public void onActivityStopped(Activity a) { if (a == activity) pause(); }
    @Override public void onActivityDestroyed(Activity a) {
        if (a != activity || disposed) return;
        disposed = true;
        pause();
        clearSafely("destroyed");
        list = null;
        decor.removeOnAttachStateChangeListener(this);
        activity.unregisterActivityLifecycleCallbacks(this);
    }
    // A detached RecyclerView header can receive a native visibility update without
    // requesting a frame on LauncherUI. The narrowly filtered visibility hook wakes us.
    void onNativeVisibilityChanged(View v) {
        if (disposed || (v != inner && (!mapping.domestic || (v != wrapper && v != source && v != label)))) return;
        hierarchyChanged = true;
        if (resumed) decor.postInvalidateOnAnimation();
        Log.i(TAG, "NATIVE_VISIBILITY value=" + v.getVisibility() + " attached=" + v.isAttachedToWindow());
    }
    static boolean isNativeVisibilityTarget(View v) {
        if (v == null) return false;
        ChatBuildMapping m = ChatBuildMapping.current();
        int id = v.getId();
        return id == m.loginInner || (m.domestic && (id == m.loginWrapper || id == m.loginIcon || id == m.loginText));
    }
    @Override public void onActivityCreated(Activity a, Bundle b) {}
    @Override public void onActivityStarted(Activity a) {}
    @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}

    private int dp(float v) { return Math.round(v * decor.getResources().getDisplayMetrics().density); }
    private static View parent(View v) { return v != null && v.getParent() instanceof View ? (View) v.getParent() : null; }
    private boolean centeredOnScreen(View v) {
        if (v == null || !v.isShown() || v.getWidth() <= 0 || v.getHeight() <= 0) return false;
        decor.getLocationOnScreen(origin);
        v.getLocationOnScreen(xy);
        return Math.abs(xy[0] - origin[0]) <= dp(4) && v.getWidth() >= decor.getWidth() * .9f;
    }
    private RelativeLayout findHost() {
        View toolbar = decor.findViewById(TOOLBAR);
        if (toolbar == null || !"androidx.appcompat.widget.Toolbar".equals(toolbar.getClass().getName()) || !centeredOnScreen(toolbar)) return null;
        View bar = toolbar.findViewById(BAR);
        if (!(bar instanceof RelativeLayout) || parent(bar) != toolbar || !centeredOnScreen(bar)) return null;
        View title = bar.findViewById(TITLE);
        if (!(title instanceof TextView) || !title.isShown()) return null;
        CharSequence value = ((TextView) title).getText();
        if (value == null || !value.toString().trim().matches("(?i)(微信|WeChat)(?:[（(]\\d+[）)])?")) return null;
        View back = bar.findViewById(BACK);
        if (back == null || back.getVisibility() == View.VISIBLE) return null;
        return (RelativeLayout) bar;
    }
    private boolean belongsToDecor(View v) {
        for (int i = 0; v != null && i < 80; i++, v = parent(v)) if (v == decor) return true;
        return false;
    }
    private View findList() {
        if (list != null && list.isAttachedToWindow() && belongsToDecor(list)) return list;
        View main = decor.findViewById(mapping.loginMain);
        if (!(main instanceof ViewGroup) || (mapping.domestic && !"com.tencent.mm.ui.conversation.MainUIView".equals(main.getClass().getName()))) return null;
        ViewGroup group = (ViewGroup) main;
        for (int i = 0; i < group.getChildCount(); i++) {
            View v = group.getChildAt(i);
            if (mapping.loginList.equals(v.getClass().getName()) && (mapping.loginListId == 0 || v.getId() == mapping.loginListId)) return v;
        }
        return null;
    }
    private boolean validStructure() {
        return row != null && inner != null && wrapper != null && source != null && label != null
                && parent(label) == inner && parent(source) == inner && parent(inner) == wrapper
                && parent(wrapper) == row && (parent(row) == list || (parent(row) == null && !row.isAttachedToWindow()))
                && row.hasOnClickListeners() && row.isClickable() && row.isEnabled();
    }
    private void discoverNative() {
        if (list == null) return;
        View text = list.findViewById(mapping.loginText);
        if (!(text instanceof TextView)) return; // absence may be ordinary header recycling
        View panel = parent(text), outer = parent(panel), candidate = parent(outer);
        if (!(panel instanceof LinearLayout) || panel.getId() != mapping.loginInner || !(outer instanceof LinearLayout)
                || outer.getId() != mapping.loginWrapper || !(candidate instanceof LinearLayout) || parent(candidate) != list
                || !candidate.hasOnClickListeners() || !candidate.isClickable() || !candidate.isEnabled()) return;
        View image = panel.findViewById(mapping.loginIcon);
        if (!(image instanceof ImageView) || parent(image) != panel) return;
        if (mapping.domestic && (!"com.tencent.mm.ui.widget.imageview.WeImageView".equals(image.getClass().getName())
                || !"device_login".equals(DeviceLoginLabels.role(((TextView)text).getText())))) return;
        if (row != candidate || inner != panel || wrapper != outer || source != image || label != text) {
            restoreRow();
            row = candidate; inner = panel; wrapper = outer; source = (ImageView) image; label = (TextView) text;
            Log.i(TAG, "NATIVE_MATCH row=clickable icon=0x" + Integer.toHexString(mapping.loginIcon) + " label=0x" + Integer.toHexString(mapping.loginText) + " attached=" + row.isAttachedToWindow());
        }
    }
    private boolean nativeActive() {
        // isShown() is false for a detached header even if the actual login is still active.
        // Phase 1 confirmed logout sets INNER itself to GONE. Check local visibility only.
        return validStructure() && row.getVisibility() == View.VISIBLE && wrapper.getVisibility() == View.VISIBLE
                && inner.getVisibility() == View.VISIBLE && source.getVisibility() == View.VISIBLE
                && label.getVisibility() == View.VISIBLE && source.getDrawable() != null
                && "device_login".equals(DeviceLoginLabels.role(label.getText()));
    }
    // AbsListView may measure a child whose LayoutParams.height is zero with an
    // UNSPECIFIED spec. Only the already verified, owned native header can receive
    // an EXACTLY-zero override. Never alter the visibility of its login panel.
    boolean ownsCnZeroMeasure(View candidate) {
        if (!mapping.domestic || disposed || !collapsed || candidate != row
                || candidate.getClass() != LinearLayout.class) return false;
        ViewGroup.LayoutParams p = candidate.getLayoutParams();
        return p != null && p.height == 0 && nativeActive();
    }
    void reportCnMeasure(View candidate, int incomingHeightSpec) {
        int h = candidate.getMeasuredHeight();
        if (h == lastCnMeasuredHeight) return;
        lastCnMeasuredHeight = h;
        Log.i(TAG, "CN_BANNER_MEASURE incomingMode=" + View.MeasureSpec.getMode(incomingHeightSpec)
                + " incomingSize=" + View.MeasureSpec.getSize(incomingHeightSpec)
                + " requestedHeight=0 measuredHeight=" + h);
    }
    private void reconcile() {
        View currentList = findList();
        if (currentList != list) {
            clear("list_replaced");
            list = currentList;
            hierarchyChanged = true;
        }
        if (hierarchyChanged || !validStructure()) discoverNative();
        hierarchyChanged = false;
        if (row != null && !validStructure()) { clear("native_invalid"); return; }
        boolean active = nativeActive();
        if (!active) {
            restoreRow();
            hideProxy();
            state("native_inactive", " panelVisibility=" + (inner == null ? -1 : inner.getVisibility()));
            return;
        }
        RelativeLayout target = findHost();
        if (target == null || !centeredOnScreen(list)) {
            hideProxy();
            // Keep our zero-height override while away. Re-entry must not flash the header.
            state("not_home", " retained=" + collapsed);
            return;
        }
        if (host != target || proxy == null || proxy.getParent() != target) {
            removeProxy();
            host = target;
            proxy = new ImageView(activity);
            proxy.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            proxy.setPadding(dp(12), 0, dp(12), 0);
            proxy.setClickable(true);
            proxy.setFocusable(true);
            proxy.setOnClickListener(v -> {
                try {
                    if (resumed && findHost() == host && centeredOnScreen(list) && nativeActive()) {
                        boolean attached = row.isAttachedToWindow();
                        boolean handled = row.performClick();
                        Log.i(TAG, "NATIVE_CLICK handled=" + handled + " attached=" + attached);
                    } else hideProxy();
                } catch (Throwable t) { Log.w(TAG, "NATIVE_CLICK_FAILED kind=" + t.getClass().getSimpleName()); clearSafely("click_error"); }
            });
            RelativeLayout.LayoutParams p = new RelativeLayout.LayoutParams(dp(48), ViewGroup.LayoutParams.MATCH_PARENT);
            p.addRule(RelativeLayout.ALIGN_PARENT_LEFT);
            p.addRule(RelativeLayout.CENTER_VERTICAL);
            p.leftMargin = dp(16);
            proxy.setVisibility(View.INVISIBLE);
            target.addView(proxy, p);
            layoutChanged = true;
        }
        refreshIcon();
        refreshProxyTint();
        if (proxy.getDrawable() == null) { clear("drawable_unavailable"); return; }
        CharSequence desc = label.getText();
        if (!android.text.TextUtils.equals(proxy.getContentDescription(), desc)) proxy.setContentDescription(desc);
        if (proxy.getVisibility() != View.VISIBLE) proxy.setVisibility(View.VISIBLE);
        ViewGroup.LayoutParams p = row.getLayoutParams();
        if (p == null) { clear("row_params_missing"); return; }
        if (p.height != 0) {
            originalHeight = p.height;
            p.height = 0;
            collapsed = true;
            row.setLayoutParams(p);
            if (mapping.domestic) {
                // Invalidate the previous full-height measurement, including the
                // ListView's cached child measurement on the next layout.
                row.forceLayout();
                row.requestLayout();
                if (list != null && list.isAttachedToWindow()) list.requestLayout();
            }
            if (row.isAttachedToWindow()) layoutChanged = true;
            Log.i(TAG, "COMPACT_APPLIED originalHeight=" + originalHeight + " requestedHeight=0");
        }
        state(!row.isAttachedToWindow() ? "compact_cached" : row.getHeight() == 0 ? "compact_zero" : "compact_pending",
                " rowHeight=" + row.getHeight() + " attached=" + row.isAttachedToWindow());
    }
    private void hideProxy() {
        if (proxy != null && proxy.getVisibility() != View.INVISIBLE) proxy.setVisibility(View.INVISIBLE);
    }
    private void refreshIcon() {
        Drawable d = source.getDrawable();
        if (d == null) return;
        int size = dp(24), night = decor.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        ColorFilter filter = d.getColorFilter();
        int[] state = d.getState();
        if (renderedDrawable == d && renderedFilter == filter && renderedLevel == d.getLevel()
                && renderedAlpha == d.getAlpha() && renderedNight == night && renderedSize == size
                && Arrays.equals(renderedState, state) && proxy.getDrawable() != null) return;
        // Render the actual native drawable, including its current tint/filter. Do not move its View
        // or assign its Drawable to another ImageView (that would steal its callback).
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        bitmap.setDensity(decor.getResources().getDisplayMetrics().densityDpi);
        Rect old = new Rect(d.getBounds());
        try {
            d.setBounds(0, 0, size, size);
            d.draw(new Canvas(bitmap));
        } finally { d.setBounds(old); }
        proxy.setImageBitmap(bitmap);
        renderedDrawable = d; renderedFilter = filter; renderedState = state == null ? null : state.clone();
        renderedLevel = d.getLevel(); renderedAlpha = d.getAlpha(); renderedNight = night; renderedSize = size;
    }
    // The banner drawable can remain dark even when WeChat's toolbar is in night mode.
    // Match the actual native toolbar title, not the system theme: WeChat may override it.
    // SRC_IN preserves the rendered glyph alpha/shape and affects only our proxy ImageView.
    private void refreshProxyTint() {
        if (proxy == null || host == null) return;
        View title = host.findViewById(TITLE);
        if (!(title instanceof TextView)) return;
        int color = ((TextView) title).getCurrentTextColor();
        if (proxyTint != null && proxyTint.intValue() == color) return;
        proxy.setColorFilter(color, PorterDuff.Mode.SRC_IN);
        proxyTint = color;
        Log.i(TAG, "COMPACT_ICON_TINT source=toolbar_title color=0x" + Integer.toHexString(color));
    }
    private void removeProxy() {
        if (proxy != null) {
            proxy.setOnClickListener(null);
            if (proxy.getParent() instanceof ViewGroup) ((ViewGroup) proxy.getParent()).removeView(proxy);
        }
        proxy = null; host = null; renderedDrawable = null; renderedState = null; renderedFilter = null; proxyTint = null;
    }
    private void restoreRow() {
        if (collapsed && row != null) {
            ViewGroup.LayoutParams p = row.getLayoutParams();
            if (p != null && p.height == 0) {
                p.height = originalHeight;
                row.setLayoutParams(p);
                if (mapping.domestic) {
                    row.forceLayout();
                    row.requestLayout();
                    if (list != null && list.isAttachedToWindow()) list.requestLayout();
                }
            }
        }
        collapsed = false;
        lastCnMeasuredHeight = -1;
    }
    private void clear(String reason) {
        boolean had = row != null || proxy != null;
        restoreRow();
        row = null; inner = null; wrapper = null; source = null; label = null;
        removeProxy();
        hierarchyChanged = true;
        if (had) state(reason, " restored=true");
    }
    private void clearSafely(String reason) {
        try { clear(reason); }
        catch (Throwable t) { Log.w(TAG, "COMPACT_RESTORE_FAILED kind=" + t.getClass().getSimpleName()); }
    }
    private void state(String value, String extra) {
        if (value.equals(lastState)) return;
        lastState = value;
        Log.i(TAG, "COMPACT_STATE state=" + value + extra);
    }
}
