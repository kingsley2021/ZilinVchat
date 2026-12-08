package io.github.zilinhero.zilinvchat;

public final class UsageStatsPolicySelfTest {
    private static void check(boolean b, String label) {
        if (!b) throw new AssertionError(label);
        System.out.println("PASS " + label);
    }
    private static UsageStatsPolicy.Daily reload(UsageStatsPolicy.Daily d) {
        return new UsageStatsPolicy.Daily(d.attempts, d.successes, d.firstAt, d.nextAt, d.lastBuild);
    }
    public static void main(String[] args) {
        String a = "a", b = "b", day = "2026-12-08", build = "119:37:8.0.80:3202", newBuild = "120:37:8.0.80:3202";
        long start = 1_800_000_000_000L;
        check(!UsageStatsPolicy.registered(a, ""), "first registration due");
        check(UsageStatsPolicy.registered(a, a), "same UUID registered");
        check(!UsageStatsPolicy.registered(a, b), "changed UUID registration due");
        check(UsageStatsPolicy.sameDailyScope(a,a,day,day), "daily scope reload");
        check(!UsageStatsPolicy.sameDailyScope(a,a,"2026-12-09",day), "Beijing next day fresh budget");
        check(!UsageStatsPolicy.sameDailyScope(a,b,day,day), "different UUID fresh budget");
        check(!UsageStatsPolicy.sameDailyScope(a,"",day,""), "legacy ACK does not count toward quota");
        UsageStatsPolicy.Daily d = UsageStatsPolicy.Daily.empty();
        check(d.due(build) && d.delay(start)==0, "first foreground immediate");
        d = d.admit(start);
        check(d.attempts==1 && d.successes==0 && reload(d).delay(start+1000)==59000, "admission persisted before network / crash cooldown");
        d = d.complete(start,build,true);
        check(d.successes==1 && d.due(build) && d.delay(start)==5000, "first ACK then 5s");
        d = reload(d).admit(start+5000).complete(start+5000,build,true);
        check(d.successes==2 && d.attempts==2 && d.delay(start+5000)==10000, "second ACK then first+15s");
        d = reload(d).admit(start+15000).complete(start+15000,build,true);
        check(d.successes==3 && d.attempts==3 && !reload(d).due(build), "three ACKs dedup after restart");
        check(d.due(newBuild), "same-day version change allowed");
        d = d.admit(start+20000).complete(start+20000,newBuild,true);
        check(d.successes==4 && d.attempts==4 && !d.due(newBuild), "version refresh shares daily cap, no new three-event batch");
        d = UsageStatsPolicy.Daily.empty().admit(start).complete(start+1000,build,false);
        check(d.attempts==1 && d.successes==0 && reload(d).delay(start+1000)==60000, "failure does not increment success, retry 60s");
        long now = start+61000;
        d = d.admit(now).complete(now,build,true);
        check(d.successes==1 && d.attempts==2 && d.delay(now)==5000, "recovery continues toward target");
        d = d.admit(now+5000).complete(now+5000,build,false);
        check(d.successes==1 && d.attempts==3, "mixed failure does not reset progress");
        d = d.admit(now+65000).complete(now+65000,build,true);
        d = d.admit(now+70000).complete(now+70000,build,true);
        check(d.successes==3 && d.attempts==5 && !d.due(build), "mixed success reaches target");
        d = UsageStatsPolicy.Daily.empty();
        for(int i=0;i<12;i++) d=reload(d).admit(start+i*60000).complete(start+i*60000,build,false);
        check(d.attempts==12 && d.successes==0 && !reload(d).due(build) && !d.due(newBuild), "12 attempts cap survives restart and upgrade");
        try { d.admit(start+900000); throw new AssertionError("cap must reject"); } catch(IllegalStateException expected) {}
        check(UsageStatsPolicy.Daily.empty().due(build), "next day's independent budget");
        check(new UsageStatsPolicy.Daily(1,9,start,start+60000,build).successes==1, "invalid stored count clamped");
        check(new UsageStatsPolicy.Daily(1,0,start,start+60000,build).delay(start-3600000)==0, "clock rollback bounded by daily cap");
        check(UsageStatsPolicy.retryAllowed(0,-1) && !UsageStatsPolicy.retryAllowed(59999,0) && UsageStatsPolicy.retryAllowed(60000,0), "registration retry throttle retained");
        check(UsageStatsPolicy.validVersion("4.2.0-chat-phase13.4-stats") && UsageStatsPolicy.validVersion("8.0.80"), "server version format");
        check(!UsageStatsPolicy.validVersion("unknown") && !UsageStatsPolicy.validVersion("8.0.80 x"), "invalid version rejected");
        check(UsageStatsPolicy.validDay(day) && !UsageStatsPolicy.validDay("2026-02-30"), "server day validation");
        System.out.println("ALL USAGE STATS POLICY TESTS PASSED");
    }
}
