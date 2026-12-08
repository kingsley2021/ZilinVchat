package io.github.zilinhero.zilinvchat;

import java.util.Locale;

/** Fixed role tokens only; never return or log arbitrary UI text. */
final class DeviceLoginLabels {
    static String role(CharSequence value) {
        if (value == null || value.length() > 100) return "none";
        String s = value.toString().replaceAll("[\\s\\u3000\\u00a0]+", "").toLowerCase(Locale.ROOT);
        if (s.equals("微信") || s.equals("wechat")) return "title";
        if (s.equals("搜索") || s.equals("搜一搜") || s.equals("search")) return "search";
        if (s.equals("更多") || s.equals("添加") || s.equals("more") || s.equals("add")) return "more";
        // Match the entire label, not message text containing a similar phrase.
        if (s.matches("(?:已登录|已登入|已登錄)(?:windows(?:电脑|電腦)?|mac(?:电脑|電腦)?|ipad|平板(?:电脑|電腦)?|电脑|電腦|其他设备|其他裝置|web微信|网页版微信|網頁版微信|(?:android|安卓)平板)(?:微信)?")) return "device_login";
        if (s.matches("(?:windows(?:电脑|電腦)?|mac(?:电脑|電腦)?|ipad|平板(?:电脑|電腦)?|电脑|電腦|其他设备|其他裝置)(?:微信)?(?:已登录|已登入|已登錄)")) return "device_login";
        if (s.matches("(?:loggedin(?:on|to)|signedin(?:on|to))?(?:windows(?:pc)?|mac(?:os)?|ipad|pc)(?:wechat)?(?:loggedin|signedin)?") && (s.contains("loggedin") || s.contains("signedin"))) return "device_login";
        return "none";
    }
    private DeviceLoginLabels() {}
}
