package io.github.zilinhero.zilinvchat;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** Bounded Tencent/standard SILK framing and RIFF PCM output. */
final class VoiceWavRules {
    static final int SILK_RATE=24000;
    static final long MAX_PCM=16L*1024*1024;
    private VoiceWavRules(){}
    static void readSilkHeader(InputStream in)throws IOException{
        byte[] magic="#!SILK_V3".getBytes(StandardCharsets.US_ASCII);
        int first=in.read();if(first==2||first==1)first=in.read();
        if(first!=(magic[0]&255))throw new IOException("silk_header");
        for(int i=1;i<magic.length;i++)if(in.read()!=(magic[i]&255))throw new IOException("silk_header");
    }
    static int readPacket(InputStream in,byte[] packet)throws IOException{
        int a=in.read();if(a<0)return -1;int b=in.read();if(b<0)throw new EOFException("silk_length");
        int n=a|(b<<8);if(n==65535){if(in.read()!=-1)throw new IOException("silk_trailing_data");return -1;}
        if(n>packet.length)throw new IOException("silk_packet_size");
        int off=0;while(off<n){int got=in.read(packet,off,n-off);if(got<=0)throw new EOFException("silk_packet");off+=got;}return n;
    }
    static boolean validRate(int rate){return rate==8000||rate==12000||rate==16000||rate==24000||rate==48000;}
    static void header(OutputStream out,int rate,long size)throws IOException{
        if(!validRate(rate)||size<=0||size>MAX_PCM||(size&1)!=0)throw new IOException("invalid_pcm");
        ascii(out,"RIFF");le(out,size+36,4);ascii(out,"WAVEfmt ");le(out,16,4);le(out,1,2);le(out,1,2);le(out,rate,4);le(out,rate*2L,4);le(out,2,2);le(out,16,2);ascii(out,"data");le(out,size,4);
    }
    private static void ascii(OutputStream out,String s)throws IOException{out.write(s.getBytes(StandardCharsets.US_ASCII));}
    private static void le(OutputStream out,long n,int bytes)throws IOException{for(int i=0;i<bytes;i++)out.write((int)(n>>>(8*i))&255);}
}
