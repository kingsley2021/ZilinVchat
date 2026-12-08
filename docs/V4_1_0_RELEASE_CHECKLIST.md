# v4.1.0（78）正式发布清单

基线：v4.1.0-phase4（77）。2026-12-06 开发者确认 20/20 项真机验收通过。保留功能逻辑；仅更新发布标识、设置兼容状态文字、文档和离线检查入口。

## 本次验收

- [x] OEM 3220 独立指纹及 Phase 1–3 分阶段验收。
- [x] Phase 3.1 全部已读冷启动专项验收。
- [x] Phase 4 聊天增强 8/8、聊天导出 5/5、重要会话 5/5、回归 2/2（开发者确认）。
- [x] 日志确认全部 15 项预检、语音转发原生流程、时长设置、防撤回及提示、单聊导出 12/12、全部已读剩余 0。群聊导出、重要会话实际振动等依开发者验收，并非此段日志独立复核。
- [x] 冻结 Phase 4 功能，递增 versionCode，统一正式版本标识和文档。

## 正式 APK 发布前

- [ ] 使用原签名密钥构建 release APK，覆盖安装、重启微信，确认设置及运行日志显示 4.1.0。
- [ ] OEM 3220 回归抽测：冷启动全部已读、媒体、语音、撤回、导出及提醒。
- [ ] Play 3183、Play 3202、国内/官网 3220 回归抽测；本轮未取得这三个构建的独立真机日志。
- [ ] 确认设置、统计授权、UUID 和重要会话名单不丢失；关闭统计不新增上报，授权实例不重复登记。
- [ ] 统计：同一 UUID 正常联网三次成功后停止；重启继续剩余次数、失败60秒补偿、每天最多12次 active 尝试；跨北京时间零点、关闭统计取消待执行请求、服务端按日 UUID 去重。核实服务端短时限流。
- [ ] 正式公开发布前审查统计授权方式：当前开发基线默认开启，建议恢复明确主动授权；隐私说明必须与实际开关和上报频率一致。
- [ ] 核对正式 APK 签名及 SHA-256；GitHub 源码、Release、Xposed 模块仓库版本一致。
- [ ] 不上传签名密钥、服务器管理密码、数据库、私人日志及聊天记录。保持公开隐私说明、统计协议和人工删除途径。

## 限制

OEM 标签仅描述已分析样本，不保证其他同版本或同渠道构建；必须精确匹配指纹。未知构建保护不变。
3183 聚合已读旧行为、旧系统模糊回退、统计与备份限制等见 [v4.0.0 历史清单](docs/V4_0_0_RELEASE_CHECKLIST.md) 及 [隐私说明](docs/PRIVACY.md)。

## v4.2.0 Phase 14B/C

- [ ] CN and OEM independently verify eight new features. Skip new-feature 3183 adaptation; retain legacy regression coverage.
- [ ] Remove temporary Phase14CnProbe and chat discovery instrumentation before release.
- [ ] Retest 13.4 stats and verify explicit user consent before public release.
- [ ] Document deferred implicit official-account red-dot issue.
- [x] CN 14B.4.1 compact banner and video time accepted by developer.
- [x] CN 14B.5 SILK WAV export (sent/received) and native SILK relay submission verified in device log.
- [ ] CN OPUS sample and independent save / duration spoof verification pending.
- [ ] CN 14B.6.1 favorite voice readiness, successful playback binding and native forwarding; independent favorite switch, cancellation, re-entry and multiple distinct items.
- [ ] Verify patched libjitsi source/license and third-party notices before publishing.

- [x] CN Phase 14B.7 regression accepted; 14B.6.1 (130) frozen.
- [ ] OEM Phase 14C.1 read-only signature/UI comparison, then independent functional acceptance.
- [ ] Remove OEM comparison instrumentation before release.

- [x] OEM 14C.1 signature and UI identity discovery; functional activation not yet verified.
- [ ] OEM 14C.2 six UI/gesture functions on exact fingerprint, including banner height, timestamp layout, quote and original image; Android build and device acceptance.
- [ ] OEM 14C.3 local audio and favorite gates independently validated.

- [x] OEM 14C.2.1 video swipe quote 8/8 accepted by developer.
- [ ] Play 3202 and CN 3220 newly enabled video swipe quote: direct bubble and row band; sent/received, timestamp disabled, native menu and playback unchanged.
- [ ] OEM 14C.3 WAV sent/received, SILK relay, OPUS if available, spoof duration isolation, independent save/favorite switches, verified favorite play/long press/native relay.
