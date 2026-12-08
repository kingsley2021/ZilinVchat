# Phase 14C.2 OEM (132)

Baseline: 14C.1 (131). Only the registered OEM fingerprint 5d4402687702f12c7f559187778c738c81f3297e7a8a220da7e96bea60bbc4fd gains new UI hooks. CN and Play runtime behavior unchanged.

Evidence: 14C.1 log signature checks 6, field checks 4, class checks 6; matching conversation ListView 0x7f0a4647, banner label 0x7f0a07ed / icon 0x7f0a07e6 / inner 0x7f0a07e2 / wrapper 0x7f0a07ea; toolbar 0x7f0a0153; chat row 0x7f0a0ffa, recycler 0x7f0a1053, avatar 0x7f0a0f63 / drawable at1.e, video 0x7f0a10c7 / holder ao5.zb / tag ao5.ac; original button 0x7f0a17c4 / pager 0x7f0a34b8. Native quote menu ak5.d5 and listener signature zu5.l0 match.

Activate shared domestic UI mapping, including domestic onMeasure correction and getView binding. Preserve exact route, user preferences, native view and message validation, and independent audio gates. Skip OEM automatic tree discovery now that mappings are located; retain probes for CN and future cleanup.

Device test: enable six switches, restart WeChat, test login/logout icon and row height zero; text/image/voice/video timestamp both directions; avatar single/double tap; circle avatars in both screens; swipe text/image/voice with vibration and multi-touch cancellation; original-image first view and consecutive swipes. Check native voice menu and old read-all behavior. No claim of Android compilation or device acceptance from offline checks.
