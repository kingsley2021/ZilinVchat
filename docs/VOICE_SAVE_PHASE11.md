# Phase 11 — save original voice

Development build 4.2.0-chat-phase11 (103), based on accepted Phase 10.4. Exact PLAY_8080 (3202) only. Settings: 聊天增强 → 语音消息 → 保存语音文件 (default off; restart WeChat). Long press a local chat voice and choose 保存. The independent forward setting is not required. No automatic playback/download/send; if absent, manually play the voice and retry. Output in the current Android user’s Download/ZilinVchat/Voice folder via MediaStore; raw bytes with .silk, .amr or .awb by header, no MP3 conversion. Filename uses local timestamp with milliseconds. Some players need a SILK decoder. Files are user exports in shared storage; protect sensitive audio. No paths, message identifiers or audio in logs.

Device verification: received/sent/group, unplayed/played voices, two messages with distinct content, open file location and verify codec/playback with a compatible player, native forward on/off independently, ordinary menus and swipe quote, disabled switch. Confirm menu width when both custom actions present. Private space uses its own storage. Log ZilinVoiceSave and ZilinVchat.

The bounded local resolver recognizes exact source key (or msg_ prefix) and valid codec. If another naming pattern exists, export fails closed. Existing forwarding resolver behavior is unchanged. No Android build or runtime validation in this environment.
