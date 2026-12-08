package io.github.zilinhero.zilinvchat;
import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
public class VoiceWavRulesSelfTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        for(String prefix:new String[]{"","\u0002"}){
            ByteArrayOutputStream s=new ByteArrayOutputStream();s.write((prefix+"#!SILK_V3").getBytes(StandardCharsets.US_ASCII));s.write(new byte[]{3,0,1,2,3,(byte)255,(byte)255});ByteArrayInputStream in=new ByteArrayInputStream(s.toByteArray());VoiceWavRules.readSilkHeader(in);byte[] p=new byte[1024];check(VoiceWavRules.readPacket(in,p)==3&&p[2]==3);check(VoiceWavRules.readPacket(in,p)==-1);
        }
        try{VoiceWavRules.readPacket(new ByteArrayInputStream(new byte[]{3,0,1}),new byte[1024]);throw new AssertionError();}catch(EOFException expected){}
        try{VoiceWavRules.readPacket(new ByteArrayInputStream(new byte[]{1,5}),new byte[1024]);throw new AssertionError();}catch(IOException expected){}
        for(int rate:new int[]{8000,16000,24000}){
            ByteArrayOutputStream out=new ByteArrayOutputStream();VoiceWavRules.header(out,rate,48000);byte[] b=out.toByteArray();ByteBuffer h=ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN);check(b.length==44&&new String(b,0,4,StandardCharsets.US_ASCII).equals("RIFF")&&h.getInt(4)==48036&&h.getShort(20)==1&&h.getShort(22)==1&&h.getInt(24)==rate&&h.getInt(28)==rate*2&&h.getShort(34)==16&&h.getInt(40)==48000);
        }
        try{VoiceWavRules.header(new ByteArrayOutputStream(),24000,3);throw new AssertionError();}catch(IOException expected){}
        System.out.println("VoiceWavRulesSelfTest PASS");
    }
}
