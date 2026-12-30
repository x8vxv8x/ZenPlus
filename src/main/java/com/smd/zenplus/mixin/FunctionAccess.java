package com.smd.zenplus.mixin;

import com.smd.zenplus.compiler.NamedCall;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import java.util.List;
import stanhebben.zenscript.definitions.ParsedFunctionArgument;
import stanhebben.zenscript.expression.partial.PartialStaticGenerated;

@Mixin(value = PartialStaticGenerated.class, remap = false)
public interface FunctionAccess extends NamedCall.Signature {
    @Accessor("arguments") List<ParsedFunctionArgument> zenplus$arguments();
}
