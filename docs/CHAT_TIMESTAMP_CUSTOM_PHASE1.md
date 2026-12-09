# 4.3.0-time-phase1 (138) — message timestamp customization

Baseline: developer-provided 4.2.0 (137), GitHub archive commit `e8a9d388819e0bd80d458c48776eb31483d87614`.

Initial acceptance target: Pixel 9 Pro, Android 17, exact Play 8.0.80 (3202), existing PLAY_8080 fingerprint. CN/OEM retain the previous exact-time settings behavior while the shared implementation awaits regression; Play 3183 remains without this feature. No fingerprint gate or unrelated feature changes.

## Settings

聊天增强 > 消息时间自定义. Local settings are mirrored to the existing remote preferences group. Restart WeChat after changing settings. Existing `chat_exact_timestamp` persists. New defaults: native time on, seconds, below avatar, low visibility. With existing exact-time enabled, native timestamps will also be shown on Play after upgrade. The two display switches are independent. The three child options are hidden when exact time is off, but values persist.

- `chat_exact_timestamp`: boolean, default false (existing).
- `chat_native_timestamp`: boolean, default true.
- `chat_timestamp_seconds`: boolean, default true.
- `chat_timestamp_top`: boolean, default false.
- `chat_timestamp_level`: int 0/1/2, default 0.

Native time uses the existing verified native view without recalculating message grouping. When disabled, set the native time label to GONE; verify that WeChat does not retain a separate parent spacer. Per-message time uses the existing verified message resolver and overlay. For the new above-avatar candidate, reserve vertical space by increasing body top padding so avatar and bubble move together; skip drawing if the measured coordinates overlap the native header or leave the content region. Below-avatar keeps minimum-height reservation. Restore module-owned changes before native rebind; no new data access or network changes. Unsupported rows retain their native fallback except an explicitly disabled, mapped native time label.

## Static validation in current environment

- Java 17 syntax parse of all 10 changed/new Java files passed.
- ChatTimestampFormatSelfTest passed (seconds, minutes, local midnight, historical and cross-year formats, date line splitting).
- ChatTimestampSettingsSelfTest passed (48 combinations, defaults, upgrade, mirroring, legacy fallback and colors), using a temporary minimal SharedPreferences interface and in-memory proxy, not Android runtime.
- Gradle wrapper build attempted but unavailable: distribution not cached, services.gradle.org cannot resolve, SDK 37 absent. No Android build or device acceptance claimed.

## Device acceptance

Use the current debug signing key if installing over a previous debug build; do not delete the app data to solve a signing mismatch without a backup. Preserve `.git` and any required local configuration. Build and install locally; use existing LSPosed scope. Open module settings once and confirm sync before restarting WeChat.

```powershell
adb logcat -c
adb shell am force-stop com.tencent.mm
adb logcat -v time -s ZilinVchat:I ZilinChatTime:I | Tee-Object -FilePath "$env:USERPROFILE\Desktop\zilinvchat-time-phase1.log"
```

Open WeChat manually. For work/private profile test, force-stop within the correct Android user, e.g. `adb shell am force-stop --user 10 com.tencent.mm`.

1. Native ON / exact ON: closely spaced messages share native grouping, hours-apart messages show a centered separator; all recognized messages still have exact time. Compare native spacing with the baseline.
2. Native OFF / exact ON: centered time hidden, no residual spacer. Exact labels remain.
3. Native OFF / exact OFF: neither label on mapped rows; no unintended blank space.
4. Native ON / exact OFF: original appearance; hook not installed.
5. Minutes/seconds: both directions, current day, earlier day, cross-year if available; no rounding of seconds into next minute.
6. Above/below: short text, consecutive rows, long text, image, video, voice, quote; group nickname not obstructed, avatar and bubble aligned; note unsupported rows.
7. Low/mid/high: both themes, only text color changes, no size/position jump. Native time tint unchanged.
8. Scroll back and forth, load older messages, return/reopen conversation, open group, check dark mode and separate user. No duplicate overlays, native visibility leakage, unwanted padding or clipping.
9. Close/reopen module settings; selected values remain; hiding exact child settings does not reset them. Check other features smoke test.

Expected logs: TIME_CONFIG exact=... native=... seconds=... top=... level=... legacy=false adapter=PLAY_8080; TIME_HOOK_OK; TIME_APPLIED; TIME_LAYOUT_OK. TIME_NATIVE_HIDDEN only when native hidden (or legacy exact enabled). TIME_LAYOUT_SHORT / TIME_UPDATE_FAILED need investigation. No message text or raw timestamp logged. Send log and screenshots for above-avatar and mixed-mode failures. Repeat log capture when switching modes if necessary (each setting needs restart).
