package io.github.sergiotj.patches.gboard.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

object Constants {
    val COMPATIBILITY_GBOARD = Compatibility(
        name = "Gboard",
        packageName = "com.google.android.inputmethod.latin",
        // Gboard is published on APKMirror as an APK bundle.
        apkFileType = ApkFileType.APKM,
        appIconColor = 0x1A73E8,
        targets = listOf(
            // Tested version (same as jasonwu1994/Gboard-patches).
            AppTarget(version = "18.8.3.1022711984-release-arm64-v8a"),
            // The patch finds its targets by structure and strings, not obfuscated names,
            // so it is expected to keep working on newer versions.
            AppTarget(version = null, isExperimental = true),
        ),
    )
}
