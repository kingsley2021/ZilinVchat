package io.github.zilinhero.zilinvchat;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.Button;
import android.widget.TextView;
import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

/** Exact PLAY_8080, verified original action in LauncherUI or chat gallery. */
final class AutoOriginalImage {
    static final String KEY="auto_view_original_image", TAG="ZilinOriginal";
    static final String LAUNCHER="com.tencent.mm.ui.LauncherUI";


    private static final String PAGER_CLASS="com.tencent.mm.ui.base.MMViewPager";
    static final String GALLERY="com.tencent.mm.ui.chatting.gallery.ImageGalleryUI";
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private static Session active;
    private static WeakReference<Activity> foreground=new WeakReference<>(null);
    private static int lifecycleLogs, manualLogs;
    private static android.app.Application registeredApp;
    static void observeResume(Activity a,String source){
        if(a==null||!"com.tencent.mm".equals(a.getPackageName()))return;
        if(foreground.get()!=a){
            foreground=new WeakReference<>(a);
            if(lifecycleLogs++<60)Log.i(TAG,"ORIGINAL_VIEW_ACTIVITY class="+a.getClass().getName()+" source="+source+" target="+target(a));
        }
        if(registeredApp==null){
            try{
                android.app.Application app=a.getApplication();
                if(app!=null){
                    app.registerActivityLifecycleCallbacks(new android.app.Application.ActivityLifecycleCallbacks(){
                        public void onActivityCreated(Activity a,android.os.Bundle b){}
                        public void onActivityStarted(Activity a){}
                        public void onActivityResumed(Activity a){observeResume(a,"application");}
                        public void onActivityPaused(Activity a){pause(a);}
                        public void onActivityStopped(Activity a){pause(a);}
                        public void onActivitySaveInstanceState(Activity a,android.os.Bundle b){}
                        public void onActivityDestroyed(Activity a){pause(a);}
                    });
                    registeredApp=app;
                    Log.i(TAG,"ORIGINAL_VIEW_LIFECYCLE_CALLBACK_OK");
                }
            }catch(Throwable t){Log.w(TAG,"ORIGINAL_VIEW_LIFECYCLE_CALLBACK_FAILED kind="+t.getClass().getSimpleName());}
        }
        if(target(a))resume(a);else if(active!=null){active.stop();active=null;}
    }
    // Read-only evidence for a manually invoked explicit original-image action.
    static void observeManualClick(View v){
        if(v==null||!visible(v))return;
        Activity a=foreground.get();if(a==null||a.isDestroyed()||a.isFinishing())return;
        View root=a.getWindow()==null?null:a.getWindow().getDecorView();
        if(root==null||v.getRootView()!=root||!root.hasWindowFocus())return;
        String n=a.getClass().getName();
        if(n.equals("com.tencent.mm.plugin.gallery.ui.AlbumPreviewUI")||n.equals("com.tencent.mm.plugin.gallery.ui.ImagePreviewUI"))return;
        float d=v.getResources().getDisplayMetrics().density;
        if(v.getHeight()>120*d||v.getWidth()>420*d)return;
        boolean cnNative=ChatBuildMapping.current().domestic&&verifiedStructure(v)
                &&active!=null&&active.activity.get()==a&&active.findPager(root)!=null;
        if(!cnNative&&!containsLabel(v,new int[]{24}))return;
        if(active!=null&&active.activity.get()==a&&(cnNative||verified(v))&&!active.autoClicking){
            active.manual(v);
        }
        if(manualLogs++<20)Log.i(TAG,"ORIGINAL_VIEW_EXPLICIT_ACTION screen="+n+" class="+v.getClass().getName()+" id=0x"+Integer.toHexString(v.getId()));
    }
    private static boolean containsLabel(View v,int[] budget){
        if(v==null||--budget[0]<0||!visible(v))return false;
        if(AutoOriginalRules.matches(v.getContentDescription())||v instanceof TextView&&AutoOriginalRules.matches(((TextView)v).getText()))return true;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount()&&budget[0]>0;i++)if(containsLabel(g.getChildAt(i),budget))return true;}
        return false;
    }
    private AutoOriginalImage(){}
    static boolean enabled(SharedPreferences p){return p!=null&&p.getBoolean(KEY,false);}
    static boolean target(Object a){return a instanceof Activity && AutoOriginalRules.host(a.getClass().getName());}
    static void resume(Activity a){
        if(!target(a)||a.isFinishing()||a.isDestroyed())return;
        if(active!=null&&active.activity.get()==a&&!active.stopped)return;
        if(active!=null)active.stop();
        active=new Session(a); active.schedule(0);
        Log.i(TAG,"ORIGINAL_VIEW_HOST_ATTACHED screen="+a.getClass().getName());
    }
    static void pause(Activity a){if(active!=null&&active.activity.get()==a){active.stop();active=null;}if(foreground.get()==a)foreground=new WeakReference<>(null);}
    static void touch(Activity a,MotionEvent e){
        Session s=active;if(s==null||s.activity.get()!=a||e==null)return;
        s.touch(a,e,a.getResources().getDisplayMetrics().density);
    }
    // Some embedded gallery gestures stay inside the view hierarchy. Observe
    // only the active preview's decor, selected pager or button ancestor.
    static void viewTouch(ViewGroup v,MotionEvent e){
        Session s=active;if(s==null||!s.viewerOpen||e==null)return;
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_MOVE||action==MotionEvent.ACTION_POINTER_UP)return;
        if(s.gestureDown==e.getDownTime()&&s.touchSource.get()!=v)return;
        View root=s.watchedRoot.get(), button=s.lastButton.get();
        if(root==null||v.getRootView()!=root)return;
        if(v!=root&&v!=s.lastPager.get()&&!ancestor(v,button))return;
        s.touch(v,e,v.getResources().getDisplayMetrics().density);
    }
    static void buttonVisibility(View v){
        Session s=active;
        if(s==null||!s.viewerOpen||v==null||v.getId()!=ChatBuildMapping.current().original||v.getRootView()!=s.watchedRoot.get())return;
        if(v==s.attemptedButton.get()&&v.getVisibility()!=View.VISIBLE){
            if(!s.absenceObserved&&s.clickLogs<30)Log.i(TAG,"ORIGINAL_VIEW_ACTION_HIDDEN");
            s.absenceObserved=true;
        }
        s.schedule(220L);
    }
    private static boolean ancestor(View possible,View child){
        for(int i=0;child!=null&&i<32;i++){
            if(child==possible)return true;
            child=child.getParent() instanceof View?(View)child.getParent():null;
        }
        return false;
    }
    private static boolean visible(View v){
        if(v==null||!v.isShown()||v.getAlpha()<=0.01f||v.getWidth()<=0||v.getHeight()<=0)return false;
        Rect r=new Rect();return v.getGlobalVisibleRect(r)&&!r.isEmpty();
    }
    private static boolean verifiedStructure(View v){
        if(!(v instanceof Button)||v.getId()!=ChatBuildMapping.current().original||!visible(v)||!v.isEnabled()||!v.isClickable()||!v.hasOnClickListeners())return false;
        if(ChatBuildMapping.current().domestic){
            View parent=v;boolean wrapper=false;
            for(int i=0;i<6&&parent!=null;i++){
                if(parent.getId()==0x7f0a17ce&&"com.tencent.mm.ui.chatting.gallery.view.OperationLayerWrapper".equals(parent.getClass().getName())){wrapper=true;break;}
                parent=parent.getParent() instanceof View?(View)parent.getParent():null;
            }
            if(!wrapper)return false;
        }
        float d=v.getResources().getDisplayMetrics().density;
        return v.getHeight()<=120*d&&v.getWidth()<=420*d;
    }
    private static boolean verified(View v){
        if(!verifiedStructure(v))return false;
        boolean domestic=ChatBuildMapping.current().domestic;
        return AutoOriginalRules.matches(((Button)v).getText(),domestic)||AutoOriginalRules.matches(v.getContentDescription(),domestic);
    }
    private static boolean exactPager(View v,View root){
        return v instanceof ViewGroup&&v.getId()==ChatBuildMapping.current().pager&&PAGER_CLASS.equals(v.getClass().getName())
                &&v.getRootView()==root&&visible(v)&&page(v)!=null;
    }
    // Never let findViewById's first (possibly hidden/recycled) button mask the
    // active page's actual button. Scan only while a verified gallery is visible.
    private static final class Scan {
        View button; int budget=1800,actions,visibleIds,otherLabels; boolean exhausted; String detail="";
        void visit(View v){
            if(v==null)return;
            if(--budget<0){exhausted=true;return;}
            if(!visible(v))return;
            if(v.getId()==ChatBuildMapping.current().original){
                visibleIds++;
                if(verified(v)){actions++;button=v;}
                if(ChatBuildMapping.current().domestic&&v instanceof Button&&detail.isEmpty()){
                    CharSequence text=((Button)v).getText();
                    detail=" enabled="+v.isEnabled()+" clickable="+v.isClickable()+" listener="+v.hasOnClickListeners()
                            +" textMatch="+AutoOriginalRules.matchesDomestic(text)+" descMatch="+AutoOriginalRules.matchesDomestic(v.getContentDescription())
                            +" labelLen="+(text==null?0:text.length())+" labelPrefix="+(text!=null&&text.toString().trim().startsWith("查看原图"));
                }
            }else if(v instanceof Button&&AutoOriginalRules.matches(((Button)v).getText()))otherLabels++;
            if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){
                if(budget<=0){exhausted=true;break;}visit(g.getChildAt(i));
            }}
        }
    }
    private static Integer page(View v){
        if(v==null)return null;
        try{Method m=v.getClass().getMethod("getCurrentItem");if(m.getReturnType()!=int.class||m.getParameterCount()!=0)return null;
            Object n=m.invoke(v);return n instanceof Integer && (Integer)n>=0?(Integer)n:null;
        }catch(Throwable ignored){return null;}
    }
    private static final class Session implements Runnable, ViewTreeObserver.OnPreDrawListener {
        final WeakReference<Activity> activity;
        final Set<Integer> attemptedPages=new HashSet<>();
        WeakReference<View> watchedRoot=new WeakReference<>(null), lastButton=new WeakReference<>(null), lastPager=new WeakReference<>(null);
        boolean stopped,touching,queued,autoClicking,viewerOpen,absenceObserved;
        WeakReference<Object> touchSource=new WeakReference<>(null);
        long gestureDown=-1,gestureEpoch=-1;
        Integer lastReportedPage;
        WeakReference<View> attemptedButton=new WeakReference<>(null), reportedPager=new WeakReference<>(null);
        int swipeLogs,pageLogs;
        boolean pagerReported;
        long followUntil=-1, queuedAt=Long.MAX_VALUE;
        int stateLogs; String lastState="";
        float downX,downY;
        long touchUntil,created=SystemClock.uptimeMillis(),candidateSince=-1,lastScan=-1000;
        WeakReference<View> candidate=new WeakReference<>(null);
        Integer candidatePage; int diagnostics,clickLogs;
        Session(Activity a){activity=new WeakReference<>(a);}
        void touch(Object source,MotionEvent e,float density){
            int action=e.getActionMasked();
            if(action==MotionEvent.ACTION_DOWN){
                if(gestureDown==e.getDownTime())return;
                gestureDown=e.getDownTime();touchSource=new WeakReference<>(source);
                touching=true;downX=e.getRawX();downY=e.getRawY();clearCandidate();
                return;
            }
            if(!touching||gestureDown!=e.getDownTime()||touchSource.get()!=source)return;
            if(action==MotionEvent.ACTION_POINTER_DOWN){gestureEpoch=gestureDown;return;}
            if(action!=MotionEvent.ACTION_UP&&action!=MotionEvent.ACTION_CANCEL)return;
            touching=false;long now=SystemClock.uptimeMillis();long settle=ChatBuildMapping.current().domestic?100L:350L;touchUntil=now+settle;clearCandidate();
            if(action==MotionEvent.ACTION_UP&&gestureEpoch!=gestureDown&&viewerOpen&&AutoOriginalRules.horizontal(e.getRawX()-downX,e.getRawY()-downY,density)){
                followUntil=now+2500L;
                if(swipeLogs++<60)Log.i(TAG,"ORIGINAL_VIEW_SWIPE source="+(source instanceof Activity?"activity":"view")+" direction="+(e.getRawX()<downX?"left":"right"));
            }
            schedule(settle+10L);
        }
        void stop(){stopped=true;MAIN.removeCallbacks(this);queued=false;unwatch();clearCandidate();}
        void unwatch(){View old=watchedRoot.get();if(old!=null&&old.getViewTreeObserver().isAlive())old.getViewTreeObserver().removeOnPreDrawListener(this);watchedRoot.clear();}
        void clearCandidate(){candidate=new WeakReference<>(null);candidateSince=-1;candidatePage=null;}
        void schedule(long delay){
            if(stopped)return;long when=SystemClock.uptimeMillis()+Math.max(0,delay);
            if(queued&&queuedAt<=when)return;
            if(queued)MAIN.removeCallbacks(this);
            queued=true;queuedAt=when;MAIN.postAtTime(this,when);
        }
        @Override public boolean onPreDraw(){long interval=ChatBuildMapping.current().domestic&&viewerOpen?80L:220L;schedule(Math.max(0,interval-(SystemClock.uptimeMillis()-lastScan)));return true;}
        @Override public void run(){
            queued=false;queuedAt=Long.MAX_VALUE;Activity a=activity.get();if(stopped||active!=this||a==null||a.isDestroyed()||a.isFinishing()){stop();return;}
            lastScan=SystemClock.uptimeMillis();
            try{tick(a);}catch(Throwable t){if(diagnostics++<8)Log.w(TAG,"ORIGINAL_VIEW_SCAN_FAILED kind="+t.getClass().getSimpleName());clearCandidate();}
            if(!stopped&&viewerOpen&&!touching&&SystemClock.uptimeMillis()<followUntil)schedule(ChatBuildMapping.current().domestic?100L:220L);
        }
        void resetAttempts(){attemptedPages.clear();pagerReported=false;attemptedButton.clear();absenceObserved=false;lastState="";clearCandidate();}
        void latch(View button,Integer n){
            if(n!=null)attemptedPages.add(n);
            attemptedButton=new WeakReference<>(button);absenceObserved=false;
        }
        void reportPager(View pager,Integer n){
            if(!pagerReported||reportedPager.get()!=pager||!java.util.Objects.equals(lastReportedPage,n)){
                pagerReported=true;reportedPager=new WeakReference<>(pager);lastReportedPage=n;
                if(pageLogs++<100)Log.i(TAG,"ORIGINAL_VIEW_PAGER class="+pager.getClass().getName()+" id=0x"+Integer.toHexString(pager.getId())+" index="+n);
            }
        }
        View findPager(View root){
            View prior=lastPager.get();if(exactPager(prior,root))return prior;
            View found=root.findViewById(ChatBuildMapping.current().pager);return exactPager(found,root)?found:null;
        }
        void beginViewer(View pager,Integer n,Activity a){
            if(!viewerOpen||lastPager.get()!=pager){
                resetAttempts();lastPager=new WeakReference<>(pager);viewerOpen=true;
                if(ChatBuildMapping.current().domestic)followUntil=SystemClock.uptimeMillis()+2500L;
                Log.i(TAG,"ORIGINAL_VIEW_OPEN screen="+a.getClass().getName()+" pagerId=0x"+Integer.toHexString(pager.getId()));
            }
            reportPager(pager,n);
        }
        void closeViewer(){
            clearCandidate();if(!viewerOpen)return;
            resetAttempts();viewerOpen=false;lastButton.clear();lastPager.clear();followUntil=-1;lastState="";
            if(clickLogs<30)Log.i(TAG,"ORIGINAL_VIEW_CLOSE reason=pager_not_visible");
        }
        void reportActions(Scan scan,View first,Integer n){
            String state="index="+n+" visibleIds="+scan.visibleIds+" verified="+scan.actions+" otherLabels="+scan.otherLabels
                    +" firstVisible="+visible(first)+" firstVerified="+verified(first)+" exhausted="+scan.exhausted+scan.detail;
            if(!state.equals(lastState)){lastState=state;if(stateLogs++<120)Log.i(TAG,"ORIGINAL_VIEW_ACTION_SCAN "+state);}
        }
        void manual(View v){
            Activity a=activity.get();if(a==null)return;
            View root=v.getRootView();View pager=findPager(root);Integer n=page(pager);
            if(pager==null||n==null)return;
            beginViewer(pager,n,a);latch(v,n);lastButton=new WeakReference<>(v);clearCandidate();
        }
        void tick(Activity a){
            View root=a.getWindow()==null?null:a.getWindow().getDecorView();long now=SystemClock.uptimeMillis();
            if(root==null||!root.isAttachedToWindow()){
                if(now-created<8000L)schedule(220L);else stop();return;
            }
            if(watchedRoot.get()!=root){closeViewer();unwatch();root.getViewTreeObserver().addOnPreDrawListener(this);watchedRoot=new WeakReference<>(root);}
            if(!root.hasWindowFocus()||root.getWindowVisibility()!=View.VISIBLE||touching||now<touchUntil){clearCandidate();if(!touching&&now<touchUntil)schedule(touchUntil-now+1);return;}
            // Read current image independently of button visibility. Keep the
            // session alive on already downloaded images, and inspect the next
            // page even if the previous action remains attached but hidden.
            View pager=findPager(root);Integer n=page(pager);
            if(pager==null||n==null){closeViewer();return;}
            beginViewer(pager,n,a);
            View first=root.findViewById(ChatBuildMapping.current().original);
            Scan scan=new Scan();scan.visit(root);reportActions(scan,first,n);
            if(!AutoOriginalRules.uniqueAction(scan.actions,scan.exhausted)){clearCandidate();return;}
            View button=scan.button;lastButton=new WeakReference<>(button);
            // A verified pager index is authoritative. Do not rearm the same
            // index just because the user swiped at the end or zoomed a photo.
            if(!AutoOriginalRules.newPage(n,attemptedPages)){clearCandidate();return;}
            if(attemptedPages.size()>=512){clearCandidate();return;}
            if(candidate.get()!=button||!java.util.Objects.equals(candidatePage,n)){
                candidate=new WeakReference<>(button);candidatePage=n;candidateSince=now;
                if(clickLogs<30)Log.i(TAG,"ORIGINAL_VIEW_CANDIDATE page="+(n==null?"unknown":"pager")+" index="+n+" actionId=0x"+Integer.toHexString(button.getId())+" actionClass="+button.getClass().getName());
                schedule(AutoOriginalRules.confirmMs(ChatBuildMapping.current().domestic)+10L);return;
            }
            boolean domestic=ChatBuildMapping.current().domestic;
            if(!AutoOriginalRules.stable(now,candidateSince,domestic)){schedule(Math.max(1,AutoOriginalRules.confirmMs(domestic)-(now-candidateSince)));return;}
            // Latch before native click; never retry while this candidate remains visible.
            latch(button,n);
            clearCandidate();boolean handled=false;autoClicking=true;
            try{handled=button.performClick();}finally{autoClicking=false;}
            if(clickLogs++<30)Log.i(TAG,"ORIGINAL_VIEW_CLICK handled="+handled+" page="+(n==null?"unknown":"pager")+" index="+n);
            schedule(220L);
        }
    }
}
