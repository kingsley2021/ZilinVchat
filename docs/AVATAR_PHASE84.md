# Phase 8.4 — actual image drawing

Exact PLAY_8080, same rounded_avatar setting, off by default. Phase 8.3 observed the native ImageView.onDraw call and the du1.e Drawable class, which declares draw(Canvas). Its direct call is not yet proven. The native software samples had four transparent pixels near the corners, which also fits a small native radius. Do not infer a circle from them.

Only the verified native chat avatar within MaskLayout and MMChattingListView is scoped, while ImageView.onDraw runs. Clip the padded viewport in View coordinates and the same Drawable instance in its own bounds. Both save/restore Canvas state. No parent layer, Drawable replacement, image file, or listener modifications. Existing list rounding untouched. Phase 8.3 probe source retained but no longer installed. Two bounded local samples log alpha categories only; offscreen sampling does not prove the hardware screen appearance.

Expected logs: AVATAR_DRAWABLE_HOOK_OK, AVATAR_HOOK_OK mode=drawable_clip, AVATAR_IMAGE_DRAW, AVATAR_DRAWABLE_CLIP (direct method executed), AVATAR_CIRCLE_SAMPLE outside10Transparent=4 inside20Opaque=4 centerOpaque=true (typical opaque image). The last sample is diagnostic only. Verify left/right and group avatars, scroll, timestamp, single tap and pat guard, dark mode, switch off after restart. No Android SDK/device validation in this environment.
