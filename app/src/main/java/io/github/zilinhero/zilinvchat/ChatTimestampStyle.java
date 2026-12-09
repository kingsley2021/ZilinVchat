package io.github.zilinhero.zilinvchat;

/** Color-only visibility levels; never change text geometry. */
final class ChatTimestampStyle {
    private ChatTimestampStyle(){}
    static int level(int value){return value>=0 && value<=2?value:0;}
    static int color(boolean night,int value){
        int l=level(value);
        int shade=night?(l==0?0x77:l==1?0xa0:0xcc):(l==0?0xb0:l==1?0x88:0x55);
        return 0xff000000 | shade<<16 | shade<<8 | shade;
    }
}
