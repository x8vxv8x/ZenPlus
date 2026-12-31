package com.smd.zenplus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import stanhebben.zenscript.expression.*;

@Mixin(value = ExpressionLocalGet.class, remap = false)
public interface LocalReadAccess {
    @Accessor("variable") stanhebben.zenscript.symbols.SymbolLocal zenplus$variable();
}
