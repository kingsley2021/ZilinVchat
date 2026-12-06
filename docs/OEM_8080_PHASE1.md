# 4.1.0-phase1 — OEM 8.0.80 (3220)

Baseline: uploaded ZilinVchat v4.0.0 (72); test versionCode 73. OEM is a sample label from the developer, not proof of app-store provenance.

- APK size: 286320088 bytes; manifest com.tencent.mm, 8.0.80 / 3220; 18 DEX files.
- APK SHA-256: `024c53bfc192c463d56b66a676d9133f6d5b1cdcd435601d02d4f6632a333152`
- Compatibility fingerprint: `5d4402687702f12c7f559187778c738c81f3297e7a8a220da7e96bea60bbc4fd`
- Static inventory: OEM_8080_PHASE1_STATIC.txt. 39 existing CN mapping classes found; selected method signatures match. Not a semantic or binary equivalence proof.
- Independent OEM_8080 / OEM_3220_VERSIONED route. Reuses CN UI lifecycle installer with a three-feature allowlist (HIDE_ME, FLOATING_NAV, WXID_PROFILE). User switches and runtime class checks retained. No mapped media or business hooks enabled for OEM. Old routes and mapping objects unchanged. Existing statistics policy and settings unchanged.
- JDK checks: `python tools/compat_check.py oem-phase1 <OEM APK>` passed with supplied APK. Old sample APKs not provided in this turn; no actual Android compilation or device test.
- Optional direct comparison when old CN base APK available: `python tools/compare_build_payload.py <old CN base.apk> <OEM APK>`. Compares DEX, manifest, resource files and native libraries by SHA-256. If identical code/resources, accelerate reuse after checks.

## Device acceptance
Use original module signing key, cover-install without clearing data, and confirm Vector scope includes WeChat.
Enable the three UI features in settings. Force-stop and start WeChat. Check Me page entry hiding, floating bottom navigation (switch tabs, background/resume, light/dark), friend profile WXID display and copy. All remaining enhancements intentionally disabled on this OEM build. Do not publish this phase as fully supported.
Expected: `COMPAT_BUILD adapter=OEM_8080`, `COMPAT_HOOK_GATE status=allowed route=OEM_3220_VERSIONED adapter=OEM_8080 process=main phase=1`, `CN3_CONFIG`, `CN_COMPAT_READY`. The last two use shared CN installer log names.
