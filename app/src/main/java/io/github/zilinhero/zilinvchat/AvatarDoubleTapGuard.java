package io.github.zilinhero.zilinvchat;

import android.content.SharedPreferences;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewParent;
import java.lang.ref.WeakReference;
import java.util.WeakHashMap;

/** Only native message avatars on the exact PLAY_8080 build; UI thread only. */
final class AvatarDoubleTapGuard {
    static final String KEY="block_avatar_double_tap";
    static final String TAG="ZilinPat";
    static final String AVATAR="com.tencent.mm.ui.chatting.view.ChattingAvatarImageView";

    private static final String HOST="com.tencent.mm.ui.chatting.view.MMChattingListView";
    private static final WeakHashMap<View,State> states=new WeakHashMap<>();
    private static int suppressed;
    private AvatarDoubleTapGuard(){}
    static boolean enabled(SharedPreferences p){return p!=null && p.getBoolean(KEY,false);}
    static boolean target(View v){
        if(v==null || v.getId()!=ChatBuildMapping.current().avatar || !AVATAR.equals(v.getClass().getName()))return false;
        boolean row=false;
        for(ViewParent p=v.getParent();p instanceof View;p=p.getParent()){
            View parent=(View)p;
            if(ChatTimestamp.row(parent))row=true;
            if(HOST.equals(parent.getClass().getName()))return row;
        }
        return false;
    }
    private static final class State {
        WeakReference<Object> tag=new WeakReference<>(null);
        long down=-1,lastUp=-1;
        float downX,downY,upX,upY;
        boolean moved,blocked;
        void clear(){down=-1;lastUp=-1;moved=false;blocked=false;}
    }
    /** Called before dispatch. Returning true consumes the second touch sequence only. */
    static boolean consume(View v,MotionEvent e){
        int action=e.getActionMasked();
        State s=states.get(v);
        if(s!=null && s.blocked && action!=MotionEvent.ACTION_DOWN){
            if(action==MotionEvent.ACTION_UP || action==MotionEvent.ACTION_CANCEL)s.clear();
            return true;
        }
        if(!target(v)){states.remove(v);return false;}
        Object tag=v.getTag();
        if(tag==null){states.remove(v);return false;}
        if(s==null){s=new State();states.put(v,s);}
        if(s.tag.get()!=tag){s.clear();s.tag=new WeakReference<>(tag);}
        ViewConfiguration config=ViewConfiguration.get(v.getContext());
        long time=e.getEventTime();
        switch(action){
            case MotionEvent.ACTION_DOWN:
                s.blocked=false;
                if(e.getPointerCount()==1 && AvatarTapRules.doubleTap(time,s.lastUp,ViewConfiguration.getDoubleTapTimeout(),e.getRawX(),e.getRawY(),s.upX,s.upY,config.getScaledDoubleTapSlop())){
                    s.clear();s.blocked=true;
                    if(suppressed++<40)Log.i(TAG,"PAT_DOUBLE_TAP_BLOCKED mode=avatar_touch second_down=true");
                    return true;
                }
                s.lastUp=-1;s.down=time;s.downX=e.getRawX();s.downY=e.getRawY();s.moved=e.getPointerCount()!=1;
                break;
            case MotionEvent.ACTION_MOVE:
                if(e.getPointerCount()!=1 || !AvatarTapRules.within(e.getRawX(),e.getRawY(),s.downX,s.downY,config.getScaledTouchSlop()))s.moved=true;
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
            case MotionEvent.ACTION_POINTER_UP:
                s.moved=true;s.lastUp=-1;break;
            case MotionEvent.ACTION_UP:
                boolean moved=s.moved || !AvatarTapRules.within(e.getRawX(),e.getRawY(),s.downX,s.downY,config.getScaledTouchSlop());
                if(AvatarTapRules.shortTap(s.down,time,ViewConfiguration.getLongPressTimeout(),moved)){
                    s.lastUp=time;s.upX=e.getRawX();s.upY=e.getRawY();
                }else s.lastUp=-1;
                s.down=-1;break;
            case MotionEvent.ACTION_CANCEL:s.clear();break;
            default:break;
        }
        return false;
    }
    static void unhandled(View v){State s=states.get(v);if(s!=null)s.clear();}
}
