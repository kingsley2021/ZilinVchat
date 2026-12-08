package io.github.zilinhero.zilinvchat;
import java.io.*;
/** Forwarding only: adapt platform Opus PCM to a SILK-supported rate. WAV stays at decoded rate. */
final class VoicePcmRate {
    private VoicePcmRate(){}
    static void to24k(File src,int rate,File dst)throws IOException{
        if((rate!=48000&&rate!=12000)||src.length()<=0||src.length()>VoiceWavRules.MAX_PCM||(src.length()&1)!=0)throw new IOException("pcm_rate_input");
        try(InputStream in=new BufferedInputStream(new FileInputStream(src));OutputStream out=new BufferedOutputStream(new FileOutputStream(dst))){
            long written=0;int a;
            while((a=read(in))!=Integer.MIN_VALUE){
                if(rate==48000){int b=read(in);if(b==Integer.MIN_VALUE)b=a;write(out,(a+b)/2);written+=2;}
                else{write(out,a);write(out,a);written+=4;}
                if(written>VoiceWavRules.MAX_PCM)throw new IOException("pcm_rate_limit");
            }
        }
    }
    /** The raw Opus source has 16 kHz audio, although Android returns 48 kHz PCM. */
    static void to16k(File src,int rate,File dst)throws IOException{
        if(rate!=48000||src.equals(dst)||src.length()<=0||src.length()>VoiceWavRules.MAX_PCM||(src.length()&1)!=0)throw new IOException("pcm_rate_input");
        try(InputStream in=new BufferedInputStream(new FileInputStream(src));OutputStream out=new BufferedOutputStream(new FileOutputStream(dst))){
            int a;long written=0;
            while((a=read(in))!=Integer.MIN_VALUE){
                int b=read(in),c=b==Integer.MIN_VALUE?Integer.MIN_VALUE:read(in);
                if(b==Integer.MIN_VALUE)b=a;
                if(c==Integer.MIN_VALUE)c=b;
                write(out,(a+b+c)/3);written+=2;
                if(written>VoiceWavRules.MAX_PCM)throw new IOException("pcm_rate_limit");
            }
        }
    }
    /** A basic level check against accidentally encoded silence. No sample data is logged. */
    static double rms(File pcm)throws IOException{
        long n=0;double squares=0;
        if(pcm.length()<=0||pcm.length()>VoiceWavRules.MAX_PCM||(pcm.length()&1)!=0)throw new IOException("invalid_pcm");
        try(InputStream in=new BufferedInputStream(new FileInputStream(pcm))){
            int x;while((x=read(in))!=Integer.MIN_VALUE){squares+=(double)x*x;n++;}
        }
        if(n==0)throw new IOException("empty_pcm");
        return Math.sqrt(squares/n);
    }
    private static int read(InputStream in)throws IOException{int a=in.read();if(a<0)return Integer.MIN_VALUE;int b=in.read();if(b<0)throw new EOFException("pcm_rate_truncated");return (short)(a|(b<<8));}
    private static void write(OutputStream out,int sample)throws IOException{out.write(sample&255);out.write((sample>>>8)&255);}
}
