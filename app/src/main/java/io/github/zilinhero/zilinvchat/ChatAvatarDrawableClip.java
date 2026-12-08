package io.github.zilinhero.zilinvchat;

import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;

/** Supported 8.0.80 builds. Clip the real image draw, not its parent or cached layer. */
final class ChatAvatarDrawableClip {

    private static final String TAG = RoundedAvatar.TAG;

    // All callers are restricted to the main thread. Scope exists only during
    // the original ImageView.onDraw; shared drawables elsewhere are untouched.
    static final class Scope {
        final Drawable drawable;
        final Scope previous;
        final int saved;
        Scope(Drawable d,Scope previous,int saved){this.drawable=d;this.previous=previous;this.saved=saved;}
    }
    private static Scope current;
    private static int viewLogs, drawableLogs, errors;
    private ChatAvatarDrawableClip(){}
    static boolean target(ImageView v){
        if(!AvatarDoubleTapGuard.target(v)||v.getVisibility()!=View.VISIBLE)return false;
        if(!(v.getParent() instanceof View))return false;
        View mask=(View)v.getParent();
        return mask.getId()==ChatBuildMapping.current().mask && "com.tencent.mm.ui.base.MaskLayout".equals(mask.getClass().getName());
    }
    private static boolean clip(Canvas c,float l,float t,float r,float b){
        if(r<=l||b<=t)return false;
        Path p=new Path();float radius=Math.min(r-l,b-t)*.5f;
        p.addRoundRect(l,t,r,b,radius,radius,Path.Direction.CW);
        c.clipPath(p);
        return true;
    }
    static Scope beginView(ImageView v,Canvas c){
        if(!target(v))return null;
        Drawable d=v.getDrawable();
        if(d==null||!ChatBuildMapping.current().drawable.equals(d.getClass().getName()))return null;
        if(v.getWidth()<8||v.getHeight()<8)return null;
        int save=c.save();
        try{
            // Actual ImageView canvas, before ImageView applies its image matrix.
            // Preserve the image's native padding and scale; no View property changes.
            if(!clip(c,v.getPaddingLeft(),v.getPaddingTop(),v.getWidth()-v.getPaddingRight(),v.getHeight()-v.getPaddingBottom())){
                c.restoreToCount(save);return null;
            }
            Scope scope=new Scope(d,current,save);
            current=scope;
            if(viewLogs++<20)Log.i(TAG,"AVATAR_IMAGE_DRAW scope=message mode=onDraw_clip hw="+c.isHardwareAccelerated()+" width="+v.getWidth()+" height="+v.getHeight());
            return scope;
        }catch(Throwable t){c.restoreToCount(save);failure(t);return null;}
    }
    static void endView(Canvas c,Scope scope){
        if(scope==null)return;
        current=scope.previous;
        try{c.restoreToCount(scope.saved);}catch(Throwable t){failure(t);}
    }
    static int beginDrawable(Object d,Canvas c){
        if(current==null||current.drawable!=d||!(d instanceof Drawable))return -1;
        Rect b=((Drawable)d).getBounds();
        if(b.isEmpty())return -1;
        int save=c.save();
        try{
            // The native Drawable receives a transformed canvas: use its actual
            // bounds (72x72 in the trace), NOT the 94x94 View coordinate system.
            if(!clip(c,b.left,b.top,b.right,b.bottom)){c.restoreToCount(save);return -1;}
            if(drawableLogs++<24)Log.i(TAG,"AVATAR_DRAWABLE_CLIP scope=message class="+ChatBuildMapping.current().drawable+" hw="+c.isHardwareAccelerated()+" width="+b.width()+" height="+b.height());
            return save;
        }catch(Throwable t){c.restoreToCount(save);failure(t);return -1;}
    }
    static void endDrawable(Canvas c,int save){
        if(save>=0)try{c.restoreToCount(save);}catch(Throwable t){failure(t);}
    }
    static void failure(Throwable t){if(errors++<8)Log.w(TAG,"AVATAR_IMAGE_CLIP_FAILED kind="+t.getClass().getSimpleName());}
}
