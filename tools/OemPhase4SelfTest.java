package io.github.zilinhero.zilinvchat;

public final class OemPhase4SelfTest {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
    public static void main(String[] args) throws Exception {
        var a = WeChatCompatibility.Adapter.OEM_8080;
        var cn = WeChatCompatibility.Adapter.CN_8080;
        var play = WeChatCompatibility.Adapter.PLAY_8080;
        var old = WeChatCompatibility.Adapter.PLAY_8079;
        var unknown = WeChatCompatibility.Adapter.UNKNOWN;
        String fp = a.fingerprint;
        if (args.length > 0 && "--verify-fingerprint".equals(args[0])) {
            check(args.length > 1, "complete base APK required");
            args = java.util.Arrays.copyOfRange(args, 1, args.length);
            String actual = WeChatBuildFingerprint.of(args[0], java.util.Arrays.copyOfRange(args, 1, args.length));
            check(fp.equals(actual), "complete OEM build fingerprint");
            System.out.println("PASS OEM full build fingerprint: " + actual);
        }
        check(WeChatCompatibility.resolve(fp, "8.0.80", 3220)==a, "OEM sample");
        check(WeChatCompatibility.resolve(fp, "8.0.79", 3220)==unknown, "wrong name");
        check(WeChatCompatibility.resolve(fp, "8.0.80", 3202)==unknown, "wrong code");
        check(WeChatCompatibility.resolve(cn.fingerprint, "8.0.80", 3220)==cn, "CN remains separate");
        check(WeChatCompatibility.resolve(fp+"0")==unknown, "unknown fingerprint blocked");
        check(!a.legacyHooksAllowed, "legacy forbidden");
        check(WeChatCompatibility.routeFor(a)==WeChatCompatibility.Route.OEM_3220_VERSIONED,"OEM route");
        check(WeChatCompatibility.routeFor(cn)==WeChatCompatibility.Route.CN_3220_VERSIONED,"CN route unchanged");
        check(WeChatCompatibility.routeFor(play)==WeChatCompatibility.Route.VERSIONED,"Play route unchanged");
        check(WeChatCompatibility.routeFor(old)==WeChatCompatibility.Route.LEGACY_3183,"legacy route unchanged");
        check(WeChatCompatibility.routeFor(unknown)==WeChatCompatibility.Route.BLOCKED,"unknown route");
        for(var f: WeChatCompatibility.Feature.values()) {
            check(WeChatCompatibility.allowsVersionedUi(a,f)==true,"OEM UI gate "+f);
            check(WeChatCompatibility.allowsVersionedUi(cn,f)&&WeChatCompatibility.allowsVersionedUi(play,f),"old UI unchanged "+f);
            check(!WeChatCompatibility.allowsVersionedUi(unknown,f),"unknown UI "+f);
        }
        for(var f: WeChatCompatibility.BusinessFeature.values()) {
            check(WeChatCompatibility.allowsVersionedBusiness(a,f)==true,"OEM business gate "+f);
            check(WeChatCompatibility.allowsVersionedBusiness(cn,f)&&WeChatCompatibility.allowsVersionedBusiness(play,f),"old business unchanged "+f);
            check(!WeChatCompatibility.allowsVersionedBusiness(unknown,f),"unknown business "+f);
        }
        check(ChatListCompatibility.forAdapter(a)!=null && PlaybackCompatibility.forAdapter(a)!=null &&
              ReadAllCompatibility.forAdapter(a)!=null && TypingCompatibility.forAdapter(a)!=null &&
              VoiceCompatibility.forAdapter(a)!=null && AntiRevokeCompatibility.forAdapter(a)!=null &&
              ChatExportCompatibility.forAdapter(a)!=null && PriorityChatCompatibility.forAdapter(a)!=null,"all candidate mappings present");
        var list=ChatListCompatibility.forAdapter(a); var cnList=ChatListCompatibility.forAdapter(cn);
        check(list.adapterClass.equals(cnList.adapterClass)&&list.holderClass.equals(cnList.holderClass)&&list.heightField.equals(cnList.heightField)
              &&list.list==cnList.list&&list.row==cnList.row&&list.divider==cnList.divider&&list.nick==cnList.nick
              &&list.inner==cnList.inner&&list.avatar==cnList.avatar&&list.title==cnList.title&&list.preview==cnList.preview
              &&list.time==cnList.time&&list.folderExtra==cnList.folderExtra&&list.statusIcon==cnList.statusIcon,"CN list mapping");
        var read=ReadAllCompatibility.forAdapter(a); var cnRead=ReadAllCompatibility.forAdapter(cn);
        check(read.storageClass.equals(cnRead.storageClass)&&read.conversationClass.equals(cnRead.conversationClass)
              &&read.markMethod.equals(cnRead.markMethod)&&read.captureMethod.equals(cnRead.captureMethod)
              &&read.recyclerView.equals(cnRead.recyclerView)&&read.candidatePreflight&&read.cnAggregateRead&&!read.playAggregateRead,"CN read-all mapping");
        var o=PlaybackCompatibility.forAdapter(a); var c=PlaybackCompatibility.forAdapter(cn);
        check(o.message.equals(c.message)&&o.voiceRate.equals(c.voiceRate)&&o.videoCallback.equals(c.videoCallback)&&o.videoGallery.equals(c.videoGallery)&&o.videoAdapter.equals(c.videoAdapter)&&o.videoPage.equals(c.videoPage)&&o.videoPlayer.equals(c.videoPlayer)&&o.videoInit.equals(c.videoInit),"media candidate mappings");
        check(!WeChatCompatibility.allowsVersionedBusiness(a,null), "null business gate");
        check(VoiceCompatibility.forAdapter(a)==VoiceCompatibility.forAdapter(cn) && VoiceCompatibility.select(a)
                && VoiceCompatibility.current().versionCode==3220,"voice mapping");
        check(ChatExportCompatibility.forAdapter(a)==ChatExportCompatibility.forAdapter(cn),"export mapping");
        check(PriorityChatCompatibility.forAdapter(a)==PriorityChatCompatibility.forAdapter(cn),"priority mapping");
        var typing=TypingCompatibility.forAdapter(a);
        var recall=AntiRevokeCompatibility.forAdapter(a);
        check(typing.owner.equals("com.tencent.mm.ui.chatting.component.nn") && typing.method.equals("u0"),"typing mapping");
        check(recall.storeGetterMethod().equals("Oj") && recall.insertDescriptor().equals("(Lcom/tencent/mm/storage/f9;)J"),"revoke mapping");
        check(TypingCompatibility.forAdapter(unknown)==null && VoiceCompatibility.forAdapter(unknown)==null
                && AntiRevokeCompatibility.forAdapter(unknown)==null && ChatExportCompatibility.forAdapter(unknown)==null
                && PriorityChatCompatibility.forAdapter(unknown)==null,"unknown mappings rejected");
        if(args.length>0) {
            var t=TypingDexFinder.scanPaths(args);
            check(t.size()==1 && typing.owner.equals(t.get(0).className) && typing.method.equals(t.get(0).methodName)
                    && "(I)V".equals(t.get(0).descriptor),"unique typing anchor: "+t);
            var rev=AntiRevokeDexFinder.scanPaths(args);
            var ins=AntiRevokeDexFinder.scanPaths(args,"MsgInfo processAddMsg insert db error");
            check(rev.size()==1 && recall.matchesRevoke(rev.get(0)),"unique revoke anchor: "+rev);
            check(ins.size()==1 && recall.matchesInsert(ins.get(0)),"unique insert anchor: "+ins);
            System.out.println("PASS OEM DEX anchors typing="+t+" revoke="+rev+" insert="+ins);
        }
        System.out.println("PASS OEM Phase 4 registry, UI/business gates, all mappings, old routes: "+fp);
    }
}
