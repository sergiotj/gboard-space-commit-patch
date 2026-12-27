package io.github.sergiotj.patches.gboard.spacecommit

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.resourcePatch
import io.github.sergiotj.patches.gboard.shared.Constants.COMPATIBILITY_GBOARD
import org.w3c.dom.Element

/** SharedPreferences key of the on/off switch. Read by the bytecode patch on every space. */
internal const val SPACE_COMMIT_PREF_KEY = "morphe_space_commit_suggestion"

private const val CORRECTION_SETTINGS_XML = "res/xml/setting_correction.xml"
private const val ANDROID_NS = "http://schemas.android.com/apk/res/android"

/**
 * Adds a switch to Settings → Text correction, in the first category (next to Auto-correction).
 *
 * The switch is a plain persistent SwitchPreferenceCompat, so it is stored in Gboard's default
 * SharedPreferences, the same file Gboard keeps its own settings in. It is on by default.
 */
internal val spaceCommitSettingsPatch = resourcePatch {
    compatibleWith(COMPATIBILITY_GBOARD)

    execute {
        document(CORRECTION_SETTINGS_XML).use { document ->
            val screen = document.documentElement
            val category = (0 until screen.childNodes.length)
                .map { screen.childNodes.item(it) }
                .filterIsInstance<Element>()
                .firstOrNull { it.tagName.endsWith("PreferenceCategory") }
                ?: throw PatchException("No preference category in $CORRECTION_SETTINGS_XML")

            val alreadyAdded = (0 until category.childNodes.length)
                .map { category.childNodes.item(it) }
                .filterIsInstance<Element>()
                .any { it.getAttributeNS(ANDROID_NS, "key") == SPACE_COMMIT_PREF_KEY }
            if (alreadyAdded) return@use

            val switch = document.createElement("SwitchPreferenceCompat").apply {
                setAttributeNS(ANDROID_NS, "android:persistent", "true")
                setAttributeNS(ANDROID_NS, "android:key", SPACE_COMMIT_PREF_KEY)
                setAttributeNS(ANDROID_NS, "android:defaultValue", "true")
                setAttributeNS(ANDROID_NS, "android:title", "Space commits suggestion")
                setAttributeNS(
                    ANDROID_NS,
                    "android:summary",
                    "Pressing space while typing a word enters the middle suggestion, like SwiftKey",
                )
            }

            // Right after the first preference of the category (Auto-correction).
            val firstPreference = (0 until category.childNodes.length)
                .map { category.childNodes.item(it) }
                .firstOrNull { it is Element }
            val insertBefore = firstPreference?.nextSibling
            category.insertBefore(switch, insertBefore)
        }
    }
}
