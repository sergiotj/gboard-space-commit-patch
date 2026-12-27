package io.github.sergiotj.patches.gboard.debuggable

import app.morphe.patcher.patch.resourcePatch
import io.github.sergiotj.patches.gboard.shared.Constants.COMPATIBILITY_GBOARD

private const val ANDROID_NS = "http://schemas.android.com/apk/res/android"

@Suppress("unused")
val debuggablePatch = resourcePatch(
    name = "Make debuggable",
    description = "Marks Gboard as debuggable so its data, such as the learned words and " +
        "dictionaries, can be read with `adb shell run-as`. Only for troubleshooting: " +
        "any computer you allow USB debugging from can then read Gboard's data.",
    default = false,
) {
    compatibleWith(COMPATIBILITY_GBOARD)

    execute {
        document("AndroidManifest.xml").use { document ->
            val application = document.getElementsByTagName("application").item(0)
                as org.w3c.dom.Element
            application.setAttributeNS(ANDROID_NS, "android:debuggable", "true")
        }
    }
}
