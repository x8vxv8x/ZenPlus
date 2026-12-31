package com.smd.zenplus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import stanhebben.zenscript.expression.ExpressionString;

@Mixin(value = ExpressionString.class, remap = false)
public interface StringLiteralAccess {
    @Accessor("value") String zenplus$text();
}
