package io.github.zilinhero.zilinvchat;
import java.io.*;
import java.nio.file.*;
public final class VoiceLocalFormatSelfTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    static byte[] frames(int toc,int frameBytes,int n)throws Exception{
        ByteArrayOutputStream out=new ByteArrayOutputStream();for(int i=0;i<n;i++){out.write(toc);out.write(new byte[frameBytes]);}return out.toByteArray();
    }
    public static void main(String[] args)throws Exception{
        byte[] nb=frames(0x3c,31,100), wb=frames(0x44,60,100);
        check(VoiceLocalFormat.frames(new ByteArrayInputStream(nb),false)==100);
        check(VoiceLocalFormat.frames(new ByteArrayInputStream(wb),true)==100);
        check(VoiceLocalFormat.frames(new ByteArrayInputStream(java.util.Arrays.copyOf(nb,nb.length-1)),false)==-1);
        byte[] corrupt=nb.clone();corrupt[31]=1;check(VoiceLocalFormat.frames(new ByteArrayInputStream(corrupt),false)==-1);
        check(VoiceLocalFormat.durationMatches(100,2000));check(!VoiceLocalFormat.durationMatches(100,6000));
        Path f=Files.createTempFile("voice-test-",".amr");try{
            Files.write(f,nb);check("raw_amr".equals(VoiceLocalFormat.detect(f.toFile(),2000)));check(VoiceLocalFormat.detect(f.toFile(),-1)==null);check(VoiceLocalFormat.detect(f.toFile(),6000)==null);
            Files.write(f,wb);check("raw_awb".equals(VoiceLocalFormat.detect(f.toFile(),2000)));
            Files.write(f,new byte[256]);check(VoiceLocalFormat.detect(f.toFile(),2000)==null);
            ByteArrayOutputStream o=new ByteArrayOutputStream();VoiceLocalFormat.amrHeader(o,"raw_amr");o.write(nb);Files.write(f,o.toByteArray());check("amr".equals(VoiceLocalFormat.detect(f.toFile(),2000)));
        }finally{Files.deleteIfExists(f);}
        check("silk".equals(VoiceSaveRules.extension("\u0001#!SILK_V3".getBytes(java.nio.charset.StandardCharsets.US_ASCII),10)));
        byte[] token="#!TEST_V4\nsecret".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        check("#!TEST_V4".equals(VoiceLocalFormat.headerToken(token,token.length)));
        check("none".equals(VoiceLocalFormat.headerToken(new byte[]{0,1,2},3)));
        byte[] longToken="#ABCDEFGHIJKLMNOPQRSTUV".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        check(VoiceLocalFormat.headerToken(longToken,longToken.length).length()==16);
        System.out.println("VoiceLocalFormatSelfTest PASS");
    }
}
