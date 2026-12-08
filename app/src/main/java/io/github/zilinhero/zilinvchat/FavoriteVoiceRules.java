package io.github.zilinhero.zilinvchat;
import java.util.Locale;
final class FavoriteVoiceRules {
    private FavoriteVoiceRules(){}
    static boolean favoritePath(String p){return p!=null&&p.startsWith("/")&&p.toLowerCase(Locale.ROOT).matches(".*/(?:fav|favorite|favdata|favvoice)/[^/].*");}
    static boolean descendant(String p,String root){return p!=null&&root!=null&&!root.isEmpty()&&p.startsWith(root.endsWith("/")?root:root+"/");}
    static boolean validSize(long bytes){return bytes>=16&&bytes<=VoiceSaveRules.MAX_BYTES;}
    static int duration(long bytes,int rate){if(!VoiceWavRules.validRate(rate)||bytes<=0||bytes>VoiceWavRules.MAX_PCM||(bytes&1)!=0)return -1;long ms=(bytes*1000L+rate)/(rate*2L);return ms>=1&&ms<=60000?(int)ms:-1;}
}
