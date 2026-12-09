package io.github.zilinhero.zilinvchat;
public final class SwipeQuoteRulesSelfTest {
    private static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        for(WeChatCompatibility.Adapter a:WeChatCompatibility.Adapter.values())check(SwipeQuoteRules.videoEnabled(a)==(a==WeChatCompatibility.Adapter.PLAY_8080||a==WeChatCompatibility.Adapter.CN_8080||a==WeChatCompatibility.Adapter.OEM_8080));
        check(!SwipeQuoteRules.videoEnabled(null));
        check(SwipeQuoteRules.capture(-30,5));check(!SwipeQuoteRules.capture(40,0));
        check(!SwipeQuoteRules.capture(-23,0));check(!SwipeQuoteRules.capture(-30,25));
        check(SwipeQuoteRules.vertical(-5,20));check(!SwipeQuoteRules.vertical(-40,10));
        check(SwipeQuoteRules.complete(-70,10));check(!SwipeQuoteRules.complete(-63,0));
        check(!SwipeQuoteRules.complete(-80,33));check(!SwipeQuoteRules.complete(80,0));
        check(SwipeQuoteRules.visualOffset(-100)==-12f);
        check(SwipeQuoteRules.visualOffset(20)==0f);
        check(SwipeQuoteRules.visualOffset(-30)==-6f);
        check(SwipeQuoteRules.inBand(100,100,140));
        check(SwipeQuoteRules.inBand(139.9f,100,140));
        check(!SwipeQuoteRules.inBand(140,100,140));
        check(!SwipeQuoteRules.inBand(99.9f,100,140));
        check(!SwipeQuoteRules.inBand(100,100,100));
        check(SwipeQuoteRules.anchor(500,0,30,true)==15f);
        check(SwipeQuoteRules.anchor(-500,0,30,true)==15f);
        check(SwipeQuoteRules.anchor(10,0,30,false)==10f);
        check(SwipeQuoteRules.anchor(30,0,30,false)==15f);
        check(SwipeQuoteRules.anchor(0,12,30,false)==21f);
        check(SwipeQuoteRules.canArm(-64,0,1500));
        check(!SwipeQuoteRules.canArm(-64,0,1501));
        check(!SwipeQuoteRules.canArm(-63,0,400));
        check(!SwipeQuoteRules.invalidMotion(true,-10,40));
        check(!SwipeQuoteRules.invalidMotion(true,5,0));
        check(SwipeQuoteRules.invalidMotion(false,-20,33));
        check(SwipeQuoteRules.invalidMotion(false,5,0));
        check(SwipeQuoteRules.release(true,false,-30,5,600));
        check(SwipeQuoteRules.release(true,false,-64,0,5000));
        check(SwipeQuoteRules.release(true,false,-20,40,5000));
        check(SwipeQuoteRules.release(true,false,5,0,5000));
        check(!SwipeQuoteRules.release(true,true,-100,0,400));
        check(!SwipeQuoteRules.release(false,false,-63,0,400));
        check(!SwipeQuoteRules.release(false,false,-100,0,1501));
        check(SwipeQuoteRules.release(false,false,-65,0,400));
        for(WeChatCompatibility.Adapter a:WeChatCompatibility.Adapter.values())
            check(SwipeQuoteRules.enhanced(a)==(a==WeChatCompatibility.Adapter.PLAY_8080||a==WeChatCompatibility.Adapter.CN_8080||a==WeChatCompatibility.Adapter.OEM_8080));
        check(!SwipeQuoteRules.enhanced(null));
        check(SwipeQuoteRules.quotedType(822083633));
        String emoji="com.tencent.mm.pluginsdk.ui.emoji.RTChattingEmojiView";
        check(SwipeQuoteRules.emojiType(47));
        for(Object type:new Object[]{null,1,3,34,43,49,822083633,"47",47L}){
            check(!SwipeQuoteRules.emojiType(type));
            check(!SwipeQuoteRules.emojiTarget(true,emoji,type));
        }
        for(WeChatCompatibility.Adapter a:WeChatCompatibility.Adapter.values())
            check(SwipeQuoteRules.emojiTarget(SwipeQuoteRules.enhanced(a),emoji,47)==ChatBuildMapping.supports(a));
        check(!SwipeQuoteRules.emojiTarget(false,emoji,47));
        check(!SwipeQuoteRules.emojiTarget(true,"android.widget.ImageView",47));
        check(!SwipeQuoteRules.emojiTarget(true,null,47));
        for(Object type:new Object[]{null,1,3,34,49,1090519089,"822083633"})check(!SwipeQuoteRules.quotedType(type));
        for(boolean left:new boolean[]{false,true})for(boolean right:new boolean[]{false,true}){
            check(SwipeQuoteRules.captureDirection(-30,5,left,right)==(left?-1:0));
            check(SwipeQuoteRules.captureDirection(30,5,left,right)==(right?1:0));
            check(SwipeQuoteRules.captureDirection(10,0,left,right)==0);
            check(SwipeQuoteRules.captureDirection(-30,25,left,right)==0);
            check(SwipeQuoteRules.captureDirection(30,25,left,right)==0);
        }
        for(int direction:new int[]{-1,1}){
            check(SwipeQuoteRules.canArm(SwipeQuoteRules.normalized(direction*64,direction),0,400));
            check(!SwipeQuoteRules.canArm(SwipeQuoteRules.normalized(direction*63,direction),0,400));
            check(!SwipeQuoteRules.canArm(SwipeQuoteRules.normalized(-direction*80,direction),0,400));
            check(SwipeQuoteRules.directionalOffset(direction*100,direction)==direction*12f);
            check(SwipeQuoteRules.directionalOffset(-direction*100,direction)==0f);
            check(SwipeQuoteRules.invalidMotion(false,SwipeQuoteRules.normalized(-direction*20,direction),0));
            check(!SwipeQuoteRules.release(false,true,SwipeQuoteRules.normalized(direction*80,direction),0,400));
            check(SwipeQuoteRules.release(true,false,SwipeQuoteRules.normalized(-direction*10,direction),0,400));
        }
        System.out.println("SwipeQuoteRulesSelfTest OK");
    }
}
