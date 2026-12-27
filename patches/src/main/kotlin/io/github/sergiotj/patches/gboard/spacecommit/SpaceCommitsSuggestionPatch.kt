package io.github.sergiotj.patches.gboard.spacecommit

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.addMethod
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import io.github.sergiotj.patches.gboard.shared.Constants.COMPATIBILITY_GBOARD

private const val HELPER_NAME = "morphe_holdBestSuggestionOnSpace"
private const val KEYCODE_SPACE = 62
private const val RECOMMENDATION = "RECOMMENDATION"

@Suppress("unused")
val spaceCommitsSuggestionPatch = bytecodePatch(
    name = "Space commits suggestion",
    description = "Makes the spacebar commit the middle suggestion like SwiftKey does, " +
        "instead of only autocorrecting when Gboard is confident. " +
        "Next-word predictions are never committed by space. " +
        "Can be turned off in Gboard Settings → Text correction.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_GBOARD)

    dependsOn(spaceCommitSettingsPatch)

    execute {
        val keyHandler = LatinImeKeyHandlerFingerprint.method
        val latinIme = LatinImeKeyHandlerFingerprint.classDef
        val keyEventType = keyHandler.parameterTypes.single().toString()

        val handlerRefs = keyHandler.instructions.mapNotNull { instruction ->
            (instruction as? ReferenceInstruction)?.let { instruction.opcode to it.reference }
        }

        // The key code getter: the first `int()` method called on the key event.
        val keyCodeGetter = handlerRefs.firstNotNullOfOrNull { (opcode, reference) ->
            (reference as? MethodReference)?.takeIf {
                opcode == Opcode.INVOKE_VIRTUAL &&
                    it.definingClass == keyEventType &&
                    it.returnType == "I" &&
                    it.parameterTypes.isEmpty()
            }
        } ?: throw PatchException("Key code getter not found in ${keyHandler.name}")

        // The held candidate: a field of LatinIme that the handler both reads and clears.
        val readFields = handlerRefs.filter { it.first == Opcode.IGET_OBJECT }
            .mapNotNull { it.second as? FieldReference }
            .filter { it.definingClass == latinIme.type }
        val writtenFields = handlerRefs.filter { it.first == Opcode.IPUT_OBJECT }
            .mapNotNull { it.second as? FieldReference }
            .filter { it.definingClass == latinIme.type }
            .map { it.name to it.type }
            .toSet()
        val candidateKindType = CandidateKindEnumFingerprint.classDef.type
        val heldCandidateField = readFields.firstOrNull { field ->
            (field.name to field.type) in writtenFields &&
                classDefBy(field.type).fields.any { it.type == candidateKindType }
        } ?: throw PatchException("Held candidate field not found in ${keyHandler.name}")
        val candidateType = heldCandidateField.type
        val candidateKindField = classDefBy(candidateType).fields
            .singleOrNull { it.type == candidateKindType }
            ?: throw PatchException("Candidate kind field not found in $candidateType")

        // The suggestion supplier owned by LatinIme, and its list of current candidates.
        val supplier = SuggestionCandidateSupplierFingerprint.classDef
        val supplierField = latinIme.fields.singleOrNull { it.type == supplier.type }
            ?: throw PatchException("Suggestion supplier field not found in ${latinIme.type}")
        // The paging getter reads the candidate list with list.subList(...).
        val candidateListField = supplier.methods.firstNotNullOfOrNull { method ->
            val refs = method.implementation?.instructions
                ?.mapNotNull { (it as? ReferenceInstruction)?.reference }
                ?: return@firstNotNullOfOrNull null
            if (refs.none { it is MethodReference && it.name == "subList" }) return@firstNotNullOfOrNull null
            refs.firstNotNullOfOrNull { ref ->
                (ref as? FieldReference)?.takeIf {
                    it.definingClass == supplier.type && it.type == "Ljava/util/List;"
                }
            }
        } ?: throw PatchException("Candidate list field not found in ${supplier.type}")

        // The candidate list field is package-private and LatinIme is in another package,
        // so make it public or the runtime throws IllegalAccessError when the helper reads it.
        mutableClassDefBy(supplier.type).fields
            .first { it.name == candidateListField.name && it.type == "Ljava/util/List;" }
            .apply {
                setAccessFlags(
                    (accessFlags and (AccessFlags.PRIVATE.value or AccessFlags.PROTECTED.value).inv()) or
                        AccessFlags.PUBLIC.value,
                )
            }

        // A Context to read the on/off switch: LatinIme's superclass (AbstractIme) keeps one.
        val imeBase = classDefBy(latinIme.superclass!!)
        val contextField = imeBase.fields.singleOrNull { it.type == "Landroid/content/Context;" }
            ?: throw PatchException("Context field not found in ${imeBase.type}")
        val contextRef = "${imeBase.type}->${contextField.name}:Landroid/content/Context;"

        val held = "${latinIme.type}->${heldCandidateField.name}:$candidateType"
        val supplierRef = "${latinIme.type}->${supplierField.name}:${supplier.type}"
        val listRef = "${supplier.type}->${candidateListField.name}:Ljava/util/List;"
        val kindRef = "$candidateType->${candidateKindField.name}:$candidateKindType"
        val getterRef = "$keyEventType->${keyCodeGetter.name}()I"

        // On space, if no candidate is held yet, hold the first RECOMMENDATION candidate.
        // The original handler then commits it, exactly as if it had been tapped.
        latinIme.addMethod(
            name = HELPER_NAME,
            accessFlags = listOf(AccessFlags.PRIVATE, AccessFlags.STATIC),
            returnType = "V",
            parameters = listOf(latinIme.type, keyEventType),
            smali = """
                invoke-virtual {p1}, $getterRef
                move-result v0
                const/16 v1, $KEYCODE_SPACE
                if-ne v0, v1, :done

                iget-object v0, p0, $contextRef
                if-eqz v0, :done
                invoke-static {v0}, Landroid/preference/PreferenceManager;->getDefaultSharedPreferences(Landroid/content/Context;)Landroid/content/SharedPreferences;
                move-result-object v0
                const-string v1, "$SPACE_COMMIT_PREF_KEY"
                const/4 v2, 0x1
                invoke-interface {v0, v1, v2}, Landroid/content/SharedPreferences;->getBoolean(Ljava/lang/String;Z)Z
                move-result v0
                if-eqz v0, :done

                iget-object v0, p0, $held
                if-nez v0, :done

                iget-object v0, p0, $supplierRef
                if-eqz v0, :done
                iget-object v0, v0, $listRef
                if-eqz v0, :done

                invoke-interface {v0}, Ljava/util/List;->size()I
                move-result v1
                const/4 v2, 0x0

                :loop
                if-ge v2, v1, :done
                invoke-interface {v0, v2}, Ljava/util/List;->get(I)Ljava/lang/Object;
                move-result-object v3
                instance-of v4, v3, $candidateType
                if-eqz v4, :next
                check-cast v3, $candidateType
                iget-object v4, v3, $kindRef
                if-eqz v4, :next
                invoke-virtual {v4}, Ljava/lang/Enum;->name()Ljava/lang/String;
                move-result-object v4
                const-string v5, "$RECOMMENDATION"
                invoke-virtual {v5, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
                move-result v4
                if-eqz v4, :next
                iput-object v3, p0, $held
                goto :done

                :next
                add-int/lit8 v2, v2, 0x1
                goto :loop

                :done
                return-void
            """,
        )

        keyHandler.addInstructions(
            0,
            "invoke-static {p0, p1}, ${latinIme.type}->$HELPER_NAME(${latinIme.type}$keyEventType)V",
        )
    }
}
