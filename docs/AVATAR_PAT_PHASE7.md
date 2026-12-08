# Phase 7: block avatar double-tap

Base: accepted Phase 5.1 (86). Phase 6 was cancelled. Exact PLAY_8080 only. Default off, restart WeChat after sync. No long-message rendering modification.

Guard native ChattingAvatarImageView (resource 0x7f0a0f5a) in the verified chat row/list ancestry. First touch passes unchanged; a nearby second touch in the platform double-tap time window is consumed, with per-view weak state and tag identity check. Ordinary long press and scrolling are not intentionally intercepted. A long press immediately after a short tap may be consumed; device testing must confirm whether native pat uses this touch path and whether single tap, long press and scrolling remain acceptable.

Logs: ZilinPat PAT_CONFIG, PAT_HOOK_OK, PAT_DOUBLE_TAP_BLOCKED. No message or account content logged by this feature.
