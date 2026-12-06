# 4.1.0-phase4 (77) — OEM full feature candidate

Baseline: Phase 3.1, confirmed by user and successful read-all log (round=1, remaining=0, upstreamVerified=true). Keep nine OEM capture hooks.

Enable the remaining six business features with CN 3220 mappings only after exact OEM fingerprint and main process routing. Retain existing runtime preflight, user toggles, database guards and host native operations. No changes to usage statistics.

Offline checks:
- OEM phase 4 registry, all feature gates, old routes and unknown-build guards.
- Recovered all 18 DEX entries from the truncated OEM APK into a temporary DEX-only archive; unique typing/revoke/insert anchors matched. This is not a full APK fingerprint verification.
- CN Phase 5a regression against original CN APK.
- Read-all database candidate logic regression.
- Android build and device behavior not verified offline.

Device checks: typing, voice forward and duration, anti-revoke and optional notice including own revoke, local chat export (single/group, text and time filters), priority chat (live toggle, repeated reminders, stop after read), and read-all cold-start regression.

Final acceptance: developer confirmed 20/20 device checks on 2026-12-06. Runtime log confirms all 15 feature preflights, native voice submission, duration, revoke preservation and notice, single-chat export and read-all remaining=0. Priority vibration, group export and other visual results rely on developer confirmation. Final version 4.1.0 (78) retains this business implementation.
