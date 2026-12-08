# Phase 12 — favorite voice discovery (Play 8.0.80, 3202)

Baseline: Phase 11.6 (109), accepted by developer. Device log confirms OPUS → SILK 933 packets, verified 18660 ms, native upload submission; OPUS WAV export succeeds. Existing voice processing untouched.

This build is discovery only; `favorite_voice_forward` is a temporary opt-in in the voice settings, default false. It is gated by exact PLAY_8080 fingerprint and main process. No menu insertion, native send, file copying, download, or database access is added. Favorites use different item structures from chat type 34. No favorite mapping is established in the baseline and the exact APK is not available in the current workspace.

Enable the diagnostic option, restart WeChat, collect `adb logcat -v time -s ZilinVchat:I ZilinFavorite:I ZilinVoiceSave:I`. Open Me → Favorites, select one standalone voice item, play it, stop if needed, long press the voice/list item, open its More menu if available, dismiss without sending. Repeat for another favorite voice (preferably SILK and OPUS). Logs capture bounded Activity names, visible UI nodes, clicked view ancestors, tags/listener field schemas, allowlisted numeric type/duration/status fields and menu roles, and the already observed chat playback controller signature `an.x#t(String,boolean,boolean,int)` if invoked in a favorite Activity. No message contents, filenames, audio bytes, contact names, IDs of messages, or absolute paths are logged. The playback signature may not be used in favorites. If not, use observed classes to select the next probe. No forwarding is expected in this version.

After discovery, implement exact favorite item identity and local source mapping; reuse VoiceLocalSource normalization and native recipient selection only after verifying provenance and selected item. Keep existing chat forwarding and save behavior independent. Remove probe at release.

## Phase 12.1 candidate

The Phase 12 device log identifies the exact detail Activity and voice widget. Add a scoped long-press PopupMenu after resume, leaving click and list menu unchanged. Bind an absolute favorite path only after the exact y0 click and successful an.x playback within 1.8 seconds. No autoplay or path scanning. Canonical file must be in WeChat app storage with a favorite directory segment. Recheck size, modification time, view and Activity before opening picker. Snapshot bytes to private cache; measure actual decoded duration (max 60 s); reuse verified normalization and native sender. Clean temporary file on cancellation/completion. Clear binding on Activity pause; replay after re-entry. Raw AMR without independent duration is not guessed. Native callback signature and root check still need device verification.

## Phase 12.3 — fixed play-first workflow

Phase 12.2 direct-field calibration is deliberately discarded. A favorite may be listed before its cloud media is downloaded locally. Require successful native playback for the current detail visit; otherwise display the play-first prompt. Do not auto-download, scan paths or persist field mappings. The Phase 12.1 favorite relay and existing chat voice codec pipeline are unchanged. Both previously observed favorite files were recognized as SILK before module normalization; the logs do not establish where WeChat converted the original OPUS media.
