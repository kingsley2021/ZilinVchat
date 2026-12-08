package io.github.zilinhero.zilinvchat;
import java.io.*;
import java.nio.file.*;
import java.util.Arrays;

public final class WechatOpusRawSelfTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    static byte[] raw(byte[]... packets)throws IOException{
        ByteArrayOutputStream b=new ByteArrayOutputStream();b.write(WechatOpusRaw.MAGIC);b.write(new byte[]{2,1,0});
        for(byte[] p:packets){b.write(p.length&255);b.write(p.length>>>8);b.write(p);}return b.toByteArray();
    }
    static void reject(byte[] bytes)throws Exception{try{WechatOpusRaw.convert(new ByteArrayInputStream(bytes),null);throw new AssertionError("accepted invalid input");}catch(IOException expected){}}
    static long le(byte[] a,int off,int n){long v=0;for(int i=0;i<n;i++)v|=(long)(a[off+i]&255)<<(8*i);return v;}
    public static void main(String[] args)throws Exception{
        if(args.length==2){WechatOpusRaw.Info i=WechatOpusRaw.wrap(new File(args[0]),new File(args[1]));System.out.println("packets="+i.packets+" durationMs="+i.durationMs());return;}
        byte[] p={(byte)0xf8,(byte)0xff,(byte)0xfe};byte[] r=raw(p,p,p);
        ByteArrayOutputStream ogg=new ByteArrayOutputStream();WechatOpusRaw.Info info=WechatOpusRaw.convert(new ByteArrayInputStream(r),ogg);
        check(info.packets==3&&info.sourceRate==16000&&info.durationMs()==60);
        byte[] all=ogg.toByteArray();int off=0,seq=0;while(off<all.length){check(new String(all,off,4,java.nio.charset.StandardCharsets.US_ASCII).equals("OggS"));int n=all[off+26]&255,len=27+n;for(int k=0;k<n;k++)len+=all[off+27+k]&255;byte[] page=Arrays.copyOfRange(all,off,off+len);long crc=le(page,22,4);Arrays.fill(page,22,26,(byte)0);check(Integer.toUnsignedLong(WechatOpusRaw.crc(page))==crc);check(le(page,18,4)==seq);if(seq==0)check(page[5]==2);if(seq==4)check(page[5]==4&&le(page,6,8)==2880);off+=len;seq++;}check(seq==5&&off==all.length);
        reject(Arrays.copyOf(r,r.length-1));reject(raw(new byte[0]));reject(raw());byte[] bad=r.clone();bad[14]=2;reject(bad);reject(raw(new byte[]{(byte)0xfb,0}));
        check(WechatOpusRaw.packetSamples48(new byte[]{(byte)0x98})==960);check(WechatOpusRaw.packetSamples48(new byte[]{0x18})==2880);
        Path f=Files.createTempFile("opus-test-",".amr"),dst=Files.createTempFile("pcm-test-",".pcm");try{Files.write(f,r);check("opus_raw".equals(VoiceLocalFormat.detect(f.toFile(),60)));Files.write(f,Arrays.copyOf(r,r.length-1));check(VoiceLocalFormat.detect(f.toFile(),60)==null);Files.write(f,new byte[]{0,0,2,0,4,0,6,0});VoicePcmRate.to24k(f.toFile(),48000,dst.toFile());check(Arrays.equals(Files.readAllBytes(dst),new byte[]{1,0,5,0}));VoicePcmRate.to24k(f.toFile(),12000,dst.toFile());check(Files.size(dst)==16);}finally{Files.deleteIfExists(f);Files.deleteIfExists(dst);}
        ByteArrayOutputStream wav=new ByteArrayOutputStream();VoiceWavRules.header(wav,48000,96000);check(le(wav.toByteArray(),24,4)==48000);
        System.out.println("WechatOpusRawSelfTest PASS");
    }
}
