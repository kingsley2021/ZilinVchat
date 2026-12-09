package io.github.zilinhero.zilinvchat;

/** Pure gesture policy, distances expressed in dp. */
final class SwipeQuoteRules {
    private SwipeQuoteRules(){}
    // Video quote is enabled only on the three exact 8.0.80 build routes.
    static boolean videoEnabled(WeChatCompatibility.Adapter adapter){return adapter==WeChatCompatibility.Adapter.PLAY_8080 || adapter==WeChatCompatibility.Adapter.CN_8080 || adapter==WeChatCompatibility.Adapter.OEM_8080;}
    // Only the three fingerprint-verified 8.0.80 adapters may use the enhanced gestures.
    static boolean enhanced(WeChatCompatibility.Adapter a){return ChatBuildMapping.supports(a);}
    static boolean emojiType(Object type){return Integer.valueOf(47).equals(type);}
    static boolean emojiTarget(boolean enhanced,String cls,Object type){
        return enhanced&&"com.tencent.mm.pluginsdk.ui.emoji.RTChattingEmojiView".equals(cls)&&emojiType(type);
    }
    static boolean quotedType(Object type){return Integer.valueOf(822083633).equals(type);}
    static int captureDirection(float dx,float dy,boolean quote,boolean forward){
        if(quote&&capture(dx,dy))return -1;
        if(forward&&capture(-dx,dy))return 1;
        return 0;
    }
    // Normalize rightward distance into the original leftward policy. The direction is fixed at capture.
    static float normalized(float dx,int direction){return direction==1?-dx:dx;}
    static float directionalOffset(float dx,int direction){return direction==1?-visualOffset(-dx):visualOffset(dx);}
    static boolean inBand(float y,int top,int bottom){return bottom>top&&y>=top&&y<bottom;}
    static float anchor(float value,int start,int end,boolean center){
        if(center||value<start||value>=end)return start+(end-start)/2f;
        return value;
    }
    static float visualOffset(float dx){return Math.max(-12f,Math.min(0f,dx*0.2f));}
    static boolean capture(float dx,float dy){return dx<=-24f && -dx>=1.8f*Math.abs(dy);}
    static boolean vertical(float dx,float dy){return Math.abs(dy)>=12f && Math.abs(dy)>=Math.abs(dx);}
    static boolean complete(float dx,float dy){return dx<=-64f && Math.abs(dy)<=32f && -dx>=1.8f*Math.abs(dy);}
    static boolean canArm(float dx,float dy,long elapsed){return elapsed>=0&&elapsed<=1500L&&complete(dx,dy);}
    static boolean invalidMotion(boolean ready,float dx,float dy){return !ready&&(Math.abs(dy)>32f||dx>0);}
    static boolean release(boolean ready,boolean invalid,float dx,float dy,long elapsed){return !invalid&&(ready||canArm(dx,dy,elapsed));}
}
