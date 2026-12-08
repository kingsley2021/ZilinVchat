# Phase 13.1 — regression repairs (114)

Baseline: accepted Phase 12.3 (113), exact PLAY_8080. The Phase 13 log shows missing verified video messages, threshold reached without perceived vibration, and official upstream count=0 but remaining=1. Prior Phase 4.1 probe confirms video holder gp5.ac and gp5.bc tag on StretchFrameLayout under ChattingVideoMvvmView. No unrelated avatar lookup. Video field mapping is a candidate, not verified on device.

Check outgoing/incoming videos, historical dates, fast scrolling, text/image/voice unchanged; check one tactile pulse at 64dp, short swipe/no pulse, cancel/vertical scroll, actual reference on release. OS touch-vibration policy still applies. For official red-dot-only reproduction check READ_ALL_RESIDUAL and READ_AGG_OFFICIAL_RETRY, verify final remaining=0 and persistence after restart, new subscriptions still notify, ordinary and service read-all unchanged. If residual is not the official root, no reconciliation attempted. No database SQL writes or UI-only badge suppression.

No dependency or audio changes. Device compilation and actual runtime are pending.
