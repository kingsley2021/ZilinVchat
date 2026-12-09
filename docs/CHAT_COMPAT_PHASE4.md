# 4.3.0-compat-phase4 (140)

Baseline: 4.3.0-swipe-phase2 (139). Phase 1/2 and Phase 3 Play 3202 regression accepted by developer, 28/28. No repeat Play verification. Test CN 3220 and OEM 3220 separately, as requested. Play 3183 behavior unchanged.

## Changes

- Custom time options enabled for exact PLAY_8080, CN_8080, OEM_8080; native label handling and domestic getView binding retained. No resource IDs or fingerprints changed.
- Enhanced gesture enabled on the same exact builds; right swipe retains opt-in preference and verified menu checks. Domestic quote resolution requires a current holder view or corroborated bound message. Unknown/conflicting targets are skipped. No message content in new diagnostics.
- Play 3202 paths preserve accepted behavior. Other features untouched. Restart WeChat after configuration changes.

## Device verification (both fingerprints independently)

1. Check TIME_CONFIG legacy=false and QUOTE_CONFIG enhanced=true, forward=true when enabled. Confirm TIME_HOOK_OK, QUOTE_HOOK_OK.
2. Time: all four native/exact combinations, minutes/seconds, above/below, three contrast levels, dark/light, historical dates, group nicknames, video and rapid recycling.
3. Swipe: both directions for ordinary text, image, voice, video, and quoted replies (own and received); verify correct outer message, picker target and cancellation, independent switches, scroll/tap/long-press, both chat types. Voice forwarding requires its existing switch. Test time disabled as well.
4. Inspect QUOTE_REPLY_TARGET_SKIP, QUOTE_NATIVE_ITEM_MISSING, QUOTE_NATIVE_TIMEOUT, TIME_CN_BIND_FAILED, TIME_LAYOUT_SHORT and failures. If a quoted-reply view or menu structure differs, capture logs; do not guess identifiers.

Static validation: 136 Java files parsed using Java 17 compiler API; SwipeQuoteRulesSelfTest, ChatBuildMappingSelfTest, ChatTimestampFormatSelfTest and ChatTimestampSettingsSelfTest (48 configs, minimal JVM SharedPreferences stub) passed. No Android SDK 37 available; APK build and device verification pending.
