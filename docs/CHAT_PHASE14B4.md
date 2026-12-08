# Phase 14B.4 CN candidate

Baseline: Phase 14B.3 CN (124); candidate 125. Only registered Play 3202 and CN 3220 may run these new hooks. OEM and 3183 remain gated.

Evidence: Phase14B logs device_login, id 07ed, icon 07e6, panel 07e2, wrapper 07ea, clickable row directly below ConversationListView 4647 in MainUIView 4664; toolbar 00ce/bar 0153/back 0157. CN ListView zero-height layout and detached header behavior must be verified on device. Native label must match known login status; proxy clicks original row. No forced system setting changes.

Video: Phase14B1 log VIDEO_ROW ao5.zb, widget 10c7, StretchFrameLayout 0f74 tag ao5.ac; superclass ws.a is qm5.d. a.d.b and bounded direct f9 candidates must resolve to real video type 43 or 62 with valid time/direction. Holder chain is corroboration only, not a standalone fallback. Conflicting candidates skip. Native label and avatar still required. No message content or IDs in diagnostics.

Test: login and logout PC, scroll list, switch tabs/chat/background, click icon, verify no blank strip or flash; light/dark. Send/receive video, scroll/recycle, compare timestamp and check image/voice/text unchanged. Capture ZilinDeviceLogin, ZilinChatTime, Zilin14CN, ZilinVchat and AndroidRuntime. Check COMPACT_STATE compact_zero and NATIVE_CLICK handled=true; TIME_VIDEO_APPLIED 43/62. If skipped, capture TIME_VIDEO_SKIP and VIDEO_ROW. No Android build or physical device test here.
