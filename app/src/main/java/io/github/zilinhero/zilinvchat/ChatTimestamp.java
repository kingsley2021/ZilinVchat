package io.github.zilinhero.zilinvchat;

import android.content.SharedPreferences;
import android.util.Log;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import java.lang.ref.WeakReference;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/** Exact Play/CN mappings. Draw a compact timestamp below the native avatar. */
final class ChatTimestamp {
    static final String KEY = "chat_exact_timestamp";
    static final String TAG = "ZilinChatTime";
    static final String ROW = "com.tencent.mm.ui.chatting.viewitems.kh";
    private static final String MSG = "com.tencent.mm.storage.f9";
    private static final String WRAPPER = "com.tencent.mm.ui.chatting.viewitems.";

    private static final Map<Class<?>,Map<String,Field>> fields=new HashMap<>();
    private static final WeakHashMap<View,AvatarState> states=new WeakHashMap<>();
    private static int applied, missed, noAvatar, shortLayout, verified, videoApplied, videoMissed, cnVideoLayoutMissed;
    private ChatTimestamp(){}
    static boolean enabled(SharedPreferences p){return p!=null && p.getBoolean(KEY,false);}
    static boolean row(View v){return v!=null && v.getId()==ChatBuildMapping.current().row && ROW.equals(v.getClass().getName());}
    private static Object field(Object o,String name){
        if(o==null)return null;
        try{
            Map<String,Field> byName=fields.computeIfAbsent(o.getClass(),k->new HashMap<>());
            Field f=byName.get(name);
            if(!byName.containsKey(name)){
                for(Class<?> c=o.getClass();c!=null && c!=Object.class;c=c.getSuperclass())try{
                    Field x=c.getDeclaredField(name);if(!Modifier.isStatic(x.getModifiers())){x.setAccessible(true);f=x;}break;
                }catch(NoSuchFieldException ignored){}
                byName.put(name,f);
            }
            return f==null?null:f.get(o);
        }catch(Throwable ignored){return null;}
    }
    private static Object message(Object tag){
        if(tag==null || !tag.getClass().getName().startsWith(WRAPPER))return null;
        Object m=field(field(field(tag,"a"),"d"),"b");
        return verifiedMessage(m);
    }
    private static Object verifiedMessage(Object m){
        if(m==null || !MSG.equals(m.getClass().getName()))return null;
        Object t=field(m,"field_createTime"),s=field(m,"field_isSend");
        if(!(t instanceof Long) || !(s instanceof Integer))return null;
        long time=(Long)t;int sent=(Integer)s;
        // Only accept plausible epoch milliseconds and a real send direction.
        return time>=946684800000L && time<=4102444800000L && (sent==0 || sent==1)?m:null;
    }
    // Exact video hierarchy from Phase 4.1: gp5.ac holder, native video view and gp5.bc tag.
    // Do not extend the general tag prefix or read a message from an unrelated avatar.
    private static boolean videoType(Object m){
        return m!=null && ChatTimestampVideoRules.videoType(field(m,"field_type"));
    }
    private static void videoCandidate(Object m,Candidate c){
        m=verifiedMessage(m);if(!videoType(m))return;
        if(c.msg!=null && c.msg!=m){c.conflict=true;return;}c.msg=m;
    }
    private static void directVideoFields(Object o,Candidate c){
        if(o==null || c.conflict)return;
        try{int budget=80;
            for(Class<?> k=o.getClass();k!=null && k!=Object.class && budget>0;k=k.getSuperclass()){
                for(Field f:k.getDeclaredFields()){
                    if(--budget<0)return;
                    if(Modifier.isStatic(f.getModifiers()) || !MSG.equals(f.getType().getName()))continue;
                    f.setAccessible(true);videoCandidate(f.get(o),c);
                }
            }
        }catch(Throwable ignored){}
    }
    private static Object videoMessage(View row){
        Object holder=row.getTag();
        ChatBuildMapping mapping=ChatBuildMapping.current();
        if(holder==null || !mapping.videoHolder.equals(holder.getClass().getName()))return null;
        View frame=row.findViewById(mapping.image), video=row.findViewById(mapping.videoView);
        if(frame==null || video==null || !belongs(frame,video) || !frame.isLongClickable()
                || !"com.tencent.mm.view.StretchFrameLayout".equals(frame.getClass().getName())
                || !"com.tencent.mm.ui.chatting.viewitems.mvvmview.ChattingVideoMvvmView".equals(video.getClass().getName()))return null;
        Object tag=frame.getTag();if(tag==null || !mapping.videoTag.equals(tag.getClass().getName()))return null;
        if(mapping.domestic && (frame.getParent()!=video || !frame.isClickable() || !frame.hasOnClickListeners() || !belongs(video,row)))return null;
        Object a=field(tag,"a"),d=field(a,"d");
        Candidate c=new Candidate();videoCandidate(field(d,"b"),c);
        // If the video wrapper exposes a direct message instead, inspect only typed
        // f9 fields in the observed wrapper chain and the current row holder.
        directVideoFields(tag,c);directVideoFields(a,c);directVideoFields(d,c);directVideoFields(holder,c);
        if(mapping.domestic){
            // Same holder chain observed on CN text/image/emoji; video is a runtime candidate.
            // Require the exact f9 type, video type, plausible time and direction; reject conflicts.
            Object bound=field(field(field(field(field(holder,"chatHolder"),"b"),"i"),"d"),"b");
            // Use the current frame's message whenever available; a holder candidate may
            // corroborate it, but is not sufficient alone (holder can be mid-rebind).
            if(c.msg!=null)videoCandidate(bound,c);
        }
        if(c.msg==null || c.conflict){if(videoMissed++<12)Log.i(TAG,"TIME_VIDEO_SKIP reason="+(c.conflict?"ambiguous":"no_verified_message")+" a="+(a==null?"none":a.getClass().getName())+" d="+(d==null?"none":d.getClass().getName()));return null;}
        return c.msg;
    }
    // Reuse the video identity resolver without installing or enabling timestamp UI.
    // Require the exact frame selected by the gesture, not a different descendant.
    static Object verifiedVideoForQuote(View row,View frame){
        if(!row(row)||frame==null||row.findViewById(ChatBuildMapping.current().image)!=frame)return null;
        return videoMessage(row);
    }
    private static Object fromView(Object v){
        if(!(v instanceof View))return null;
        View x=(View)v;
        // Avatar and username tags are not message sources. Only native message controls.
        if(x.getId()==ChatBuildMapping.current().avatar || x.getId()==ChatBuildMapping.current().mask || x.getId()==0x7f0a10b6 || !x.isLongClickable())return null;
        if(ChatBuildMapping.current().domestic){
            ChatBuildMapping m=ChatBuildMapping.current();int id=x.getId();String cls=x.getClass().getName();
            if(!(id==m.bubble && "com.tencent.mm.ui.widget.MMNeat7extView".equals(cls))
                    && !(id==m.voice && x instanceof TextView)
                    && !(id==m.image && "com.tencent.mm.view.StretchFrameLayout".equals(cls))
                    && !"com.tencent.mm.pluginsdk.ui.emoji.RTChattingEmojiView".equals(cls))return null;
        }
        return message(x.getTag());
    }
    private static final class Candidate {Object msg;boolean conflict;int remaining=100;}
    private static void scan(View v,Candidate c){
        if(v==null || c.remaining--<=0 || c.conflict || v.getVisibility()!=View.VISIBLE)return;
        if(v.getId()==ChatBuildMapping.current().mask)return; // Never use avatar tags.
        Object m=fromView(v);
        if(m!=null){if(c.msg!=null && c.msg!=m){c.conflict=true;return;}c.msg=m;}
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount() && c.remaining>0 && !c.conflict;i++)scan(g.getChildAt(i),c);}
    }
    private static Object resolve(View row){
        Object holder=row.getTag();
        if(holder!=null && ChatBuildMapping.current().videoHolder.equals(holder.getClass().getName()))return videoMessage(row);
        Object bubble=field(holder,"b");
        if(bubble instanceof View && (!ChatBuildMapping.current().domestic || belongs((View)bubble,row)) && ((View)bubble).getId()==ChatBuildMapping.current().bubble){Object m=fromView(bubble);if(m!=null)return m;}
        Object clickArea=field(holder,"clickArea");
        Object m=ChatBuildMapping.current().domestic && clickArea instanceof View && !belongs((View)clickArea,row)?null:fromView(clickArea);if(m!=null)return m;
        Candidate c=new Candidate();scan(row.findViewById(ChatBuildMapping.current().content),c);
        return c.conflict?null:c.msg;
    }
    private static TextView label(View row){
        // h0.timeTV is confirmed by the probe, including when the native view is GONE.
        Object t=field(row.getTag(),"timeTV");
        if(t instanceof TextView && ((TextView)t).getId()==ChatBuildMapping.current().time && belongs((View)t,row))return (TextView)t;
        if(ChatBuildMapping.current().domestic)return null; // require the verified holder field
        View v=row.findViewById(ChatBuildMapping.current().time);return v instanceof TextView?(TextView)v:null;
    }
    private static boolean belongs(View v,View row){
        for(int n=0;v!=null && n<12;n++){if(v==row)return true;v=v.getParent() instanceof View?(View)v.getParent():null;}return false;
    }

    private static final String AVATAR="com.tencent.mm.ui.chatting.view.ChattingAvatarImageView";
    private static int dp(View v,float n){return Math.round(n*v.getResources().getDisplayMetrics().density);}
    private static View avatar(View row,View content){
        Object a=field(row.getTag(),"avatarIV");
        View v=a instanceof View?(View)a:row.findViewById(ChatBuildMapping.current().avatar);
        if(v==null || v.getId()!=ChatBuildMapping.current().avatar || !AVATAR.equals(v.getClass().getName()) || !belongs(v,content))return null;
        for(View x=v;x!=content;){
            if(x.getVisibility()!=View.VISIBLE)return null;
            if(!(x.getParent() instanceof View))return null;
            x=(View)x.getParent();
        }
        return v;
    }
    private static View mask(View avatar,View content){
        for(View x=avatar;x!=null && x!=content;x=x.getParent() instanceof View?(View)x.getParent():null){
            if(x.getId()==ChatBuildMapping.current().mask)return x;
        }
        return avatar;
    }
    private static final class AvatarLabel extends Drawable {
        final WeakReference<View> row,avatar;
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Rect rect=new Rect();
        String[] lines=new String[0];
        int gap,lineHeight,color;
        AvatarLabel(View r,View a){row=new WeakReference<>(r);avatar=new WeakReference<>(a);paint.setTextAlign(Paint.Align.CENTER);}
        void update(String value,int tint){
            View r=row.get();if(r==null)return;
            lines=ChatTimestampFormat.avatarLines(value);
            color=tint;paint.setColor(color);
            paint.setTextSize(9f*r.getResources().getDisplayMetrics().scaledDensity);
            paint.setTextScaleX(1f);
            Paint.FontMetrics fm=paint.getFontMetrics();lineHeight=(int)Math.ceil(fm.descent-fm.ascent);
            gap=dp(r,2);
            invalidateSelf();
        }
        int space(){return gap+lineHeight*lines.length;}
        @Override public void draw(Canvas canvas){
            View r=row.get(),a=avatar.get();
            if(!(r instanceof ViewGroup) || a==null || !belongs(a,r) || !a.isShown() || a.getWidth()<=0 || a.getHeight()<=0)return;
            rect.set(0,0,a.getWidth(),a.getHeight());
            ((ViewGroup)r).offsetDescendantRectToMyCoords(a,rect);
            if(rect.bottom+space()>r.getHeight() || rect.left<0 || rect.right>r.getWidth())return;
            paint.setColor(color);paint.setTextScaleX(1f);
            float y=rect.bottom+gap-paint.getFontMetrics().ascent;
            float width=Math.max(1,rect.width()-dp(r,2));
            for(String line:lines){
                paint.setTextScaleX(1f);
                float natural=paint.measureText(line);
                if(natural>width)paint.setTextScaleX(width/natural);
                canvas.drawText(line,rect.exactCenterX(),y,paint);y+=lineHeight;
            }
            paint.setTextScaleX(1f);
        }
        @Override public void setAlpha(int alpha){paint.setAlpha(alpha);invalidateSelf();}
        @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
    private static final class AvatarState {
        final WeakReference<TextView> nativeLabel;
        final WeakReference<View> content;
        final AvatarLabel overlay;
        final int originalMin,originalRowMin;
        int appliedMin,appliedRowMin,nativeVisibility;
        boolean hidden,layoutVerified;
        String value;
        AvatarState(View row,View body,View avatar,TextView nativeTime){
            nativeLabel=new WeakReference<>(nativeTime);content=new WeakReference<>(body);
            overlay=new AvatarLabel(row,avatar);originalMin=body.getMinimumHeight();appliedMin=originalMin;
            originalRowMin=row.getMinimumHeight();appliedRowMin=originalRowMin;
            nativeVisibility=nativeTime.getVisibility();
        }
        void hideNative(){TextView t=nativeLabel.get();if(t!=null && t.getVisibility()!=View.GONE){nativeVisibility=t.getVisibility();hidden=true;t.setVisibility(View.GONE);}}
        void reserve(View body,View a){
            View box=mask(a,body);
            ViewGroup.LayoutParams lp=box.getLayoutParams();
            int h=lp!=null && lp.height>0?lp.height:box.getMeasuredHeight();
            if(h<=0)h=dp(body,42);
            int margins=lp instanceof ViewGroup.MarginLayoutParams?Math.max(0,((ViewGroup.MarginLayoutParams)lp).topMargin)+Math.max(0,((ViewGroup.MarginLayoutParams)lp).bottomMargin):0;
            int needed=Math.max(originalMin,body.getPaddingTop()+h+margins+overlay.space()+body.getPaddingBottom());
            // Only a minimum: tall bubbles keep their native height.
            if(body.getMinimumHeight()!=needed)body.setMinimumHeight(needed);
            appliedMin=needed;
        }
        void layout(View row){
            overlay.setBounds(0,0,row.getWidth(),row.getHeight());overlay.invalidateSelf();
            View a=overlay.avatar.get();if(a==null || !belongs(a,row) || a.getHeight()<=0)return;
            Rect rect=new Rect(0,0,a.getWidth(),a.getHeight());((ViewGroup)row).offsetDescendantRectToMyCoords(a,rect);
            int needed=rect.bottom+overlay.space()+dp(row,2);
            if(needed>row.getHeight()){
                // Fallback for native rows whose content container ignores minimum height.
                int next=Math.max(originalRowMin,needed);
                if(row.getMinimumHeight()<next){row.setMinimumHeight(next);appliedRowMin=next;}
                else if(shortLayout++<12)Log.i(TAG,"TIME_LAYOUT_SHORT mode=avatar_below rowHeight="+row.getHeight()+" needed="+needed);
            }else if(!layoutVerified){layoutVerified=true;if(verified++<35)Log.i(TAG,"TIME_LAYOUT_OK mode=avatar_below side="+(rect.centerX()<row.getWidth()/2?"left":"right")+" lines="+overlay.lines.length);}
        }
        void restore(View row){
            row.removeOnLayoutChangeListener(LAYOUT);row.getOverlay().remove(overlay);
            TextView t=nativeLabel.get();if(hidden && t!=null && t.getVisibility()==View.GONE)t.setVisibility(nativeVisibility);
            View body=content.get();if(body!=null && body.getMinimumHeight()==appliedMin && appliedMin!=originalMin)body.setMinimumHeight(originalMin);
            if(row.getMinimumHeight()==appliedRowMin && appliedRowMin!=originalRowMin)row.setMinimumHeight(originalRowMin);
        }
    }
    private static final View.OnLayoutChangeListener LAYOUT=(v,l,t,r,b,ol,ot,or,ob)->{
        AvatarState s=states.get(v);if(s!=null)try{s.layout(v);}catch(Throwable e){restore(v);Log.w(TAG,"TIME_LAYOUT_FAILED kind="+e.getClass().getSimpleName());}
    };
    static void restore(View row){AvatarState s=states.remove(row);if(s!=null)s.restore(row);}
    static void update(View row){
        if(!row(row))return;
        TextView t=label(row);View body=row.findViewById(ChatBuildMapping.current().content);
        Object msg=resolve(row);
        if(msg==null){restore(row);if(missed++<12)Log.i(TAG,"TIME_SKIP reason=no_verified_message");return;}
        View a=body==null?null:avatar(row,body);
        if(t==null || body==null || a==null){restore(row);if(noAvatar++<12)Log.i(TAG,"TIME_SKIP reason=no_verified_avatar_or_label");
            if(ChatBuildMapping.current().domestic && videoType(msg) && cnVideoLayoutMissed++<12)Log.i(TAG,"TIME_VIDEO_SKIP reason=layout label="+(t!=null)+" body="+(body!=null)+" avatar="+(a!=null));
            return;}
        long millis=(Long)field(msg,"field_createTime");String value=format(millis,System.currentTimeMillis());
        AvatarState s=states.get(row);
        if(s!=null && (s.overlay.avatar.get()!=a || s.content.get()!=body || s.nativeLabel.get()!=t)){restore(row);s=null;}
        boolean fresh=s==null;
        if(fresh){s=new AvatarState(row,body,a,t);states.put(row,s);row.getOverlay().add(s.overlay);row.addOnLayoutChangeListener(LAYOUT);}
        boolean changed=fresh || !value.equals(s.value) || s.overlay.color!=t.getCurrentTextColor();
        if(changed){s.value=value;s.overlay.update(value,t.getCurrentTextColor());s.layoutVerified=false;}
        s.reserve(body,a);s.hideNative();
        // Set initial bounds for already laid-out recycled rows. The listener uses actual post-layout coordinates.
        s.overlay.setBounds(0,0,row.getWidth(),row.getHeight());
        if(changed && applied++<35)Log.i(TAG,"TIME_APPLIED type="+field(msg,"field_type")+" direction="+field(msg,"field_isSend")+" mode=avatar_below lines="+s.overlay.lines.length);
        if(changed && videoType(msg) && videoApplied++<20)Log.i(TAG,"TIME_VIDEO_APPLIED type="+field(msg,"field_type")+" direction="+field(msg,"field_isSend"));
    }
    static String format(long millis,long now){return ChatTimestampFormat.format(millis,now);}
    /** D0 bind argument may be a native ViewHolder. Never search outside its fields. */
    static View rowFromArg(Object arg){
        if(arg instanceof View)return row((View)arg)?(View)arg:null;
        if(arg==null)return null;
        String name=arg.getClass().getName();
        if(!name.startsWith("androidx.recyclerview.") && !name.startsWith("com.tencent.mm.") && !name.startsWith("tn5.") && !name.startsWith("wx5."))return null;
        Object item=field(arg,"itemView");if(item instanceof View && row((View)item))return (View)item;
        Object convert=field(arg,"convertView");if(convert instanceof View && row((View)convert))return (View)convert;
        try{for(Class<?> c=arg.getClass();c!=null && c!=Object.class;c=c.getSuperclass())for(Field f:c.getDeclaredFields()){
            if(Modifier.isStatic(f.getModifiers()) || !View.class.isAssignableFrom(f.getType()))continue;
            f.setAccessible(true);Object v=f.get(arg);if(v instanceof View && row((View)v))return (View)v;
        }}catch(Throwable ignored){}return null;
    }
}
