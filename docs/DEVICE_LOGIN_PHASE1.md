# 4.2.0-device-phase1 — 精简设备登录提示（定位测试）

基线：上传的 ZilinVchat-main(10).zip，原版 4.1.0 / 78，归档提交 603a4792dd600df61e854338ee4e36460d141fe0。测试版 4.2.0-device-phase1 / 79。

本阶段只定位原生设备登录横幅及标题栏，**不改变微信界面**。默认关闭；在「界面美化 → 聊天列表 → 精简设备登录提示（定位测试）」开启并同步，重启微信。四个已注册构建可采集，未知指纹和非主进程不启用。未改变原有兼容路由、统计策略和业务功能。日志仅包含 View 类、资源 ID、位置、布局、可见性、点击能力和固定角色标记，不输出聊天内容、昵称、设备名称或原始文本，不增加联网逻辑。

## 真机测试
1. 保留 .git，用完整源码替换旧项目文件；原签名覆盖安装，不清除数据。
2. 确认模块作用域为微信，打开测试开关并确认同步成功。
3. PowerShell 运行 `adb logcat -c`，再运行 `adb logcat -v time -s ZilinVchat:I ZilinDeviceLogin:I | Tee-Object -FilePath "$env:USERPROFILE\Desktop\zilinvchat-device-phase1.log"`。
4. 强制停止微信并重新打开，保持电脑微信登录，在首页停留数秒。切换到通讯录、我，再回到微信首页。打开一个聊天，返回。点击原生设备横幅确认管理页正常并返回。若方便，在电脑退出微信并再次登录，各停留数秒，以记录状态变化。可选测试深色模式。
5. Ctrl+C 停止日志，提交桌面日志。应出现 `PROBE_HOOK_OK`、`PROBE_STATE`、`DEVICE`、`TOOLBAR`、`TOP`、`PROBE_END`；若 `device_labels=0` 仍提交日志，顶部树可辅助定位。

Phase 2 根据真实 View 树确定横幅容器、图标和标题栏锚点，再实现可逆迁移、原生点击、状态更新和零占位；尚未宣称功能实现或通过真机验收。

验证：DeviceLoginLabelsSelfTest 已通过；环境无 Android SDK，未进行 Android Gradle 构建或真机验证。
