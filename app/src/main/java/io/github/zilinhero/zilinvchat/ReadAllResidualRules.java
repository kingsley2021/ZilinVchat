package io.github.zilinhero.zilinvchat;
import java.util.List;
/** No retry of unrelated or newly unread conversations. */
final class ReadAllResidualRules {
    private ReadAllResidualRules(){}
    static boolean officialOnly(int count,List<String> keys,boolean upstreamClear){
        return upstreamClear && count==1 && keys!=null && keys.size()==1 && "officialaccounts".equals(keys.get(0));
    }
}
