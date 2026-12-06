# 4.1.0-phase3.1 (76) — OEM read-all cold-start capture

Phase 3 log: storage captured in an earlier process, then cold start installed b0/Y hooks but no storage-ready event before the read-all timeout. Two DB candidates were observed. The existing wait loop skips candidate validation until the storage receiver is ready. This supports, but does not prove, a cold-start storage-capture issue.

Verified in the OEM classes11.dex: m4(gg5.k0) constructor and six instance Cursor methods A/B/C/r/s/t with exact parameter types. Hook only OEM, observe after natural host calls. No new host method invocation for capture, no bulk SQL fallback, existing schema checks retained. Log readiness in the shared wait loop (diagnostics only for other adapters).

Test after force-stop and cold start without manually marking any chat read first. Test ordinary unread, then official and service account unread and restart persistence. Android build and device behavior not verified offline.
