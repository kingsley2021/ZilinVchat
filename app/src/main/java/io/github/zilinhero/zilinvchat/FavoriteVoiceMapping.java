package io.github.zilinhero.zilinvchat;

/** Exact favorite UI mapping; CN runtime verified, OEM signature checked and awaiting runtime acceptance. */
final class FavoriteVoiceMapping {
    final boolean domestic;
    final int voiceId;
    final String playerCandidate;
    private FavoriteVoiceMapping(boolean domestic,int voiceId,String playerCandidate){this.domestic=domestic;this.voiceId=voiceId;this.playerCandidate=playerCandidate;}
    static final FavoriteVoiceMapping PLAY=new FavoriteVoiceMapping(false,0x7f0a200e,"an.x");
    static final FavoriteVoiceMapping CN=new FavoriteVoiceMapping(true,0x7f0a2017,"am.x");
    static FavoriteVoiceMapping forAdapter(WeChatCompatibility.Adapter a){
        if(a==WeChatCompatibility.Adapter.PLAY_8080)return PLAY;
        if(a==WeChatCompatibility.Adapter.CN_8080 || a==WeChatCompatibility.Adapter.OEM_8080)return CN;
        return null;
    }
}
