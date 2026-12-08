package io.github.zilinhero.zilinvchat;

/** Exact per-process UI mapping. CN and OEM share verified domestic UI identities; their fingerprint routes remain independent. */
final class ChatBuildMapping {
    static final ChatBuildMapping PLAY = new ChatBuildMapping(false, 0x7f0a0ff1,0x7f0a10a9,0x7f0a0f72,0x7f0a0f5a,0x7f0a0f5d,0x7f0a0f75,0x7f0a0f6b,0x7f0a10c9,0x7f0a104a,0x7f0a0fbf,0x7f0a69b9,0x7f0a1631,0x7f0a17bb,0x7f0a34af,"du1.e","gl5.d5","fw5.l0");
    static final ChatBuildMapping CN = new ChatBuildMapping(true, 0x7f0a0ffa,0x7f0a10b2,0x7f0a0f7b,0x7f0a0f63,0x7f0a0f66,0x7f0a0f7e,0x7f0a0f74,0x7f0a10d2,0x7f0a1053,0x7f0a0fc8,0x7f0a69bd,0x7f0a163a,0x7f0a17c4,0x7f0a34b8,"at1.e","ak5.d5","zu5.l0");
    static boolean domestic(WeChatCompatibility.Adapter a){return a==WeChatCompatibility.Adapter.CN_8080 || a==WeChatCompatibility.Adapter.OEM_8080;}
    static final boolean supports(WeChatCompatibility.Adapter a){return a==WeChatCompatibility.Adapter.PLAY_8080 || domestic(a);}
    private static volatile ChatBuildMapping active=PLAY;
    static void select(WeChatCompatibility.Adapter a){active=domestic(a)?CN:PLAY;}
    static ChatBuildMapping current(){return active;}
    final boolean domestic;
    final int row,time,content,avatar,mask,bubble,image,voice,list,host,item,inner,original,pager;
    final String drawable,menu,click;
    // Native banner hierarchy and video identity independently observed on CN 3220.
    final int loginText,loginIcon,loginInner,loginWrapper,loginMain,loginListId,videoView;
    final String loginList,videoHolder,videoTag;
    private ChatBuildMapping(boolean domestic,int row,int time,int content,int avatar,int mask,int bubble,int image,int voice,int list,int host,int item,int inner,int original,int pager,String drawable,String menu,String click){
        this.domestic=domestic;this.row=row;this.time=time;this.content=content;this.avatar=avatar;this.mask=mask;this.bubble=bubble;this.image=image;this.voice=voice;this.list=list;this.host=host;this.item=item;this.inner=inner;this.original=original;this.pager=pager;this.drawable=drawable;this.menu=menu;this.click=click;
        loginText=domestic?0x7f0a07ed:0x7f0a07e4;
        loginIcon=domestic?0x7f0a07e6:0x7f0a07dd;
        loginInner=domestic?0x7f0a07e2:0x7f0a07d9;
        loginWrapper=domestic?0x7f0a07ea:0x7f0a07e1;
        loginMain=domestic?0x7f0a4664:0x7f0a465b;
        loginListId=domestic?0x7f0a4647:0; // Play retains class-only lookup.
        loginList=domestic?"com.tencent.mm.ui.conversation.ConversationListView":"com.tencent.mm.ui.conversation.recycler.ConversationRecyclerView";
        videoView=domestic?0x7f0a10c7:0x7f0a10be;
        videoHolder=domestic?"ao5.zb":"gp5.ac";
        videoTag=domestic?"ao5.ac":"gp5.bc";
    }
}
