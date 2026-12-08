package io.github.zilinhero.zilinvchat;

import java.nio.charset.StandardCharsets;

/** No Android dependencies; preserve the source bytes and label the actual codec. */
final class VoiceSaveRules {
    static final long MAX_BYTES=8_388_608L;
    private VoiceSaveRules(){}
    static boolean validKey(String key){return key!=null && key.length()>=6 && key.length()<=180 && !key.contains("..") && key.matches("[A-Za-z0-9_.-]+");}
    static boolean matchesName(String name,String key){
        if(!validKey(key)||name==null)return false;
        int dot=name.lastIndexOf('.');String stem=dot>0?name.substring(0,dot):name;
        return stem.equals(key)||stem.equals("msg_"+key)||name.equals(key)||name.equals("msg_"+key);
    }
    static String extension(byte[] data,int n){
        if(data==null||n<0||n>data.length)return null;
        if(starts(data,n,0,"#!SILK_V3") || (n>0 && (data[0]==2 || data[0]==1) && starts(data,n,1,"#!SILK_V3")))return "silk";
        if(starts(data,n,0,"#!AMR-WB\n"))return "awb";
        if(starts(data,n,0,"#!AMR\n"))return "amr";
        return null;
    }
    static String mime(String ext){return "amr".equals(ext)?"audio/amr":"awb".equals(ext)?"audio/amr-wb":"application/octet-stream";}
    private static boolean starts(byte[] data,int n,int offset,String value){
        if(data==null||n<0||n>data.length)return false;
        byte[] b=value.getBytes(StandardCharsets.US_ASCII);if(n<offset+b.length)return false;
        for(int i=0;i<b.length;i++)if(data[offset+i]!=b[i])return false;
        return true;
    }
}
