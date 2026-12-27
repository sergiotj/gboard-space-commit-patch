# Patches

> Generated from `patches-list.json` — **v1.2.0** (`main`) · **2 patches** across **1 app** · back to [README](README.md)

---

## Gboard (com.google.android.inputmethod.latin)

**Supported versions:** `18.8.3.1022711984-release-arm64-v8a`

| Patch | Details |
|---|---|
| **Make debuggable** | Marks Gboard as debuggable so its data, such as the learned words and dictionaries, can be read with `adb shell run-as`. Only for troubleshooting: any computer you allow USB debugging from can then read Gboard's data. |
| **Space commits suggestion** | Makes the spacebar commit the middle suggestion like SwiftKey does, instead of only autocorrecting when Gboard is confident. Next-word predictions are never committed by space. Can be turned off in Gboard Settings → Text correction. |

---
