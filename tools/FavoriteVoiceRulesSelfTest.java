package io.github.zilinhero.zilinvchat;
public class FavoriteVoiceRulesSelfTest {
    private static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        check(FavoriteVoiceRules.favoritePath("/data/user/0/com.tencent.mm/MicroMsg/abc/favorite/aa"));
        check(FavoriteVoiceRules.favoritePath("/storage/emulated/0/Android/data/com.tencent.mm/MicroMsg/fav/aa.amr"));
        check(!FavoriteVoiceRules.favoritePath("/data/user/0/com.tencent.mm/MicroMsg/abc/voice2/a"));
        check(!FavoriteVoiceRules.favoritePath("fav/a"));
        check(!FavoriteVoiceRules.favoritePath("/x/favorite"));
        check(FavoriteVoiceRules.descendant("/a/mm/fav/a","/a/mm"));
        check(!FavoriteVoiceRules.descendant("/a/mm-other/fav/a","/a/mm"));
        check(!FavoriteVoiceRules.descendant("/a/mm","/a/mm"));
        check(FavoriteVoiceRules.validSize(16));check(!FavoriteVoiceRules.validSize(15));
        check(!FavoriteVoiceRules.validSize(VoiceSaveRules.MAX_BYTES+1));
        check(FavoriteVoiceRules.duration(1791360,48000)==18660);
        check(FavoriteVoiceRules.duration(363840,24000)==7580);
        check(FavoriteVoiceRules.duration(0,48000)==-1);
        check(FavoriteVoiceRules.duration(17,16000)==-1);
        check(FavoriteVoiceRules.duration(60001*32L,16000)==-1);
        check(FavoriteVoiceRules.duration(32,44100)==-1);
        System.out.println("FavoriteVoiceRulesSelfTest OK");
    }
}
