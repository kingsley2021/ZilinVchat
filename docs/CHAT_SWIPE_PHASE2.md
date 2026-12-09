# 4.3.0-swipe-phase2 / 139

Baseline: developer-accepted 4.3.0-time-phase1 (138). Play 8.0.80/3202 only for new gesture behavior. CN and OEM keep their previous left swipe route; no new adapter fingerprints or time configuration changes.

- `chat_swipe_quote`: existing preference, unchanged. `chat_swipe_forward`: separate opt-in, defaults false and mirrors to remote preferences. Restart WeChat after settings changes.
- For quoted replies, type 822083633 is the first candidate observed in the phase1 time log. The resolver verifies a current-row outer message and long-click target, not the quoted preview. A missing/ambiguous target is skipped. Actual quoted-message UI verification is pending; the time log does not establish native menu support.
- The direction is locked at capture (24 dp) and arms at 64 dp; existing vertical drift, timeout, multi-touch, cancel, view identity, haptic and menu checks are retained. Forward uses the native menu action only, or the existing injected voice forwarding action if selected identity and binding agree. No recipient is automatically selected and no send action is simulated.
- Forward action missing: ordinary native popup may remain visible; no arbitrary menu item is clicked. If voice forward is not offered, enable the existing voice-forward feature separately before testing injected voice action.

## Device acceptance (Play 3202)

PowerShell: `adb logcat -c`; `adb shell am force-stop com.tencent.mm`; `adb logcat -v time -s ZilinVchat:I ZilinChatTime:I ZilinQuote:I | Tee-Object -FilePath "$env:USERPROFILE\Desktop\zilinvchat-swipe-phase2.log"`. Launch WeChat manually.

Test both sent/received replies (quote the reply itself, not the embedded message), including quoted text/image, from bubble and blank row band. Verify normal text/image/voice/video quote remains functional. Enable right swipe; test native forward for text/image/video/reply and voice with existing voice forwarding enabled. Verify correct target in picker and cancel without send. Test independent switches (all four combinations), vertical scroll, short gestures, direction reversal, normal tap/long press, rapid scroll/recycling, single and group chats, light/dark mode, and time settings regression.

Expected logs: QUOTE_CONFIG ... forward=true enhanced=true adapter=PLAY_8080; QUOTE_SWIPE_CAPTURE action=quote|forward; QUOTE_NATIVE_CLICK action=quote|forward handled=true. QUOTE_REPLY_TARGET_SKIP, QUOTE_NATIVE_ITEM_MISSING and QUOTE_NATIVE_TIMEOUT identify unresolved device behavior without logging message contents.

Local tests: Java 17 parser over 136 app Java sources; SwipeQuoteRulesSelfTest (old and new directions, gate, type, thresholds, independent switches); ChatTimestampFormatSelfTest. Not a full Android build: SDK 37 unavailable in this environment. No independent real-device test performed.
