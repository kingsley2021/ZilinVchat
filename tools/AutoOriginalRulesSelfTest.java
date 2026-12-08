package io.github.zilinhero.zilinvchat;
public final class AutoOriginalRulesSelfTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        for(String s:new String[]{"查看原图","查看原图(1.2MB)","查看原图（768KB）","查看原图 2.3M","View Original","View Original Image (2 MB)"})check(AutoOriginalRules.matches(s));
        for(String s:new String[]{"原图","发送原图","下载","正在下载原图","查看原图失败","查看原图 50%","保存原图","查看视频","查看原图设置","高清图片"})check(!AutoOriginalRules.matches(s));
        for(String s:new String[]{"原图 1MB","原图（2.1M）","查看原圖 (2MB)","下载原图 768 KB","下載原圖","原图","查看\u200b原图","查看原图（１．２ＭＢ）","查看原图\u00a01.2 MiB","Download Original (1MB)"})check(AutoOriginalRules.matchesDomestic(s));
        for(String s:new String[]{"发送原图","正在下载原图","下载原图中","下载原图失败","查看原图 50%","原图已下载","保存原图","取消下载","重试","原图设置","查看视频","1MB",""})check(!AutoOriginalRules.matchesDomestic(s));
        check(!AutoOriginalRules.matchesDomestic(null));check(!AutoOriginalRules.matches("原图 1MB",false));check(AutoOriginalRules.matches("原图 1MB",true));
        check(!AutoOriginalRules.matches(null));check(!AutoOriginalRules.stable(349,0));check(AutoOriginalRules.stable(350,0));check(!AutoOriginalRules.stable(1000,-1));
        check(AutoOriginalRules.confirmMs(true)==80L);check(AutoOriginalRules.confirmMs(false)==350L);
        check(!AutoOriginalRules.stable(79,0,true));check(AutoOriginalRules.stable(80,0,true));
        check(!AutoOriginalRules.stable(80,0,false));check(!AutoOriginalRules.stable(100,-1,true));
        check(AutoOriginalRules.host("com.tencent.mm.ui.LauncherUI"));
        check(AutoOriginalRules.host("com.tencent.mm.ui.chatting.gallery.ImageGalleryUI"));
        check(!AutoOriginalRules.host("com.tencent.mm.plugin.gallery.ui.AlbumPreviewUI"));
        check(AutoOriginalRules.horizontal(-150,20,2));check(!AutoOriginalRules.horizontal(-150,140,2));
        check(!AutoOriginalRules.rearmUnknown(2000,-1,1000,1500,true));
        check(!AutoOriginalRules.rearmUnknown(2000,1700,1000,1500,true));
        check(!AutoOriginalRules.rearmUnknown(2000,1100,1000,900,false));
        check(AutoOriginalRules.rearmUnknown(2000,1100,1000,1500,false));
        check(AutoOriginalRules.rearmUnknown(2000,1100,1000,-1,true));
        check(AutoOriginalRules.rearmAfterSwipe(2000,1000,1500,true,false,false));
        check(AutoOriginalRules.rearmAfterSwipe(2000,1000,1500,false,true,false));
        check(AutoOriginalRules.rearmAfterSwipe(2000,1000,1500,false,false,true));
        check(!AutoOriginalRules.rearmAfterSwipe(2000,1000,1500,false,false,false));
        check(!AutoOriginalRules.rearmAfterSwipe(2000,1000,900,true,true,true));
        check(!AutoOriginalRules.rearmAfterSwipe(8000,1000,1500,true,true,true));
        check(!AutoOriginalRules.rearmAfterSwipe(1400,1000,1500,true,false,false));
        check(AutoOriginalRules.uniqueAction(1,false));check(!AutoOriginalRules.uniqueAction(0,false));
        check(!AutoOriginalRules.uniqueAction(2,false));check(!AutoOriginalRules.uniqueAction(1,true));
        java.util.Set<Integer> attempted=new java.util.HashSet<>();attempted.add(100000);
        check(!AutoOriginalRules.newPage(100000,attempted));check(AutoOriginalRules.newPage(100001,attempted));
        check(!AutoOriginalRules.newPage(null,attempted));check(!AutoOriginalRules.newPage(-1,attempted));
        attempted.add(100001);check(!AutoOriginalRules.newPage(100001,attempted));
        check(AutoOriginalRules.newPage(99999,attempted));
        System.out.println("AutoOriginalRulesSelfTest OK");
    }
}
