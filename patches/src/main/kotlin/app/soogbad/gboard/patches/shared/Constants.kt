package app.soogbad.gboard.patches.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

object Constants {
    // Matches jasonwu1994/Gboard-patches so Morphe Manager offers the same original APK for both sources.
    val COMPATIBILITY_GBOARD = Compatibility(
        name = "Gboard",
        packageName = "com.google.android.inputmethod.latin",
        apkFileType = ApkFileType.APK,
        appIconColor = 0x1A73E8,
        signatures = setOf(
            "7ce83c1b71f3d572fed04c8d40c5cb10ff75e6d87d9df6fbd53f0468c2905053",
            "f0fd6c5b410f25cb25c3b53346c8972fae30f8ee7411df910480ad6b2d60db83",
        ),
        targets = listOf(
            AppTarget(version = "18.5.4.993608717-release-arm64-v8a"),
            // Hooks are found by structure, so newer versions are expected to work but are untested.
            AppTarget(version = null, isExperimental = true),
        ),
    )
}
