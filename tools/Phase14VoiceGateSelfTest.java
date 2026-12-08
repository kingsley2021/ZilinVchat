package io.github.zilinhero.zilinvchat;
public final class Phase14VoiceGateSelfTest {
    static void check(boolean v,String label){if(!v)throw new AssertionError(label);System.out.println("PASS "+label);}
    public static void main(String[] args){
        for(WeChatCompatibility.Adapter a:WeChatCompatibility.Adapter.values()){
            boolean enabled=a==WeChatCompatibility.Adapter.PLAY_8080||a==WeChatCompatibility.Adapter.CN_8080||a==WeChatCompatibility.Adapter.OEM_8080;
            check(VoiceCompatibility.supportsLocalAudio(a)==enabled,"local audio gate "+a);
            if(a==WeChatCompatibility.Adapter.UNKNOWN)continue;
            check(VoiceCompatibility.select(a),"select "+a);
            check(VoiceCompatibility.localAudioEnabled()==enabled,"selected gate "+a);
            check(VoiceCompatibility.current().versionCode==a.versionCode,"native mapping "+a);
        }
        check(!VoiceCompatibility.supportsLocalAudio(null),"null blocked");
        check(VoiceCompatibility.forAdapter(WeChatCompatibility.Adapter.CN_8080)==VoiceCompatibility.forAdapter(WeChatCompatibility.Adapter.OEM_8080),"shared native transport; exact-build local audio gate");
        VoiceCompatibility.select(WeChatCompatibility.Adapter.CN_8080);
        ChatBuildMapping.select(WeChatCompatibility.Adapter.CN_8080);
        VoiceCompatibility cn=VoiceCompatibility.current();
        check(cn.message.equals("com.tencent.mm.storage.f9")&&cn.logic.equals("q71.e1")&&cn.record.equals("q71.d1"),"CN metadata mapping");
        check(cn.playbackPath.equals("t")&&cn.controller.equals("bm.y0")&&cn.popupRoot().equals("ak5.d5"),"CN native voice path/menu");
        check(ChatBuildMapping.current().host==0x7f0a0fc8,"CN WAV chat host");
        VoiceCompatibility.select(WeChatCompatibility.Adapter.OEM_8080);
        check(VoiceCompatibility.localAudioEnabled(),"OEM local audio enabled after CN selection");
        check(VoiceCompatibility.current()==cn,"OEM uses CN native voice mapping");
        check(VoiceCompatibility.select(WeChatCompatibility.Adapter.PLAY_8079),"legacy selected");
        check(!VoiceCompatibility.localAudioEnabled(),"3183 remains legacy after OEM selection");
    }
}
