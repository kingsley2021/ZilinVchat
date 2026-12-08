package io.github.zilinhero.zilinvchat;
public final class FavoriteVoiceMappingSelfTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        for(WeChatCompatibility.Adapter a:WeChatCompatibility.Adapter.values()){
            FavoriteVoiceMapping m=FavoriteVoiceMapping.forAdapter(a);
            check((m!=null)==(a==WeChatCompatibility.Adapter.PLAY_8080||a==WeChatCompatibility.Adapter.CN_8080||a==WeChatCompatibility.Adapter.OEM_8080));
            if(m!=null)check(m.domestic==(a==WeChatCompatibility.Adapter.CN_8080||a==WeChatCompatibility.Adapter.OEM_8080));
        }
        check(FavoriteVoiceMapping.forAdapter(null)==null);
        check(FavoriteVoiceMapping.forAdapter(WeChatCompatibility.Adapter.OEM_8080)==FavoriteVoiceMapping.CN);
        check(FavoriteVoiceMapping.PLAY.voiceId==0x7f0a200e&&FavoriteVoiceMapping.PLAY.playerCandidate.equals("an.x"));
        check(FavoriteVoiceMapping.CN.voiceId==0x7f0a2017&&FavoriteVoiceMapping.CN.playerCandidate.equals("am.x"));
        System.out.println("FavoriteVoiceMappingSelfTest OK");
    }
}
