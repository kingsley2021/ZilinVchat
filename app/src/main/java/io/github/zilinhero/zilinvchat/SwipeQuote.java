package io.github.zilinhero.zilinvchat;

import android.content.SharedPreferences;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.os.VibrationAttributes;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.app.NotificationManager;
import android.provider.Settings;
import android.content.Context;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.PopupWindow;
import android.widget.TextView;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.WeakHashMap;

/** Verified chat-row gesture: left quote or right forward via the existing menu. */
final class SwipeQuote {
    static final String KEY="chat_swipe_quote", FORWARD_KEY="chat_swipe_forward", TAG="ZilinQuote";
    static final String LIST="com.tencent.mm.pluginsdk.ui.tools.ScrollControlRecyclerView";
    private static final String HOST="com.tencent.mm.ui.chatting.view.MMChattingListView";
    private static final String BUBBLE="com.tencent.mm.ui.widget.MMNeat7extView";



    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private static final WeakHashMap<View,State> states=new WeakHashMap<>();
    private static boolean cancelling;
    private static boolean videoEnabled;
    private static boolean enhanced, quoteEnabled, forwardEnabled;
    static void configure(WeChatCompatibility.Adapter adapter,boolean quote,boolean forward){
        videoEnabled=SwipeQuoteRules.videoEnabled(adapter);enhanced=SwipeQuoteRules.enhanced(adapter);
        quoteEnabled=quote;forwardEnabled=enhanced&&forward;
    }
    static boolean forwardEnabled(SharedPreferences p){return p!=null&&p.getBoolean(FORWARD_KEY,false);}
    private static Pending pending;
    private static HiddenMenu hidden;
    private static int logs;
    private static long gestureEpoch;
    private SwipeQuote(){}
    static boolean nativeQuotePending(){return pending!=null;}
    static boolean enabled(SharedPreferences p){return p!=null&&p.getBoolean(KEY,false);}
    private static View parent(View v){return v.getParent() instanceof View?(View)v.getParent():null;}
    private static boolean within(View v,View ancestor){for(int i=0;v!=null&&i<16;i++,v=parent(v))if(v==ancestor)return true;return false;}
    private static boolean targetList(View v){
        if(v==null||v.getId()!=ChatBuildMapping.current().list||!LIST.equals(v.getClass().getName()))return false;
        for(View p=parent(v);p!=null;p=parent(p))if(p.getId()==ChatBuildMapping.current().host&&HOST.equals(p.getClass().getName()))return true;
        return false;
    }
    private static Object field(Object obj,String name){
        if(obj==null)return null;
        for(Class<?> c=obj.getClass();c!=null;c=c.getSuperclass())try{
            Field f=c.getDeclaredField(name);if(Modifier.isStatic(f.getModifiers()))return null;
            f.setAccessible(true);return f.get(obj);
        }catch(NoSuchFieldException ignored){}catch(Throwable ignored){return null;}
        return null;
    }
    private static Object taggedMessage(View v){
        if(v==null||!v.isLongClickable())return null;
        Object tag=v.getTag();if(tag==null||!tag.getClass().getName().startsWith("com.tencent.mm.ui.chatting.viewitems."))return null;
        Object msg=field(field(field(tag,"a"),"d"),"b");
        return msg!=null&&"com.tencent.mm.storage.f9".equals(msg.getClass().getName())?msg:null;
    }
    private static Object verifiedIdentity(Object m){
        if(m==null)return null;
        Object id=field(m,"field_msgId"),time=field(m,"field_createTime"),sent=field(m,"field_isSend");
        return id instanceof Long&&(Long)id>0
                &&time instanceof Long&&(Long)time>=946684800000L&&(Long)time<=4102444800000L
                &&(Integer.valueOf(0).equals(sent)||Integer.valueOf(1).equals(sent))?m:null;
    }
    private static Object quotedMessage(View v){
        if(!enhanced)return null;
        Object m=taggedMessage(v);
        return SwipeQuoteRules.quotedType(field(m,"field_type"))?verifiedIdentity(m):null;
    }
    private static Object emojiMessage(View v){
        if(!enhanced||v==null||!"com.tencent.mm.pluginsdk.ui.emoji.RTChattingEmojiView".equals(v.getClass().getName()))return null;
        Object m=taggedMessage(v);
        return SwipeQuoteRules.emojiTarget(enhanced,v.getClass().getName(),field(m,"field_type"))?verifiedIdentity(m):null;
    }
    private static Object message(View bubble){
        if(bubble==null||!bubble.isLongClickable())return null;
        String cls=bubble.getClass().getName();int id=bubble.getId();
        int expected=id==ChatBuildMapping.current().bubble&&BUBBLE.equals(cls)?1:
                id==ChatBuildMapping.current().image&&"com.tencent.mm.view.StretchFrameLayout".equals(cls)?3:
                id==ChatBuildMapping.current().voice&&bubble instanceof TextView?34:0;
        // An outer quoted-reply row is an app-message, not type 1. Its own tag
        // must identify the reply, never the embedded reference's message.
        Object quoted=quotedMessage(bubble);if(quoted!=null)return quoted;
        Object emoji=emojiMessage(bubble);if(emoji!=null)return emoji;
        if(expected==0)return null;
        if(videoEnabled && expected==3){
            // Image and video share the frame ID. Never accept a video as a picture.
            View video=parent(bubble);
            ChatBuildMapping m=ChatBuildMapping.current();
            if(video!=null && video.getId()==m.videoView
                    && "com.tencent.mm.ui.chatting.viewitems.mvvmview.ChattingVideoMvvmView".equals(video.getClass().getName())){
                View row=video;
                for(int depth=0;row!=null&&depth<12;depth++,row=parent(row)){
                    if(ChatTimestamp.row(row))return ChatTimestamp.verifiedVideoForQuote(row,bubble);
                }
                return null;
            }
        }
        Object msg=taggedMessage(bubble);if(msg==null)return null;
        Object type=field(msg,"field_type");return Integer.valueOf(expected).equals(type)?msg:null;
    }
    private static Rect visibleLocal(View v){
        if(v==null||!v.isShown()||v.getWidth()<=0||v.getHeight()<=0)return null;
        Rect r=new Rect();return v.getLocalVisibleRect(r)&&!r.isEmpty()?r:null;
    }
    private static Rect visibleScreen(View v){
        Rect r=visibleLocal(v);if(r==null)return null;
        int[] pos=new int[2];v.getLocationOnScreen(pos);r.offset(pos[0],pos[1]);return r;
    }
    private static boolean hit(View v,float x,float y){
        Rect r=visibleScreen(v);return r!=null&&x>=r.left&&x<r.right&&SwipeQuoteRules.inBand(y,r.top,r.bottom);
    }
    private static final class QuoteTarget {View target;boolean ambiguous;int budget=100;}
    private static void scanQuote(View v,Object expected,QuoteTarget out){
        if(v==null||out.budget--<=0||out.ambiguous||v.getVisibility()!=View.VISIBLE)return;
        if(quotedMessage(v)==expected){
            if(out.target!=null&&out.target!=v){out.ambiguous=true;return;}
            out.target=v;return; // prefer the outer long-click target, not a nested preview
        }
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount()&&out.budget>0&&!out.ambiguous;i++)scanQuote(g.getChildAt(i),expected,out);}
    }
    private static View quotedTarget(View row,Object expected){
        View content=row.findViewById(ChatBuildMapping.current().content);
        if(content==null)return null;
        // Use the same verified current-row holder used by the timestamp resolver first.
        Object holder=row.getTag();
        for(String name:new String[]{"b","clickArea"}){
            Object candidate=field(holder,name);
            if(candidate instanceof View&&within((View)candidate,content)&&quotedMessage((View)candidate)==expected)return (View)candidate;
        }
        QuoteTarget out=new QuoteTarget();scanQuote(content,expected,out);
        return out.ambiguous||out.budget<=0?null:out.target;
    }
    // Only scan the verified row content, never avatar/time controls or adjacent rows.
    private static void scanEmoji(View v,Object expected,QuoteTarget out){
        if(v==null||out.budget--<=0||out.ambiguous||v.getVisibility()!=View.VISIBLE)return;
        if(emojiMessage(v)==expected){
            if(out.target!=null&&out.target!=v){out.ambiguous=true;return;}
            out.target=v;
        }
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount()&&out.budget>0&&!out.ambiguous;i++)scanEmoji(g.getChildAt(i),expected,out);}
    }
    private static View emojiTarget(View row,Object expected){
        if(expected==null||!SwipeQuoteRules.emojiType(field(expected,"field_type")))return null;
        View content=row.findViewById(ChatBuildMapping.current().content);
        if(content==null)return null;
        QuoteTarget out=new QuoteTarget();scanEmoji(content,expected,out);
        return out.ambiguous||out.budget<=0?null:out.target;
    }
    private static View bubbleAt(View list,float x,float y){
        // Horizontal reach is the whole visible chat list; vertical reach is only the
        // visible bubble band within its own row, not the timestamp or row spacing.
        if(!(list instanceof ViewGroup)||!hit(list,x,y))return null;
        ViewGroup g=(ViewGroup)list;View found=null;
        for(int i=g.getChildCount()-1;i>=0;i--){
            View row=g.getChildAt(i);if(!ChatTimestamp.row(row))continue;
            Rect rr=visibleScreen(row);if(rr==null||!SwipeQuoteRules.inBand(y,rr.top,rr.bottom))continue;
            if(enhanced){
                Object outer=ChatTimestamp.verifiedRowMessageForSwipe(row);
                if(outer==null&&ChatTimestamp.unresolvedDomesticQuote(row)){
                    log("QUOTE_REPLY_TARGET_SKIP reason=domestic_outer_unverified");continue;
                }
                if(SwipeQuoteRules.quotedType(field(outer,"field_type"))){
                    View b=quotedTarget(row,outer);Rect br=visibleScreen(b);
                    if(b==null){log("QUOTE_REPLY_TARGET_SKIP reason=no_unique_outer_target type="+field(outer,"field_type")+" holder="+(row.getTag()==null?"none":row.getTag().getClass().getName()));continue;}
                    if(br!=null&&SwipeQuoteRules.inBand(y,br.top,br.bottom)){
                        if(found!=null&&found!=b)return null;found=b;
                    }
                    continue; // Never fall back to the embedded reference.
                }
                if(SwipeQuoteRules.emojiType(field(outer,"field_type"))){
                    View b=emojiTarget(row,outer);Rect br=visibleScreen(b);
                    if(b==null){log("QUOTE_EMOJI_TARGET_SKIP reason=no_unique_verified_target type=47");continue;}
                    if(br!=null&&SwipeQuoteRules.inBand(y,br.top,br.bottom)){
                        if(found!=null&&found!=b)return null;found=b;
                    }
                    continue;
                }
            }
            for(int id:new int[]{ChatBuildMapping.current().bubble,ChatBuildMapping.current().image,ChatBuildMapping.current().voice}){
                View b=row.findViewById(id);Rect br=visibleScreen(b);
                if(br==null||!SwipeQuoteRules.inBand(y,br.top,br.bottom)||message(b)==null)continue;
                if(found!=null&&found!=b)return null; // Ambiguous overlap: never guess a message.
                found=b;
            }
        }
        return found;
    }
    @SuppressWarnings("deprecation")
    private static void thresholdFeedback(View b){
        // Explicit gesture-completion pulse, using the same notification vibration
        // channel as PriorityChatReminder. Respect silent/DND and notification intensity.
        // Do not modify user settings, use bypass flags, or retry a submitted vibration.
        try{
            Context context=b.getContext();
            AudioManager am=context.getSystemService(AudioManager.class);
            NotificationManager nm=context.getSystemService(NotificationManager.class);
            int ringer=am==null?-1:am.getRingerMode();
            int filter=nm==null?-1:nm.getCurrentInterruptionFilter();
            int touch=Settings.System.getInt(context.getContentResolver(),"haptic_feedback_enabled",-1);
            int touchIntensity=Settings.System.getInt(context.getContentResolver(),"haptic_feedback_intensity",-1);
            int notificationIntensity=Settings.System.getInt(context.getContentResolver(),"notification_vibration_intensity",-1);
            log("QUOTE_HAPTIC_POLICY ringer="+ringer+" interruption="+filter+" touch="+touch+" touchIntensity="+touchIntensity+" notificationIntensity="+notificationIntensity);
            if(am==null || nm==null || ringer==AudioManager.RINGER_MODE_SILENT
                    || filter!=NotificationManager.INTERRUPTION_FILTER_ALL || notificationIntensity==0){
                log("QUOTE_HAPTIC_SKIPPED reason=systemPolicy");return;
            }
            Vibrator v;
            if(Build.VERSION.SDK_INT>=31){VibratorManager vm=context.getSystemService(VibratorManager.class);v=vm==null?null:vm.getDefaultVibrator();}
            else v=context.getSystemService(Vibrator.class);
            if(v==null || !v.hasVibrator()){
                log("QUOTE_HAPTIC_SKIPPED reason=noVibrator");return;
            }
            // Domestic candidate: use one longer waveform pulse, without overriding
            // notification policy or issuing a second (possibly duplicate) request.
            boolean domestic=ChatBuildMapping.current().domestic;
            VibrationEffect effect=domestic
                    ?VibrationEffect.createWaveform(new long[]{0,120},-1)
                    :VibrationEffect.createOneShot(80,VibrationEffect.DEFAULT_AMPLITUDE);
            if(Build.VERSION.SDK_INT>=33)v.vibrate(effect,new VibrationAttributes.Builder().setUsage(VibrationAttributes.USAGE_NOTIFICATION).build());
            else v.vibrate(effect,new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build());
            log("QUOTE_HAPTIC_REQUEST mode=notification durationMs="+(domestic?120:80)+" waveform="+domestic+" amplitudeControl="+v.hasAmplitudeControl());
        }catch(Throwable t){log("QUOTE_HAPTIC_FAILED kind="+t.getClass().getSimpleName());}
    }
    private static final class State {
        final WeakReference<View> bubble;
        final Object tag,msg,msgId,createTime;
        final float x,y,density;
        final long down;
        final boolean bandStart;
        boolean captured,invalid,ready;
        int direction; // -1 quote, +1 forward; latched at capture
        String action(){return direction==1?"forward":"quote";}
        final long epoch=gestureEpoch;
        float originalTranslation,appliedTranslation;
        boolean moving;
        View.OnAttachStateChangeListener detachListener;
        void move(float dx,float dy,long elapsed){
            View b=bubble.get();if(b==null||invalid)return;
            if(!moving){
                originalTranslation=b.getTranslationX();appliedTranslation=originalTranslation;moving=true;
                detachListener=new View.OnAttachStateChangeListener(){
                    @Override public void onViewAttachedToWindow(View v){}
                    @Override public void onViewDetachedFromWindow(View v){invalidate("target_detached");}
                };
                b.addOnAttachStateChangeListener(detachListener);
            }
            if(Float.compare(b.getTranslationX(),appliedTranslation)==0){
                appliedTranslation=originalTranslation+SwipeQuoteRules.directionalOffset(ready?direction*64f:dx,direction)*density;
                b.setTranslationX(appliedTranslation);
            }
            markReady(dx,dy,elapsed);
        }
        void markReady(float dx,float dy,long elapsed){
            View b=bubble.get();
            if(!ready&&!invalid&&b!=null&&SwipeQuoteRules.canArm(SwipeQuoteRules.normalized(dx,direction),dy,elapsed)){
                // Commit first. The pulse is a confirmation of a latched gesture,
                // not a transient distance measurement. Ordinary UP cannot unarm it.
                ready=true;
                log("QUOTE_SWIPE_READY action="+action()+" type="+field(msg,"field_type")+" latched=true");
                thresholdFeedback(b);
            }
        }
        void invalidate(String reason){
            if(!invalid)log("QUOTE_SWIPE_INVALID reason="+reason+" latched="+ready);
            invalid=true;resetVisual();
        }
        void resetVisual(){
            View b=bubble.get();
            if(b!=null&&moving){
                if(Float.compare(b.getTranslationX(),appliedTranslation)==0)b.setTranslationX(originalTranslation);
                if(detachListener!=null)b.removeOnAttachStateChangeListener(detachListener);
            }
            moving=false;detachListener=null;
        }
        State(View b,MotionEvent e){bubble=new WeakReference<>(b);tag=b.getTag();msg=message(b);msgId=field(msg,"field_msgId");createTime=field(msg,"field_createTime");x=e.getRawX();y=e.getRawY();density=b.getResources().getDisplayMetrics().density;down=e.getEventTime();bandStart=!hit(b,x,y);}
        boolean valid(View list){
            View b=bubble.get();
            if(b==null||!b.isAttachedToWindow()||!b.isShown()||!within(b,list)||b.getTag()!=tag||msg==null||message(b)!=msg||!java.util.Objects.equals(msgId,field(msg,"field_msgId"))||!java.util.Objects.equals(createTime,field(msg,"field_createTime")))return false;
            if(enhanced&&SwipeQuoteRules.quotedType(field(msg,"field_type"))){
                for(View row=b;row!=null&&row!=list;row=parent(row))if(ChatTimestamp.row(row))
                    return ChatTimestamp.verifiedRowMessageForSwipe(row)==msg&&quotedTarget(row,msg)==b;
                return false;
            }
            if(enhanced&&SwipeQuoteRules.emojiType(field(msg,"field_type"))){
                for(View row=b;row!=null&&row!=list;row=parent(row))if(ChatTimestamp.row(row))
                    return ChatTimestamp.verifiedRowMessageForSwipe(row)==msg&&emojiTarget(row,msg)==b;
                return false;
            }
            return true;
        }
    }
    private static final class Pending {
        final WeakReference<View> list;
        final State state;
        final long deadline=SystemClock.uptimeMillis()+650;
        boolean scheduled, inLongPress=true;
        Runnable action;
        Pending(View l,State s){list=new WeakReference<>(l);state=s;}
        boolean valid(){View l=list.get();return l!=null&&state.valid(l)&&SystemClock.uptimeMillis()<=deadline;}
    }
    /** True means this event belongs to a captured swipe, not native scrolling or taps. */
    static boolean consume(View list,MotionEvent e){
        if(cancelling||!targetList(list))return false;
        int a=e.getActionMasked();
        if(a==MotionEvent.ACTION_DOWN){
            gestureEpoch++;cancelPending();State previous=states.remove(list);if(previous!=null)previous.resetVisual();
            if(e.getPointerCount()!=1)return false;
            View b=bubbleAt(list,e.getRawX(),e.getRawY());if(b!=null)states.put(list,new State(b,e));
            return false;
        }
        State s=states.get(list);if(s==null)return false;
        if(a==MotionEvent.ACTION_CANCEL){states.remove(list);s.invalidate("system_cancel");return s.captured;}
        if(a==MotionEvent.ACTION_POINTER_DOWN||a==MotionEvent.ACTION_POINTER_UP||e.getPointerCount()!=1){s.invalidate("multi_touch");if(!s.captured)states.remove(list);return s.captured;}
        float dx=(e.getRawX()-s.x)/s.density,dy=(e.getRawY()-s.y)/s.density;
        long elapsed=e.getEventTime()-s.down;
        if(!s.captured){
            if(a!=MotionEvent.ACTION_MOVE||!s.valid(list)||e.getEventTime()-s.down>=ViewConfiguration.getLongPressTimeout()||SwipeQuoteRules.vertical(dx,dy)||(!forwardEnabled&&dx>12f)||(!quoteEnabled&&dx< -12f)){states.remove(list);return false;}
            int direction=SwipeQuoteRules.captureDirection(dx,dy,quoteEnabled,forwardEnabled);
            if(direction==0)return false;
            s.direction=direction;
            MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);
            cancelling=true;
            try{list.dispatchTouchEvent(cancel);}finally{cancelling=false;cancel.recycle();}
            s.captured=true;log("QUOTE_SWIPE_CAPTURE action="+s.action()+" type="+field(s.msg,"field_type")+" start="+(s.bandStart?"row_band":"bubble"));
            if(s.valid(list))s.move(dx,dy,elapsed);else s.invalidate("target_changed");return true;
        }
        if(!s.valid(list))s.invalidate("target_changed");
        else if(SwipeQuoteRules.invalidMotion(s.ready,SwipeQuoteRules.normalized(dx,s.direction),dy))s.invalidate("before_threshold_drift");
        if(a==MotionEvent.ACTION_MOVE&&!s.invalid)s.move(dx,dy,elapsed);
        if(a==MotionEvent.ACTION_UP){
            states.remove(list);s.resetVisual();
            if(SwipeQuoteRules.release(s.ready,s.invalid,SwipeQuoteRules.normalized(dx,s.direction),dy,elapsed)){
                s.markReady(dx,dy,elapsed); // Also cover an UP-only threshold crossing.
                log("QUOTE_SWIPE_RELEASE action="+s.action()+" latched="+s.ready);
                start(list,s);
            }else log("QUOTE_SWIPE_CANCEL reason="+(s.invalid?"invalid":"not_armed"));
        }
        return true;
    }
    private static void start(View list,State s){
        // Defer until the original gesture is completely consumed; verify identity again.
        MAIN.post(()->{
            if(s.epoch!=gestureEpoch||pending!=null||!s.valid(list)){log("QUOTE_NATIVE_SKIP reason=stale_target_or_gesture");return;}
            View b=s.bubble.get();if(b==null){log("QUOTE_NATIVE_SKIP reason=target_missing");return;}
            Rect visible=visibleLocal(b);if(visible==null){log("QUOTE_NATIVE_SKIP reason=target_not_visible");return;}
            int[] pos=new int[2];b.getLocationOnScreen(pos);
            // A swipe starting in blank space must invoke the real bubble at a safe
            // interior coordinate, not at a clamped edge outside the message text.
            float x=SwipeQuoteRules.anchor(s.x-pos[0],visible.left,visible.right,s.bandStart);
            float y=SwipeQuoteRules.anchor(s.y-pos[1],visible.top,visible.bottom,s.bandStart);
            Pending p=new Pending(list,s);pending=p;
            try{
                // Make the existing voice-menu bridge select this exact message even if
                // its ordinary long-press hook is debounced by a preceding gesture.
                if(s.direction==1&&Integer.valueOf(34).equals(field(s.msg,"field_type")))VoiceMessageProbe.onLongPress(b);
                boolean handled=b.performLongClick(x,y);log("QUOTE_NATIVE_LONG_PRESS action="+s.action()+" handled="+handled+" type="+field(s.msg,"field_type"));
                p.inLongPress=false;
                if(p.action!=null)p.action.run();
                else if(!handled&&pending==p)cancelPending();
            }catch(Throwable t){p.inLongPress=false;if(pending==p)cancelPending();failure(t);}
            MAIN.postDelayed(()->{if(pending==p){cancelPending();log("QUOTE_NATIVE_TIMEOUT action="+s.action()+" type="+field(s.msg,"field_type"));}},660L);
        });
    }
    private static View menuItem(View root,int[] budget,boolean forward){
        if(root==null||budget[0]--<=0||root.getVisibility()!=View.VISIBLE)return null;
        if(root instanceof TextView&&root.getId()==ChatBuildMapping.current().item){
            CharSequence s=((TextView)root).getText();
            if(s!=null&&(forward?("转发".contentEquals(s)||"Forward".contentEquals(s)):("引用".contentEquals(s)||"Quote".contentEquals(s)||"Reply".contentEquals(s)))){
                View inner=parent(root),click=inner==null?null:parent(inner);
                if(inner!=null&&inner.getId()==ChatBuildMapping.current().inner&&click!=null&&click.isEnabled()&&click.isClickable()&&click.hasOnClickListeners()){
                    Object li=field(click,"mListenerInfo"),listener=field(li,"mOnClickListener");
                    if(listener!=null&&ChatBuildMapping.current().click.equals(listener.getClass().getName()))return click;
                }
            }
        }
        if(root instanceof ViewGroup){ViewGroup g=(ViewGroup)root;for(int i=0;i<g.getChildCount()&&budget[0]>0;i++){View q=menuItem(g.getChildAt(i),budget,forward);if(q!=null)return q;}}
        return null;
    }
    private static View actionItem(Pending p,View root){
        boolean forward=p.state.direction==1;
        View item=menuItem(root,new int[]{200},forward);
        if(item==null&&forward&&Integer.valueOf(34).equals(field(p.state.msg,"field_type")))
            item=VoiceForwardMenu.verifiedSwipeForwardItem(root,p.state.msg);
        return item;
    }
    /** Hide only the verified popup produced by an in-flight swipe, not normal long presses. */
    private static final class HiddenMenu implements View.OnAttachStateChangeListener, ViewTreeObserver.OnPreDrawListener {
        final Pending owner;
        final PopupWindow popup;
        final View root;
        final float alpha;
        View decor;
        float decorAlpha;
        ViewTreeObserver observer;
        boolean released;
        HiddenMenu(Pending p,PopupWindow w,View r){owner=p;popup=w;root=r;alpha=r.getAlpha();}
        void install(){root.addOnAttachStateChangeListener(this);root.setAlpha(0f);}
        void guard(){
            if(released)return;
            if(root.getAlpha()!=0f)root.setAlpha(0f);
            View list=owner.list.get(),candidate=root.getRootView();
            if(decor==null&&root.isAttachedToWindow()&&candidate!=root&&list!=null&&candidate!=list.getRootView()){
                decor=candidate;decorAlpha=decor.getAlpha();
            }
            if(decor!=null&&decor.getAlpha()!=0f)decor.setAlpha(0f);
            ViewTreeObserver current=root.getViewTreeObserver();
            if(observer!=current&&current.isAlive()){
                if(observer!=null&&observer.isAlive())observer.removeOnPreDrawListener(this);
                observer=current;observer.addOnPreDrawListener(this);
            }
        }
        @Override public boolean onPreDraw(){guard();return true;}
        @Override public void onViewAttachedToWindow(View v){guard();}
        @Override public void onViewDetachedFromWindow(View v){release();}
        void release(){
            if(released)return;released=true;
            root.removeOnAttachStateChangeListener(this);
            if(observer!=null&&observer.isAlive())observer.removeOnPreDrawListener(this);
            ViewTreeObserver current=root.getViewTreeObserver();
            if(current!=observer&&current.isAlive())current.removeOnPreDrawListener(this);
            if(root.getAlpha()==0f)root.setAlpha(alpha);
            if(decor!=null&&decor.getAlpha()==0f)decor.setAlpha(decorAlpha);
            if(hidden==this)hidden=null;
        }
    }
    private static void cancelPending(){
        Pending p=pending;pending=null;
        if(p!=null&&hidden!=null&&hidden.owner==p)hidden.release();
    }
    private static View verifiedMenu(Pending p,PopupWindow popup,View anchor){
        if(p==null||!p.valid()||popup==null)return null;
        View list=p.list.get(),root=popup.getContentView();
        if(list==null||anchor==null||anchor.getRootView()!=list.getRootView()||root==null||!ChatBuildMapping.current().menu.equals(root.getClass().getName()))return null;
        return actionItem(p,root)!=null?root:null;
    }
    private static HiddenMenu conceal(Pending p,PopupWindow popup,View root){
        if(hidden!=null&&hidden.owner==p&&hidden.popup==popup&&hidden.root==root){hidden.guard();return hidden;}
        if(hidden!=null)hidden.release();
        HiddenMenu h=new HiddenMenu(p,popup,root);hidden=h;
        try{h.install();h.guard();log("QUOTE_MENU_HIDDEN type="+field(p.state.msg,"field_type"));return h;}
        catch(Throwable t){h.release();failure(t);return null;}
    }
    static void beforePopup(PopupWindow popup,View anchor){
        Pending p=pending;
        // Native popup instances may be reused. A later ordinary long press must be visible.
        if(hidden!=null&&hidden.popup==popup&&hidden.owner!=p)hidden.release();
        if(p==null||p.scheduled||popup==null||popup.isShowing())return;
        View root=verifiedMenu(p,popup,anchor);
        if(root!=null&&conceal(p,popup,root)!=null)log("QUOTE_MENU_PRE_SHOW_HIDDEN");
    }
    static void popupFailed(PopupWindow popup){
        if(hidden!=null&&hidden.popup==popup)hidden.release();
    }
    static void popup(PopupWindow popup,View anchor){
        Pending p=pending;if(p==null||p.scheduled||popup==null||!popup.isShowing())return;
        View root=verifiedMenu(p,popup,anchor);if(root==null){
            View raw=popup.getContentView(),list=p.list.get();
            if(p.valid()&&raw!=null&&list!=null&&anchor!=null&&anchor.getRootView()==list.getRootView()&&ChatBuildMapping.current().menu.equals(raw.getClass().getName()))
                log("QUOTE_NATIVE_ITEM_MISSING action="+p.state.action()+" type="+field(p.state.msg,"field_type"));
            return;
        }
        View item=actionItem(p,root);if(item==null)return;
        HiddenMenu h=conceal(p,popup,root);
        p.scheduled=true;
        p.action=()->{
            p.action=null;
            if(pending!=p||!p.valid()||!popup.isShowing()||popup.getContentView()!=root||actionItem(p,root)!=item){
                if(pending==p)cancelPending();log("QUOTE_NATIVE_SKIP reason=popup_or_target_changed");return;
            }
            pending=null;
            try{
                boolean handled=item.performClick();log("QUOTE_NATIVE_CLICK action="+p.state.action()+" handled="+handled+" type="+field(p.state.msg,"field_type"));
                if(!handled){if(h!=null)h.release();return;}
                // Keep it invisible through the native exit transition. Restore on detach or reuse.
                if(h!=null)MAIN.postDelayed(()->{
                    if(hidden!=h)return;
                    try{if(popup.isShowing()&&popup.getContentView()==root)popup.dismiss();}
                    catch(Throwable t){failure(t);h.release();}
                    if(!root.isAttachedToWindow())h.release();
                },120L);
                if(h!=null)MAIN.postDelayed(()->{if(hidden==h)h.release();},1000L);
            }catch(Throwable t){if(h!=null)h.release();failure(t);}
        };
        // Synchronous native long press: click immediately after its call returns, before next frame.
        // Asynchronous popup creation: keep the popup transparent until its queued click.
        if(!p.inLongPress)MAIN.post(()->{Runnable action=p.action;if(action!=null)action.run();});
    }
    static void failure(Throwable t){log("QUOTE_FAILED kind="+t.getClass().getSimpleName());}
    private static void log(String value){
        if(logs++<400||value.startsWith("QUOTE_NATIVE_")||value.startsWith("QUOTE_SWIPE_RELEASE")||value.startsWith("QUOTE_SWIPE_CANCEL")||value.startsWith("QUOTE_SWIPE_INVALID")){
            if(value.startsWith("QUOTE_NATIVE_")||value.startsWith("QUOTE_FAILED")||value.startsWith("QUOTE_HAPTIC_FAILED")
                    ||value.startsWith("QUOTE_REPLY_TARGET_SKIP")||value.startsWith("QUOTE_EMOJI_TARGET_SKIP"))Log.i(TAG,value);
            else Log.d(TAG,value);
        }
    }
}
