# Phase 8.3: native chat avatar diagnostic

Use exact PLAY_8080 only. Keep Rounded avatar enabled and restart WeChat. The conversation list remains circular, message avatars intentionally remain native while diagnosing. No software layer, clip, or compositing is installed on message avatars. Other features unchanged.

Capture `adb logcat -v time -s ZilinVchat:I ZilinAvatar:I` after clearing the buffer. Open a friend chat, wait a few seconds, scroll, open a group chat, scroll, return home. Expected `AVATAR_HOOK_OK mode=native_probe`, `AVATAR_NATIVE_CLASS`, `AVATAR_NATIVE_METHOD`, `AVATAR_NATIVE_LAYOUT`, `AVATAR_NATIVE_CHILD`, `AVATAR_NATIVE_CALL`, and if available `AVATAR_SAMPLE`. The last record counts alpha only from an ephemeral local bitmap; no pixels or images are logged or stored. The sampling reruns native draw, so it is diagnostic only and bounded to two avatar/mask pairs. The layout is not changed. Remove diagnostics before release.
