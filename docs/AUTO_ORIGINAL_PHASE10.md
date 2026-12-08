# Phase 10 — automatic view original (PLAY_8080 only)

Baseline: Phase 9.3 (developer accepted all 10 tests). New toggle `auto_view_original_image`, default off. Not the existing outgoing original-quality setting.

- Exact chat `ImageGalleryUI` Activity only; lifecycle attaches and stops on pause/detach. Check visible, focused window and wait for user touch to finish.
- Bounded tree scan for explicit original-image action, including optional size suffix. Require an enabled clickable control with native click listener, reject ambiguous candidates. Stable for at least 350 ms. Use native `performClick()`; no direct network operation, no image path, no content or identifiers logged.
- If a visible gallery pager exposes `getCurrentItem()` (runtime candidate, not yet verified), deduplicate attempts per pager position within the resumed viewer session. If pager is unresolved, at most one attempt for the session to avoid repeated requests. No automated retry; manual retry remains available.
- Log tag `ZilinOriginal`: CONFIG, HOOK_OK, OPEN, WAIT, CANDIDATE, CLICK. `handled=true` proves click dispatch, not download completion. Actual labels, action IDs, pager detection and visual outcome need device evidence.
- Tests: received image with original available, already loaded image, swipe to another image, video and outgoing gallery unchanged, offline failure no retry, close/leave viewer, disable and restart. No raw image data or message content in diagnostics.

## Phase 10.1

Adds postResume and application lifecycle fallback, bounded Activity class and explicit original-action diagnostics. Automatic click remains limited to exact known chat gallery; unrecognized screens are diagnostic only. If automation does not occur, manually click the original action once, then send logs. No message text, image content, or intent extras are logged.

## Phase 10.2

Manual log verified LauncherUI Button 0x7f0a17bb three times. Observe the exact host decor pre-draw, throttle at 220 ms, use exact ID + native Button + label + visibility and listener checks before any click. Verify focus and user touch settled; candidate stable 350 ms. Only scan for page identity when button exists. Unknown-page fallback is conservative: no retry while continuously visible, rearm on detached viewer or sustained button absence with different button or recent horizontal swipe. No page identity confirmed yet; switching while the same button stays continuously visible may require further adaptation. Manual click latches the attempt. No raw image or identifiers logged.

## Phase 10.3

Single image click confirmed by Phase 10.2. Pager lookup now ranks candidate proximity to the verified button and logs class/index/count. Observe completed single-finger horizontal gestures in Activity or active viewer hierarchy; deduplicate nested touch dispatch. A previously attempted index can be rearmed once after a later horizontal gesture plus observed absence or a changed button/label. No time-only retry. If the same visible button and pager index never change, fail closed. On-device verification remains required.

## Phase 10.4

Exact observed MMViewPager ID 0x7f0a34af and class are required. Observe its current index even when the original button is absent; scan all visible controls for the exact verified original action and reject ambiguous/incomplete scans. An index is attempted at most once per visible pager session. After a horizontal gesture, check for up to 2.5 seconds as well as pre-draw. Log index and counts, never image/message contents. If the pager index remains unchanged across actual navigation or no verified action appears, inspect the new diagnostics rather than clicking blindly.
