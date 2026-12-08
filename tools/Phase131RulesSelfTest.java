package io.github.zilinhero.zilinvchat;
import java.util.Arrays;
import java.util.Collections;
public final class Phase131RulesSelfTest {
    private static void check(boolean condition){if(!condition)throw new AssertionError();}
    public static void main(String[] args){
        check(ChatTimestampVideoRules.videoType(43));check(ChatTimestampVideoRules.videoType(62));
        for(Object t:new Object[]{null,1,3,34,49,10000,"43",43L})check(!ChatTimestampVideoRules.videoType(t));
        check(ReadAllResidualRules.officialOnly(1,Collections.singletonList("officialaccounts"),true));
        check(!ReadAllResidualRules.officialOnly(1,Collections.singletonList("officialaccounts"),false));
        check(!ReadAllResidualRules.officialOnly(2,Arrays.asList("officialaccounts","other"),true));
        check(!ReadAllResidualRules.officialOnly(1,Collections.singletonList("service_officialaccounts"),true));
        check(!ReadAllResidualRules.officialOnly(1,Collections.singletonList("other"),true));
        check(!ReadAllResidualRules.officialOnly(0,Collections.emptyList(),true));
        check(!ReadAllResidualRules.officialOnly(1,null,true));
        System.out.println("Phase131RulesSelfTest OK");
    }
}
