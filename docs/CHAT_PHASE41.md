# Phase 4.1 (83)

Baseline Phase 4 (82). Its log showed no chat probe records. The exact root cause is not confirmed; the old disabled gate was silent. New temporary key defaults enabled for this diagnostic build and is explicitly logged, with a user switch to disable. Existing device compact and other features unchanged. Only exact PLAY_8080 main process.

Open module settings, verify diagnostic switch on and sync, force stop WeChat, clear log, start capture and open WeChat. Capture direct/group chats, scrolling, long press and quote. Expected CHAT_PROBE_CONFIG, CHAT_PROBE_HOOK_OK, CHAT_ACTIVITY, CHAT_ATTACH, CHAT_TREE_BEGIN, optional MESSAGE_BIND, LONG_PRESS and QUOTE_ITEM. Logs contain class names, view IDs, field paths and coarse sizes, not message text or timestamp values. Disable after testing. Android build and device testing pending.
