package io.github.zilinhero.zilinvchat;
import java.nio.charset.StandardCharsets;
public final class VoiceSaveRulesSelfTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    static String codec(String s){byte[] b=s.getBytes(StandardCharsets.US_ASCII);return VoiceSaveRules.extension(b,b.length);}
    public static void main(String[] args){
        check("silk".equals(codec("\u0002#!SILK_V3")));check("silk".equals(codec("#!SILK_V3")));
        check("amr".equals(codec("#!AMR\n")));check("awb".equals(codec("#!AMR-WB\n")));check(codec("RIFFxxxx")==null);check(codec("#!SILK")==null);
        check(VoiceSaveRules.matchesName("msg_example123.amr","example123"));check(VoiceSaveRules.matchesName("example123.amr","example123"));check(!VoiceSaveRules.matchesName("msg_example1234.amr","example123"));check(!VoiceSaveRules.matchesName("aexample123.amr","example123"));check(!VoiceSaveRules.validKey("../example123"));check(!VoiceSaveRules.validKey("abc/123"));
        System.out.println("VoiceSaveRulesSelfTest PASS");
    }
}
