package app.soogbad.gboard.patches.linebreakautospace

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.soogbad.gboard.patches.shared.Constants.COMPATIBILITY_GBOARD
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.StringReference

private const val RUNTIME =
    "Lapp/soogbad/gboard/extension/linebreakautospace/LineBreakAutoSpaceRuntime;"
private const val SOFT_KEY_DEF = "Lcom/google/android/libraries/inputmethod/metadata/SoftKeyDef;"
private const val KEY_EVENT = "Landroid/view/KeyEvent;"
private const val UI_THREAD_CHECK = "Expected in UI thread, but not."

@Suppress("unused")
val lineBreakAutoSpacePatch = patch(
    name = "Auto-Space Before Line Breaks",
    description = "Adds Gboard's automatic space after . , ? and ! when a line break follows the cursor " +
        "in multiline fields, just like at the end of the text. Follows Gboard's own " +
        "\"Auto-space after punctuation\" setting.",
) {
    compatibleWith(COMPATIBILITY_GBOARD)

    extendWith("extensions/extension.mpe")

    execute {
        OnUpdateSelectionFingerprint.method.addInstructions(
            0,
            "invoke-static/range {p0 .. p6}, $RUNTIME->onUpdateSelection(Ljava/lang/Object;IIIIII)V",
        )

        findInputEventMethod().addInstructions(
            0,
            "invoke-static {p0, p1}, $RUNTIME->onInputEvent(Ljava/lang/Object;Ljava/lang/Object;)V",
        )

        // The request is observed right after the native call: the null check above it branches straight to that call.
        val nativeCall = SetRuntimeParamsFingerprint.instructionMatches.single()
        val request = (nativeCall.instruction as FiveRegisterInstruction).registerC
        SetRuntimeParamsFingerprint.method.addInstructions(
            nativeCall.index + 1,
            "invoke-static {v$request}, $RUNTIME->onRuntimeParams([B)V",
        )
    }
}

/**
 * The keyboard service's soft-key event entry: the instance method taking only the event class,
 * which is the class holding both a SoftKeyDef and a KeyEvent.
 */
private fun findInputEventMethod(): MutableMethod {
    val service = mutableClassDefBy(OnUpdateSelectionFingerprint.classDef)
    val candidates = service.methods.filter { method ->
        method.returnType == "V" &&
            !AccessFlags.STATIC.isSet(method.accessFlags) &&
            method.parameterTypes.size == 1 &&
            isSoftKeyEventClass(method.parameterTypes.single().toString())
    }
    val entry = candidates.singleOrNull()
        ?: candidates.singleOrNull { it.containsString(UI_THREAD_CHECK) }
        ?: throw PatchException(
            "Expected one soft-key event entry in ${service.type}, found ${candidates.map { it.name }}",
        )
    return entry
}

private fun isSoftKeyEventClass(type: String): Boolean {
    if (!type.startsWith("L")) return false
    val fieldTypes = classDefByOrNull(type)?.fields?.map { it.type }?.toSet() ?: return false
    return SOFT_KEY_DEF in fieldTypes && KEY_EVENT in fieldTypes
}

private fun MutableMethod.containsString(value: String) =
    implementation?.instructions?.any { instruction ->
        ((instruction as? ReferenceInstruction)?.reference as? StringReference)?.string == value
    } == true
