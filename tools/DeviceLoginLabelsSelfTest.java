package io.github.zilinhero.zilinvchat;
public final class DeviceLoginLabelsSelfTest {
    private static void check(String label, String expected) {
        if (!expected.equals(DeviceLoginLabels.role(label))) throw new AssertionError(label);
    }
    public static void main(String[] args) {
        check("已登录Windows电脑", "device_login");
        check("已登录 Windows 电脑", "device_login");
        check("已登录Mac电脑", "device_login");
        check("iPad已登录", "device_login");
        check("Logged in on Windows PC", "device_login");
        check("微信", "title");
        check("搜索", "search");
        check("我已登录Windows电脑了", "none");
        check("Windows", "none");
        check("普通聊天消息", "none");
        check(null, "none");
        System.out.println("DeviceLoginLabelsSelfTest PASS");
    }
}
