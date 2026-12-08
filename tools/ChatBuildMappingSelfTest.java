package io.github.zilinhero.zilinvchat;
public final class ChatBuildMappingSelfTest {
    static void check(boolean v,String label){if(!v)throw new AssertionError(label);System.out.println("PASS "+label);}
    public static void main(String[] args){
        for(WeChatCompatibility.Adapter a:WeChatCompatibility.Adapter.values()){
            check(ChatBuildMapping.supports(a)==(a==WeChatCompatibility.Adapter.CN_8080||a==WeChatCompatibility.Adapter.OEM_8080||a==WeChatCompatibility.Adapter.PLAY_8080),"gate "+a);
            ChatBuildMapping.select(a);
            check(ChatBuildMapping.current().domestic==(a==WeChatCompatibility.Adapter.CN_8080||a==WeChatCompatibility.Adapter.OEM_8080),"mapping selection "+a);
        }
        ChatBuildMapping.select(WeChatCompatibility.Adapter.CN_8080);
        ChatBuildMapping m=ChatBuildMapping.current();
        check(m.row==0x7f0a0ffa&&m.host==0x7f0a0fc8&&m.list==0x7f0a1053,"CN message row and hosts");
        check(m.avatar==0x7f0a0f63&&m.mask==0x7f0a0f66&&m.drawable.equals("at1.e"),"CN avatar");
        check(m.bubble==0x7f0a0f7e&&m.image==0x7f0a0f74&&m.voice==0x7f0a10d2,"CN message actions");
        check(m.menu.equals("ak5.d5")&&m.click.equals("zu5.l0")&&m.item==0x7f0a69bd&&m.inner==0x7f0a163a,"CN quote menu");
        check(m.original==0x7f0a17c4&&m.pager==0x7f0a34b8,"CN original image");
        check(m.loginText==0x7f0a07ed&&m.loginIcon==0x7f0a07e6&&m.loginInner==0x7f0a07e2&&m.loginWrapper==0x7f0a07ea&&m.loginMain==0x7f0a4664&&m.loginListId==0x7f0a4647&&m.loginList.equals("com.tencent.mm.ui.conversation.ConversationListView"),"CN native device banner");
        check(m.videoView==0x7f0a10c7&&m.videoHolder.equals("ao5.zb")&&m.videoTag.equals("ao5.ac"),"CN video identity");
        ChatBuildMapping.select(WeChatCompatibility.Adapter.OEM_8080);
        check(ChatBuildMapping.current()==m,"OEM shares exact CN UI mapping");
        check(WeChatCompatibility.routeFor(WeChatCompatibility.Adapter.OEM_8080)==WeChatCompatibility.Route.OEM_3220_VERSIONED,"OEM independent route");
        check(!ChatBuildMapping.supports(null)&&!ChatBuildMapping.domestic(null),"null blocked");
        check(!ChatBuildMapping.supports(WeChatCompatibility.resolve("unknown", "8.0.80", 3220)),"unregistered same-version fingerprint blocked");
        ChatBuildMapping.select(WeChatCompatibility.Adapter.PLAY_8080);
        m=ChatBuildMapping.current();
        check(m.loginText==0x7f0a07e4&&m.loginIcon==0x7f0a07dd&&m.loginInner==0x7f0a07d9&&m.loginWrapper==0x7f0a07e1&&m.loginMain==0x7f0a465b&&m.loginListId==0&&m.loginList.equals("com.tencent.mm.ui.conversation.recycler.ConversationRecyclerView"),"Play banner unchanged");
        check(m.videoView==0x7f0a10be&&m.videoHolder.equals("gp5.ac")&&m.videoTag.equals("gp5.bc"),"Play video identity unchanged");
        check(!m.domestic&&m.row==0x7f0a0ff1&&m.time==0x7f0a10a9&&m.content==0x7f0a0f72&&m.avatar==0x7f0a0f5a&&m.mask==0x7f0a0f5d,"Play row and avatar unchanged");
        check(m.bubble==0x7f0a0f75&&m.image==0x7f0a0f6b&&m.voice==0x7f0a10c9&&m.list==0x7f0a104a&&m.host==0x7f0a0fbf,"Play actions unchanged");
        check(m.drawable.equals("du1.e")&&m.menu.equals("gl5.d5")&&m.click.equals("fw5.l0")&&m.item==0x7f0a69b9&&m.inner==0x7f0a1631&&m.original==0x7f0a17bb&&m.pager==0x7f0a34af,"Play drawable/menu/pager unchanged");
    }
}
