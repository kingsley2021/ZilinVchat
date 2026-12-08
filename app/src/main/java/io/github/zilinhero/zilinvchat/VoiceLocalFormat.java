package io.github.zilinhero.zilinvchat;

import java.io.*;
import java.nio.charset.StandardCharsets;

/** Recognize known envelopes; raw AMR requires a complete, unique frame walk and matching duration. */
final class VoiceLocalFormat {
    private VoiceLocalFormat(){}
    private static final int[] NB={95,103,118,134,148,159,204,244,39,-1,-1,-1,-1,-1,-1,0};
    private static final int[] WB={132,177,253,285,317,365,397,461,477,40,-1,-1,-1,-1,0,0};
    static String detect(File file,int durationMs)throws IOException{
        if(file==null||!file.isFile()||!file.canRead()||file.length()<16||file.length()>VoiceSaveRules.MAX_BYTES)return null;
        byte[] h=new byte[16];int n=0;try(InputStream in=new FileInputStream(file)){while(n<h.length){int r=in.read(h,n,h.length-n);if(r<=0)break;n+=r;}}
        if(WechatOpusRaw.hasMagic(h,n)){
            try{WechatOpusRaw.inspect(file);return "opus_raw";}catch(IOException invalid){return null;}
        }
        String explicit=VoiceSaveRules.extension(h,n);
        if(explicit!=null)return explicit;
        // Do not guess raw audio with no independent native duration.
        if(durationMs<60||durationMs>60000)return null;
        int nb=frames(file,NB),wb=frames(file,WB);
        boolean a=durationMatches(nb,durationMs),b=durationMatches(wb,durationMs);
        return a==b?null:a?"raw_amr":"raw_awb";
    }
    static boolean durationMatches(int frames,int ms){
        return frames>=3&&ms>=60&&ms<=60000&&Math.abs(frames*20L-ms)<=Math.max(240,ms/10);
    }
    static int frames(File f,int[] bits)throws IOException{
        try(InputStream in=new BufferedInputStream(new FileInputStream(f))){return frames(in,bits);}
    }
    static int frames(InputStream in,boolean wide)throws IOException{return frames(in,wide?WB:NB);}
    private static int frames(InputStream in,int[] bits)throws IOException{
        int count=0,speech=0,h;
        while((h=in.read())!=-1){
            if((h&0x83)!=0||++count>3300)return -1; // single-frame storage TOC: F and padding bits zero
            int ft=(h>>>3)&15,n=bits[ft];if(n<0)return -1;
            if(n>40&&(h&4)!=0)speech++;
            int last=0;for(int i=0;i<(n+7)/8;i++){last=in.read();if(last<0)return -1;}
            int pad=(8-n%8)%8;if(pad!=0&&(last&((1<<pad)-1))!=0)return -1;
        }
        return speech>=1?count:-1;
    }
    static String base(String codec){return "raw_amr".equals(codec)?"amr":"raw_awb".equals(codec)?"awb":codec;}
    static boolean raw(String codec){return "raw_amr".equals(codec)||"raw_awb".equals(codec);}
    static void amrHeader(OutputStream out,String codec)throws IOException{out.write(("awb".equals(base(codec))?"#!AMR-WB\n":"#!AMR\n").getBytes(StandardCharsets.US_ASCII));}
    // Only expose a bounded ASCII container token, never a raw payload dump.
    static String headerToken(byte[] h,int n){
        if(h==null||n<=0||n>h.length)return "none";
        int start=(h[0]==1||h[0]==2)?1:0;
        if(start>=n||h[start]!='#')return "none";
        StringBuilder token=new StringBuilder();
        for(int i=start;i<n&&i<start+16;i++){
            int c=h[i]&255;
            if(c=='#'||c=='!'||c=='_'||c=='-'||c=='.'||(c>='A'&&c<='Z')||(c>='a'&&c<='z')||(c>='0'&&c<='9'))token.append((char)c);
            else break;
        }
        return token.length()==0?"none":token.toString();
    }
    static String summary(File file,int durationMs){
        if(file==null)return "file=missing";
        try(InputStream in=new FileInputStream(file)){
            byte[] h=new byte[32];int n=in.read(h);if(n<=0)return "file=empty";
            String s=new String(h,0,n,StandardCharsets.ISO_8859_1);
            return "bytes="+file.length()+" firstByte="+(h[0]&255)+" silkMagicOffset="+s.indexOf("#!SILK_V3")+" amrMagicOffset="+s.indexOf("#!AMR")+" headerToken="+headerToken(h,n)+" durationMs="+durationMs;
        }catch(Exception e){return "file=unreadable";}
    }
}
