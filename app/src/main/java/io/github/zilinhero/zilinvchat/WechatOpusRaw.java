package io.github.zilinhero.zilinvchat;

import java.io.*;
import java.nio.charset.StandardCharsets;

/** WeChat raw Opus v1 -> Ogg Opus. No audio decoding or Android dependency here. */
final class WechatOpusRaw {
    static final byte[] MAGIC="#!OPUS_RAW_V1".getBytes(StandardCharsets.US_ASCII);
    private static final int[] RATES={8000,12000,16000,24000,48000};
    private static final int MAX_PACKET=65024, MAX_PACKETS=15000;
    private static final long MAX_SAMPLES=VoiceWavRules.MAX_PCM/2;
    private WechatOpusRaw(){}
    static boolean hasMagic(byte[] h,int n){
        if(h==null||n<MAGIC.length||n>h.length)return false;
        for(int i=0;i<MAGIC.length;i++)if(h[i]!=MAGIC[i])return false;
        return true;
    }
    static final class Info {
        final int sourceRate,packets; final long samples48;
        Info(int rate,int packets,long samples){sourceRate=rate;this.packets=packets;samples48=samples;}
        long durationMs(){return samples48/48;}
    }
    static Info inspect(File f)throws IOException{try(InputStream in=new BufferedInputStream(new FileInputStream(f))){return convert(in,null);}}
    static Info wrap(File f,File ogg)throws IOException{
        try(InputStream in=new BufferedInputStream(new FileInputStream(f));OutputStream out=new BufferedOutputStream(new FileOutputStream(ogg))){return convert(in,out);}
    }
    static Info convert(InputStream in,OutputStream out)throws IOException{
        for(byte b:MAGIC)if(in.read()!=(b&255))throw new IOException("opus_magic");
        int rate=in.read(),channels=in.read(),reserved=in.read();
        if(rate<0||rate>=RATES.length||channels!=1||reserved!=0)throw new IOException("opus_header");
        int seq=0,packets=0;long samples=0;
        if(out!=null){page(out,head(RATES[rate]),2,0,seq++);page(out,tags(),0,0,seq++);}
        byte[] packet=packet(in);
        while(packet!=null){
            if(++packets>MAX_PACKETS)throw new IOException("opus_packet_limit");
            samples+=packetSamples48(packet);if(samples>MAX_SAMPLES)throw new IOException("opus_duration_limit");
            byte[] next=packet(in);if(out!=null)page(out,packet,next==null?4:0,samples,seq++);packet=next;
        }
        if(packets==0||samples<=0)throw new IOException("opus_empty");
        return new Info(RATES[rate],packets,samples);
    }
    private static byte[] packet(InputStream in)throws IOException{
        int a=in.read();if(a<0)return null;int b=in.read();if(b<0)throw new EOFException("opus_length");
        int n=a|(b<<8);
        // Zero length signals lost data; without a verified duration/PLC contract do not fabricate audio.
        if(n==0)throw new IOException("opus_loss_packet");
        if(n>MAX_PACKET)throw new IOException("opus_packet_size");
        byte[] p=new byte[n];int off=0;while(off<n){int r=in.read(p,off,n-off);if(r<=0)throw new EOFException("opus_packet");off+=r;}return p;
    }
    static int packetSamples48(byte[] p)throws IOException{
        if(p.length==0)throw new IOException("opus_toc");
        int toc=p[0]&255,config=toc>>>3,code=toc&3;
        int per=config>=16?120<<(config&3):config>=12?480<<(config&1):(config&3)==3?2880:480<<(config&3);
        int count=code==0?1:code==3?(p.length>=2?p[1]&63:0):2;
        if(count<1||count*per>5760)throw new IOException("opus_toc_duration");
        return count*per;
    }
    private static byte[] head(int rate)throws IOException{
        ByteArrayOutputStream b=new ByteArrayOutputStream();b.write("OpusHead".getBytes(StandardCharsets.US_ASCII));b.write(1);b.write(1);le(b,0,2);le(b,rate,4);le(b,0,2);b.write(0);return b.toByteArray();
    }
    private static byte[] tags()throws IOException{
        ByteArrayOutputStream b=new ByteArrayOutputStream();b.write("OpusTags".getBytes(StandardCharsets.US_ASCII));byte[] vendor="ZilinVchat".getBytes(StandardCharsets.US_ASCII);le(b,vendor.length,4);b.write(vendor);le(b,0,4);return b.toByteArray();
    }
    private static void page(OutputStream out,byte[] packet,int flags,long granule,int seq)throws IOException{
        ByteArrayOutputStream b=new ByteArrayOutputStream();b.write("OggS".getBytes(StandardCharsets.US_ASCII));b.write(0);b.write(flags);le(b,granule,8);le(b,0x5a564f50,4);le(b,seq,4);le(b,0,4);
        int segments=packet.length/255+1;if(segments>255)throw new IOException("opus_lacing");b.write(segments);for(int i=1;i<segments;i++)b.write(255);b.write(packet.length%255);b.write(packet);
        byte[] page=b.toByteArray();int crc=crc(page);for(int i=0;i<4;i++)page[22+i]=(byte)(crc>>>(8*i));out.write(page);
    }
    static int crc(byte[] page){int c=0;for(byte b:page){c^=(b&255)<<24;for(int i=0;i<8;i++)c=(c<<1)^((c<0)?0x04c11db7:0);}return c;}
    private static void le(OutputStream out,long n,int bytes)throws IOException{for(int i=0;i<bytes;i++)out.write((int)(n>>>(8*i))&255);}
}
