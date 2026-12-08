# Phase 14B.5 — CN chat voice

Baseline: user-accepted 14B.4.1-CN-compile-fix (127).

Standard CN 3220 only: enable shared WAV export and native relay source normalization. Keep Play 3202 unchanged and retain OEM/3183 legacy voice transport. Voice save uses chat host 0x7f0a0fc8 and existing ak5.d5 native menu, exact type-34 selected message and exact storage key. No new filesystem permissions, no new network requests, no original audio writes. Unknown/invalid containers fail closed.

Test with save enabled and chat voice forwarding enabled; restart WeChat. Save a received and a sent SILK voice and verify WAV playback and duration in Download/ZilinVchat/Voice. Repeat with a confirmed raw OPUS voice (if available), then forward it to your own test contact via native recipient picker and verify real audio/duration; test spoofing separately. Verify save works when forwarding is disabled and no save item when saving disabled (restart). Verify ordinary long-press and swipe quote remain normal. Favorite voice adaptation is deferred. Logs: ZilinVchat, ZilinVoiceSave, AndroidRuntime. Actual native metadata and OPUS availability on CN remain unverified until device tests. No Android SDK build performed in this environment.
