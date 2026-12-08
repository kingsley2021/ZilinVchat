package io.github.zilinhero.zilinvchat;

import android.app.Activity;
import android.app.Application;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.widget.PopupMenu;
import android.widget.Toast;
import java.io.File;
import java.lang.ref.WeakReference;

/** Exact standalone favorite voice detail. Only a user-initiated native play binds a source. */
final class FavoriteVoiceProbe {
    static final String TAG="ZilinFavorite", KEY="favorite_voice_forward";
    static final String DETAIL="com.tencent.mm.plugin.fav.ui.detail.FavoriteVoiceDetailUI";
    static final String VOICE="com.tencent.mm.plugin.fav.ui.FavChatVoiceView";
    static final String CLICK="com.tencent.mm.plugin.fav.ui.y0";
    private static FavoriteVoiceMapping mapping=FavoriteVoiceMapping.PLAY;
    static void configure(FavoriteVoiceMapping value){mapping=value;}
    static boolean domestic(){return mapping.domestic;}
    private static int voiceId(){return mapping.voiceId;}
    private static Application registered;
    private static WeakReference<Activity> foreground=new WeakReference<>(null);
    private static WeakReference<View> bound=new WeakReference<>(null);
    private static WeakReference<View> installed=new WeakReference<>(null);
    private static File source;
    private static long sourceBytes,sourceModified,clickUntil;
    private static boolean ready;
    private static int generation;
    private FavoriteVoiceProbe(){}
    static boolean enabled(SharedPreferences p){return p!=null&&p.getBoolean(KEY,false);}
    static void ready(boolean value){ready=value;Log.i(TAG,"FAV_RELAY_READY enabled="+value);}
    private static boolean main(){return Looper.myLooper()==Looper.getMainLooper();}
    private static boolean detail(Activity a){return a!=null&&!a.isFinishing()&&!a.isDestroyed()&&DETAIL.equals(a.getClass().getName())&&"com.tencent.mm".equals(a.getPackageName());}
    private static boolean exact(Activity a,View v){return detail(a)&&v!=null&&VOICE.equals(v.getClass().getName())&&v.getId()==voiceId()&&a.getWindow()!=null&&v==a.getWindow().getDecorView().findViewById(voiceId())&&v.isAttachedToWindow()&&v.isShown();}
    private static void clear(){bound.clear();source=null;sourceBytes=0;sourceModified=0;clickUntil=0;generation++;}
    static void resume(Activity a){
        if(!main()||a==null||!"com.tencent.mm".equals(a.getPackageName()))return;
        if(registered==null){Application app=a.getApplication();if(app!=null){app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks(){
            public void onActivityCreated(Activity a,Bundle b){}
            public void onActivityStarted(Activity a){}
            public void onActivityResumed(Activity a){resume(a);if(detail(a)&&ready)VoiceRelayNativeForward.onResumed(a);}
            public void onActivityPaused(Activity a){pause(a);}
            public void onActivityStopped(Activity a){pause(a);}
            public void onActivitySaveInstanceState(Activity a,Bundle b){}
            public void onActivityDestroyed(Activity a){pause(a);}
        });registered=app;}}
        if(foreground.get()==a)return;
        clear();foreground=new WeakReference<>(a);
        if(!detail(a)||!ready||a.getWindow()==null)return;
        Log.i(TAG,"FAV_DETAIL_OPEN");
        View root=a.getWindow().getDecorView();
        for(long delay:new long[]{0,250,800,1600})root.postDelayed(()->attach(a),delay);
    }
    private static void pause(Activity a){if(foreground.get()==a){foreground.clear();clear();}}
    private static void attach(Activity a){
        if(foreground.get()!=a||!detail(a)||!ready)return;
        View v=a.getWindow().getDecorView().findViewById(voiceId());
        if(!exact(a,v)||!v.isClickable())return;
        if(installed.get()==v)return;
        if(v.isLongClickable()){Log.i(TAG,"FAV_MENU_SKIP reason=native_long_click");return;}
        v.setOnLongClickListener(view->{try{return menu(a,view);}catch(Throwable t){Log.w(TAG,"FAV_MENU_FAILED kind="+t.getClass().getSimpleName());return false;}});
        installed=new WeakReference<>(v);
        Log.i(TAG,"FAV_MENU_READY mode=detail_long_press");
    }
    /** Called before exact native click listener, not from an arbitrary Activity tap. */
    static void clicked(Object listener,View v){
        Activity a=foreground.get();
        if(!main()||!ready||listener==null||!CLICK.equals(listener.getClass().getName())||!exact(a,v))return;
        if(bound.get()!=v || (domestic()&&source!=null&&!matchesViewPath(v,source)))clear();
        bound=new WeakReference<>(v);clickUntil=SystemClock.uptimeMillis()+1800L;
        Log.i(TAG,"FAV_PLAY_REQUEST");
    }
    static void played(Object controller,Class<?> expectedController,Object path,Object result){
        Activity a=foreground.get();View v=bound.get();
        if(!main()||!ready||!exact(a,v)||clickUntil==0||SystemClock.uptimeMillis()>clickUntil||controller==null||expectedController==null||controller.getClass()!=expectedController||!(path instanceof String)||!Boolean.TRUE.equals(result))return;
        clickUntil=0;
        try{
            File f=new File((String)path);if(!f.isAbsolute())return;
            f=f.getCanonicalFile();
            if(!FavoriteVoiceRules.favoritePath(f.getPath())||!insideApp(a,f)||!f.isFile()||!f.canRead()||!FavoriteVoiceRules.validSize(f.length())){clear();Log.i(TAG,"FAV_SOURCE_SKIP reason=path_or_size");return;}
            if(domestic()&&!matchesViewPath(v,f)){clear();Log.i(TAG,"FAV_SOURCE_SKIP reason=cn_view_path_mismatch");return;}
            source=f;sourceBytes=f.length();sourceModified=f.lastModified();generation++;
            Log.i(TAG,"FAV_SOURCE_BOUND bytes="+sourceBytes+(domestic()?" cnViewPathMatch=true":""));
        }catch(Throwable t){clear();Log.i(TAG,"FAV_SOURCE_SKIP reason=unreadable");}
    }
    /** CN h is an observed String field. Require exact canonical agreement, never use it as a source alone. */
    private static boolean matchesViewPath(View v,File source){
        if(v==null||source==null||!VOICE.equals(v.getClass().getName()))return false;
        try{
            java.lang.reflect.Field field=v.getClass().getDeclaredField("h");
            if(field.getType()!=String.class||java.lang.reflect.Modifier.isStatic(field.getModifiers()))return false;
            field.setAccessible(true);Object value=field.get(v);
            if(!(value instanceof String))return false;
            File file=new File((String)value);
            return file.isAbsolute()&&file.getCanonicalFile().equals(source);
        }catch(Throwable ignored){return false;}
    }
    private static boolean insideApp(Activity a,File f)throws java.io.IOException{
        String p=f.getPath();
        File external=a.getExternalFilesDir(null);
        File[] roots={a.getFilesDir().getParentFile(),external==null?null:external.getParentFile(),a.getExternalCacheDir()};
        for(File root:roots)if(root!=null&&FavoriteVoiceRules.descendant(p,root.getCanonicalPath()))return true;
        return false;
    }
    private static boolean stillSelected(Activity a,View v,File f,int token){
        return ready&&foreground.get()==a&&exact(a,v)&&bound.get()==v&&generation==token&&source==f&&f!=null&&(!domestic()||matchesViewPath(v,f))&&f.isFile()&&f.length()==sourceBytes&&f.lastModified()==sourceModified;
    }
    private static boolean menu(Activity a,View v){
        if(!ready||foreground.get()!=a||!exact(a,v))return false;
        final File f=source;final int token=generation;
        if(!stillSelected(a,v,f,token)){Toast.makeText(a,"请先播放这条收藏语音，再长按转发",Toast.LENGTH_SHORT).show();Log.i(TAG,"FAV_FORWARD_SKIP reason=play_required");return true;}
        PopupMenu popup=new PopupMenu(a,v);popup.getMenu().add(0,1,0,"转发语音");
        popup.setOnMenuItemClickListener(item->{if(item.getItemId()!=1)return false;
            if(!stillSelected(a,v,f,token)){Log.i(TAG,"FAV_FORWARD_SKIP reason=selection_changed");return true;}
            Log.i(TAG,"FAV_FORWARD_REQUEST");
            VoiceRelayNativeForward.openFavorite(a,f,()->stillSelected(a,v,f,token));return true;});
        popup.show();return true;
    }
}
