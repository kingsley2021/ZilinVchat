package io.github.zilinhero.zilinvchat;
import java.io.*;
import java.nio.file.*;
import java.util.Arrays;
public final class VoicePcmRateSelfTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        Path src=Files.createTempFile("pcm48-",".pcm"),dst=Files.createTempFile("pcm16-",".pcm");
        try{
            byte[] original={3,0,6,0,9,0,-3,-1,-6,-1,-9,-1,12,0};
            Files.write(src,original);VoicePcmRate.to16k(src.toFile(),48000,dst.toFile());
            check(Arrays.equals(Files.readAllBytes(dst),new byte[]{6,0,-6,-1,12,0}));
            check(Arrays.equals(Files.readAllBytes(src),original));
            check(Math.abs(VoicePcmRate.rms(dst.toFile())-Math.sqrt(72))<0.001);
            Files.write(src,new byte[960*2*933]);VoicePcmRate.to16k(src.toFile(),48000,dst.toFile());
            check(Files.size(dst)==320L*2*933);check(VoicePcmRate.rms(dst.toFile())==0);
            Files.write(src,new byte[]{1});try{VoicePcmRate.to16k(src.toFile(),48000,dst.toFile());throw new AssertionError("odd PCM accepted");}catch(IOException expected){}
        }finally{Files.deleteIfExists(src);Files.deleteIfExists(dst);}
        System.out.println("VoicePcmRateSelfTest PASS");
    }
}
