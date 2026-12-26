package io.github.sergiotj.patches.gboard.spacecommit

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.literal
import com.android.tools.smali.dexlib2.AccessFlags

internal const val LATIN_IME_CLASS = "Lcom/google/android/apps/inputmethod/libs/latin5/LatinIme;"

/**
 * LatinIme's key handler for the Latin decoder: `boolean L(KeyEvent)`.
 *
 * It starts by consuming the "held" candidate (a candidate that is selected but not yet
 * committed) and commits it when the key is a separator (space, enter, ...). We hook its start
 * so that, on space, the best recommendation becomes the held candidate.
 *
 * LatinIme is not obfuscated. The method is found by its shape: the delete key code (67) and
 * the internal key code -10055, both used in this order only in this method.
 */
internal object LatinImeKeyHandlerFingerprint : Fingerprint(
    definingClass = LATIN_IME_CLASS,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf("L"),
    filters = listOf(
        literal(67),
        literal(-10055),
    ),
)

/**
 * The candidate kind enum (RECOMMENDATION, RAW, PREDICTION, ...). Its constant names are kept
 * as strings, so this survives obfuscation.
 */
internal object CandidateKindEnumFingerprint : Fingerprint(
    name = "<clinit>",
    strings = listOf("RECOMMENDATION", "RAW", "PREDICTION", "APP_COMPLETION"),
)

/**
 * Delight5 SuggestionCandidateSupplier, found by the class name it logs with.
 */
internal object SuggestionCandidateSupplierFingerprint : Fingerprint(
    name = "<clinit>",
    strings = listOf("com/google/android/apps/inputmethod/libs/delight5/SuggestionCandidateSupplier"),
)
