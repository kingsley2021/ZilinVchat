# 4.2.0-device-phase3 / 81 — 生命周期与滚动修复
基线：Phase 2 / 80。Play 8.0.80 (3202) 精确构建；其余三构建、功能开关、原生图标外观及已有功能不改。

- Phase 2 日志：页面返回时 NATIVE_MATCH → COMPACT_APPLIED → compact_zero，两个约 100ms 的间隔；离开首页/暂停时恢复原高度，导致闪现。
- Phase 3：去除 100ms 节流和延迟任务，使用 OnPreDrawListener 在绘制前调整布局。布局发生改变时最多连续取消两次绘制，避免无限阻塞。切换页面/暂停只隐藏图标，保留已压缩的原行；真实状态失效、列表替换、销毁或异常时恢复布局。
- 以已确认的 MainUIView 与直接 ConversationRecyclerView 为锚点。保留最近一次确认的原生横幅引用，在 RecyclerView 回收/脱离时检查本地可见性和结构，而不是 isShown；只有首页居中、标题匹配、原生状态有效才显示图标。原生点击转发保留，脱离状态的点击需真机验证。
- Phase 1 的退出登录日志确认原生内层 0x7f0a07d9 变为 GONE。增加精确 ID 的 setVisibility 只读监听，唤醒绘制检查；未改变微信的可见性设置。若宿主对脱离的原生面板不更新、改为创建另一未附着面板，缓存可能延迟至重新绑定才刷新，需专项验证滚动远离顶部时退出/重登。
- 日志：PREDRAW_RELAYOUT、compact_cached、compact_zero、not_home retained=true、NATIVE_VISIBILITY value=8/0、NATIVE_CLICK handled=true attached=false/true。
- 无新增网络请求。Android SDK 不在当前环境，静态检查不替代编译与真机测试。
