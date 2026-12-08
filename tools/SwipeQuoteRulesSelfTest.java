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
        System.out.println("SwipeQuoteRulesSelfTest OK");
    }
}
