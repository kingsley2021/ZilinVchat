package io.github.zilinhero.zilinvchat;

import java.util.regex.Pattern;

/** Only explicit original-image actions, not generic image or download buttons. */
final class AutoOriginalRules {
    private AutoOriginalRules() {}
    private static final Pattern LABEL=Pattern.compile("^(?:查看原图|View Original(?: Image)?)(?:\\s*(?:[（(]\\s*)?\\d+(?:\\.\\d+)?\\s*(?:[KMG]B?|B|字节)(?:\\s*[）)])?)?$",Pattern.CASE_INSENSITIVE);
    static boolean matches(CharSequence text) {
        return text!=null && text.length()<=64 && LABEL.matcher(text.toString().trim()).matches();
    }
    // Only used after the CN build's exact gallery button and wrapper were verified.
    private static final Pattern CN_LABEL=Pattern.compile("^(?:查看原图|查看原圖|查看原始图片|查看原始圖片|下载原图|下載原圖|原图|原圖|View Original(?: Image)?|Download Original(?: Image)?)(?:\\s*(?:[:：]\\s*)?(?:[（(]\\s*)?\\d+(?:\\.\\d+)?\\s*(?:[KMG](?:I?B)?|B|字节|字節|兆)(?:\\s*[）)])?)?$",Pattern.CASE_INSENSITIVE);
    static boolean matchesDomestic(CharSequence text){
        if(text==null||text.length()>64)return false;
        String normalized=java.text.Normalizer.normalize(text,java.text.Normalizer.Form.NFKC)
                .replaceAll("[\\u200B-\\u200F\\u202A-\\u202E\\u2060-\\u2069\\uFEFF]", "")
                .replaceAll("[\\p{Z}\\s]+", " ").trim();
        return CN_LABEL.matcher(normalized).matches();
    }
    static boolean matches(CharSequence text,boolean domestic){return domestic?matchesDomestic(text):matches(text);}
    static boolean host(String name){return "com.tencent.mm.ui.LauncherUI".equals(name)||"com.tencent.mm.ui.chatting.gallery.ImageGalleryUI".equals(name);}
    static boolean horizontal(float dx,float dy,float density){return density>0 && Math.abs(dx)>=64*density&&Math.abs(dx)>1.5f*Math.abs(dy);}
    static boolean rearmUnknown(long now,long absent,long attempt,long swipe,boolean changedButton){
        return absent>=0&&attempt>=0&&now-absent>=700L&&(changedButton||swipe>attempt&&now-swipe<=5000L);
    }
    static boolean rearmAfterSwipe(long now,long attempt,long swipe,boolean absent,boolean changedButton,boolean changedLabel){
        return attempt>=0&&swipe>attempt&&now>=swipe&&now-swipe<=5000L&&(absent||changedButton||changedLabel);
    }
    static boolean uniqueAction(int count,boolean exhausted){return count==1&&!exhausted;}
    static boolean newPage(Integer index,java.util.Set<Integer> attempted){return index!=null&&index>=0&&!attempted.contains(index);}
    static long confirmMs(boolean domestic){return domestic?80L:350L;}
    static boolean stable(long now,long since){return stable(now,since,false);}
    static boolean stable(long now,long since,boolean domestic){return since>=0 && now-since>=confirmMs(domestic);}
}
