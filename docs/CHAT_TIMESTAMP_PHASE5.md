# Phase 5 — per-message time (development, exact PLAY_8080)

Base: 4.2.0-chat-phase4.2 (84). Target version: 85 / 4.2.0-chat-phase5.

Evidence from Phase 4.2: message bubble tags fp and vs expose a.d.b -> com.tencent.mm.storage.f9; field_createTime is long, field_isSend is int. Native row viewitems.kh / 0x7f0a0ff1, h0.timeTV / 0x7f0a10a9. Adapter k.D0 appears in observed bind stack. No claim that all media types have the same message path; unsupported rows retain native behavior.

Implementation: enable explicitly in 聊天增强 > 消息显示. Bind and measure hooks, exact row checks, native label only, current message data only. No database access or new network request. Native state is restored prior to rebind where the row is available. Do not modify system notice rows. Date formats: today HH:mm:ss, earlier this year MM-dd HH:mm:ss, prior year yyyy-MM-dd HH:mm:ss. Phone local timezone. Reduce vertical padding. No raw times or message text in new logs.

Test: enable timestamp, optionally disable chat discovery, force stop and reopen WeChat. Compare own/replied message times, image/voice/video/file, friend/group, history across days, rapid scroll, back/return, dark mode, selection/quote, toggle off/restart. Check for TIME_CONFIG, TIME_HOOK_OK, TIME_APPLIED, TIME_SKIP. Native Android compilation and on-device behavior not validated in this environment.

Long-text evidence retained for Phase 6: unfolded long input via viewitems.va#c, folded input with more marker via viewitems.b0#r, both use MMNeat7extView#c. Logs not correlated by message ID. Need confirm exact fold method signature and safe full-text rendering, including links and group sender prefix. This phase does not modify text folding.
