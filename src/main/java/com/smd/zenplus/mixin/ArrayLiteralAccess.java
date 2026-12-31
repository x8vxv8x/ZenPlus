package com.smd.zenplus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import stanhebben.zenscript.expression.*;

@Mixin(value = ExpressionArray.class, remap = false)
public interface ArrayLiteralAccess {
    @Accessor("contents") Expression[] zenplus$contents();
}
