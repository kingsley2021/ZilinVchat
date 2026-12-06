# 4.1.0-phase3 — OEM chat list and read-all candidate (75)

Phase 2 user checklist passed; log confirms media hook installation, original image checkbox, gallery cap 99, voice 2x. Video behavior is device-confirmed, not independently proven by this log.
Phase 3 adds CHAT_LIST and READ_ALL to OEM only, reusing CN 3220 mappings and existing runtime guards. All other business mappings remain unavailable. Corrected stale diagnostic version and settings description. No statistics changes.
Historical Phase 3 command: `python tools/compat_check.py oem-phase3 [complete OEM APK]`. Superseded in v4.1.0 by `python tools/compat_check.py oem-test [--apk <complete OEM APK>]` for the full-feature registry.
Test chat-list separators, enterprise source text, compact rows, scrolling and redraw; read-all button visibility, unread friend/group/official/service conversations, restart persistence, visual settings and other existing functionality.
Log: `adb logcat -d -v time -s ZilinVchat:I ZilinChatList:I`. Android compilation and device tests are required separately.
