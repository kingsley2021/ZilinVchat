package io.github.zilinhero.zilinvchat;

import android.content.SharedPreferences;

/** Immutable startup snapshot. Keep the original exact-time key for upgrades. */
final class ChatTimestampSettings {
    static final String EXACT="chat_exact_timestamp", NATIVE="chat_native_timestamp", SECONDS="chat_timestamp_seconds",
            TOP="chat_timestamp_top", LEVEL="chat_timestamp_level";
    final boolean exact,nativeTime,seconds,top,legacy;
    final int level;
    private ChatTimestampSettings(boolean exact,boolean nativeTime,boolean seconds,boolean top,int level,boolean legacy){
        this.exact=exact;this.nativeTime=nativeTime;this.seconds=seconds;this.top=top;
        this.level=ChatTimestampStyle.level(level);this.legacy=legacy;
    }
    static ChatTimestampSettings read(SharedPreferences p,boolean legacy){
        boolean exact=p!=null && p.getBoolean(EXACT,false);
        // Legacy snapshot retained for isolated compatibility tests; 8.0.80 uses custom settings.
        if(legacy)return new ChatTimestampSettings(exact,!exact,true,false,0,true);
        if(p==null)return new ChatTimestampSettings(false,true,true,false,0,false);
        return new ChatTimestampSettings(exact,p.getBoolean(NATIVE,true),p.getBoolean(SECONDS,true),
                p.getBoolean(TOP,false),p.getInt(LEVEL,0),false);
    }
    boolean needsHook(){return exact || !nativeTime;}
    static void mirror(SharedPreferences local,SharedPreferences.Editor remote){
        ChatTimestampSettings s=read(local,false);
        remote.putBoolean(EXACT,s.exact).putBoolean(NATIVE,s.nativeTime)
                .putBoolean(SECONDS,s.seconds).putBoolean(TOP,s.top).putInt(LEVEL,s.level);
    }
    int tint(boolean night,int nativeColor){return legacy?nativeColor:ChatTimestampStyle.color(night,level);}
}
