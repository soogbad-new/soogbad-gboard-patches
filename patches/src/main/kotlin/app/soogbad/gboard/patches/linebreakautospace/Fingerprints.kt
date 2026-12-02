package app.soogbad.gboard.patches.linebreakautospace

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.methodCall

internal const val DECODER_CLASS = "Lcom/google/android/keyboard/client/delight5/Decoder;"
internal const val SET_RUNTIME_PARAMS_NATIVE = "setRuntimeParamsNative"

/** Gboard's InputMethodService override; the trace label is a plain string that survives obfuscation. */
internal object OnUpdateSelectionFingerprint : Fingerprint(
    name = "onUpdateSelection",
    returnType = "V",
    parameters = List(6) { "I" },
    strings = listOf("GoogleInputMethodService.onUpdateSelection"),
)

/** The decoder class is not obfuscated; the serialized request is passed straight to native code. */
internal object SetRuntimeParamsFingerprint : Fingerprint(
    definingClass = DECODER_CLASS,
    name = "setRuntimeParams",
    returnType = "Z",
    parameters = listOf("L"),
    filters = listOf(
        methodCall(definingClass = "this", name = SET_RUNTIME_PARAMS_NATIVE, parameters = listOf("[B")),
    ),
)
