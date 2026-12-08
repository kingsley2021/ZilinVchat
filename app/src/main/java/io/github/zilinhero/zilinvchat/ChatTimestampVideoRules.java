package io.github.zilinhero.zilinvchat;
/** Known video message types, never infer time from the view or file. */
final class ChatTimestampVideoRules {
    private ChatTimestampVideoRules(){}
    static boolean videoType(Object type){return Integer.valueOf(43).equals(type)||Integer.valueOf(62).equals(type);}
}
