# Phase 14B-CN (121): CN/OEM discovery candidate

Baseline: 4.2.0-chat-phase13.4-stats (119). PLAY_8079/3183 new-feature adaptation explicitly skipped; existing compatibility remains. Both exact registered 3220 fingerprints may run this temporary diagnostic candidate, but collect separate logs (CN first, OEM second). No 3183 candidate source was used as the baseline. 120 is skipped to avoid conflict with the earlier 14A candidate.

Only new UI mutation: rounded conversation avatars on the existing CN/OEM mapped ConversationListView/ConversationFolderItemView and avatar ID 0x7f0a06fc, when enabled in settings. Requires device verification. Message avatars, precise timestamp, swipe quote, pat blocking, login banner, auto-original, WAV save and favorite forwarding retain the validated Play 3202 gates. Existing CN/OEM functions, stats, data payload, permissions and server endpoint remain unchanged. No assumption that the two build fingerprints have identical new feature mappings.

Temporary local structural logs Zilin14CN and ZilinChatProbe are installed only for recognized CN/OEM main process. Observe actual views, IDs, class names, relevant method/field signatures and fixed UI role tokens; do not log actual message text, user IDs, file paths or audio. No diagnostic upload. Existing view calls proceed normally. Bounded scans; remove diagnostics before public release. No current CN/OEM APK available for static verification. Use current test installations; back up before changing builds, avoid downgrade over live database.

Test: enable rounded avatars, log in on desktop to show native login banner, open and scroll text/image/voice/video chat rows (self and received), long press for native quote menu, play a chat voice, open an image with native original action, open/play a favorite voice. Repeat separately on CN and OEM and save distinct logs; no raw messages or voice files needed.

Known deferred issue: implicit unread official-account red dot returns. 13.4 statistics normal three acknowledgments verified, restart/failure/midnight and server dedup pending. Java syntax and pure rules tests are not Android build/device validation.
