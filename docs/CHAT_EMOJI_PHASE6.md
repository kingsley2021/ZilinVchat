# 4.3.0-emoji-phase6 (141)

Baseline: developer-accepted 4.3.0-compat-phase4 (140). CN log shows TIME_APPLIED type=47 but no type=47 swipe captures; current swipe allowlist omits stickers. OEM log contains no type 47 timestamps. Existing timestamp resolver already recognizes RTChattingEmojiView with the native message tag chain.

Use the existing verified row resolver independently of time settings; require the exact sticker class, type 47, positive local message ID, plausible timestamp, send direction, and unique visible long-clickable content descendant with the same message object. Revalidate on release and before menu action. No change to menu selection, haptics, gesture thresholds or other features. Three verified 8.0.80 adapters only. Legacy 3183 unchanged.

Test static/animated/custom stickers, outgoing and incoming, both gestures, row-band and direct starts, group and single chat; ordinary menu availability must be checked. If native quote or forward is absent, do not substitute other actions; capture QUOTE_NATIVE_ITEM_MISSING or QUOTE_EMOJI_TARGET_SKIP for investigation. Test with timestamp display off as well. Right swipe only opens the recipient picker. No new settings. Android build and device tests pending.
