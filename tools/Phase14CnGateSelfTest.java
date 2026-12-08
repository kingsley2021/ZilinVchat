package io.github.zilinhero.zilinvchat;
public final class Phase14CnGateSelfTest {
    private static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);System.out.println("PASS "+name);}
    public static void main(String[] args){
        for(var a:WeChatCompatibility.Adapter.values()){
            if(a!=WeChatCompatibility.Adapter.UNKNOWN)check(WeChatCompatibility.resolve(a.fingerprint,a.versionName,a.versionCode)==a,"registered identity "+a);
        }
        check(!Phase14CnGate.roundedList(3183),"3183 not extended");
        check(Phase14CnGate.roundedList(3202),"3202 unchanged");
        check(Phase14CnGate.roundedList(3220),"3220 mapped avatar candidate");
        check(!Phase14CnGate.roundedList(-1),"unknown not extended");
        var cn=ChatListCompatibility.forAdapter(WeChatCompatibility.Adapter.CN_8080);
        var oem=ChatListCompatibility.forAdapter(WeChatCompatibility.Adapter.OEM_8080);
        check(cn.avatar==0x7f0a06fc && cn.avatar==oem.avatar && cn.row==oem.row && cn.list==oem.list,"existing CN/OEM list mapping");
        check(!WeChatCompatibility.Adapter.CN_8080.fingerprint.equals(WeChatCompatibility.Adapter.OEM_8080.fingerprint),"separate fingerprints");
        check(WeChatCompatibility.routeFor(WeChatCompatibility.Adapter.PLAY_8079)==WeChatCompatibility.Route.LEGACY_3183,"legacy route retained");
    }
}
