# 4.2.0-device-phase2 / 80 — 精简设备登录提示

基线：4.2.0-device-phase1 / 79。Phase 1 日志确认 Play 8.0.80 (3202) 的精确构建指纹、横幅和标题栏；其余三种构建不开放本功能，保留原行为。默认关闭，沿用 Phase 1 设置键。

## 映射（PLAY_8080）
- 原生图标 `0x7f0a07dd`，文字 `0x7f0a07e4`，横幅内层 `0x7f0a07d9`，外层 `0x7f0a07e1`，点击容器为其直接父 LinearLayout（ConversationRecyclerView 的直接子 View）。
- 实际 Toolbar `0x7f0a00ce` 内的标题栏 `0x7f0a0153`，标题 `0x01020014`，原生返回图标 `0x7f0a0157` 须不可见。
- 原生 View 及点击监听均不迁移；以原 drawable 当前样式绘制本地图标，24dp 图形、48dp 点击区，距左16dp，垂直居中。点击转发给原横幅 `performClick()`。
- 仅在确认首页、原生登录状态、替代图标已布局后将原点击容器布局高度设为0；原生可见性和文本不变。状态消失、离开首页、生命周期暂停等情况移除替代图标并恢复本模块修改的高度。布局和滚动事件触发检查，非固定轮询。若 RecyclerView 回收了原生横幅，图标可能暂时消失，需真机确认。
- 不新增网络请求，不记录原始文本，不修改既有兼容路由或其他功能。

## 验收
覆盖安装后开启「界面美化 → 聊天列表 → 精简设备登录提示」，重启微信。原生设备管理入口、标题栏位置、零占位、退出/登录、切换页面、滚动、前后台、深浅色与关闭恢复均需真机检查。日志 `COMPACT_HOOK_OK`、`NATIVE_MATCH`、`COMPACT_APPLIED`、`COMPACT_STATE state=compact_zero`、`NATIVE_CLICK handled=true`。

当前仅源码静态检查及标签 JDK 自测；无 Android SDK，未执行 Android 编译、真机或多构建测试。Phase 3 根据真机日志完善生命周期和视觉细节。
