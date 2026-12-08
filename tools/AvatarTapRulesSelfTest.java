package io.github.zilinhero.zilinvchat;
public final class AvatarTapRulesSelfTest {
    private static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        check(AvatarTapRules.doubleTap(1150,1000,300,10,10,10,10,20));
        check(AvatarTapRules.doubleTap(1300,1000,300,10,10,10,10,20));
        check(!AvatarTapRules.doubleTap(1301,1000,300,10,10,10,10,20));
        check(!AvatarTapRules.doubleTap(999,1000,300,10,10,10,10,20));
        check(!AvatarTapRules.doubleTap(1000,-1,300,10,10,10,10,20));
        check(!AvatarTapRules.doubleTap(1100,1000,300,40,40,10,10,20));
        check(AvatarTapRules.shortTap(100,200,500,false));
        check(!AvatarTapRules.shortTap(100,600,500,false));
        check(!AvatarTapRules.shortTap(100,200,500,true));
        check(!AvatarTapRules.shortTap(-1,200,500,false));
        System.out.println("AvatarTapRulesSelfTest PASS");
    }
}
