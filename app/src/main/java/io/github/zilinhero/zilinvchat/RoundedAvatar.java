package io.github.zilinhero.zilinvchat;

import android.content.SharedPreferences;
import android.graphics.Outline;
import android.util.Log;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.ImageView;
import java.util.WeakHashMap;

/** Visual clipping only; no image replacement, reparenting, or touch interception. */
final class RoundedAvatar {
    static final String KEY="rounded_avatar";
    static final String TAG="ZilinAvatar";
    private static final WeakHashMap<View,Original> originals=new WeakHashMap<>();
    private static int messageLogs,listLogs;
    private static final ViewOutlineProvider OUTLINE=new ViewOutlineProvider(){
        @Override public void getOutline(View view,Outline outline){
            int w=view.getWidth(),h=view.getHeight();
            if(w<=0 || h<=0){outline.setEmpty();return;}
            outline.setRoundRect(0,0,w,h,Math.min(w,h)*0.5f);
        }
    };
    private static final class Original {
        final ViewOutlineProvider provider;
        final boolean clip;
        Original(View v){provider=v.getOutlineProvider();clip=v.getClipToOutline();}
    }
    private RoundedAvatar(){}
    static boolean enabled(SharedPreferences p){return p!=null && p.getBoolean(KEY,false);}
    static void listAvatar(View v){if(v instanceof ImageView)apply(v,false);}
    private static void apply(View v,boolean message){
        if(v.getOutlineProvider()==OUTLINE && v.getClipToOutline())return;
        if(v.getOutlineProvider()!=OUTLINE || !originals.containsKey(v))originals.put(v,new Original(v));
        v.setOutlineProvider(OUTLINE);
        v.setClipToOutline(true);
        v.invalidateOutline();
        if(message ? messageLogs++<20 : listLogs++<20)
            Log.i(TAG,"AVATAR_APPLIED scope="+(message?"message":"conversation")+" mode="+(message?"mask_outline":"outline")+" radius=50pct");
    }
    static void restore(View v){
        if(v==null)return;
        Original old=originals.remove(v);
        if(old==null || v.getOutlineProvider()!=OUTLINE)return;
        v.setOutlineProvider(old.provider);
        v.setClipToOutline(old.clip);
        v.invalidateOutline();
    }
}
