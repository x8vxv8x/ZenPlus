package com.smd.zenplus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import stanhebben.zenscript.expression.*;

@Mixin(value = ExpressionMap.class, remap = false)
public interface MapLiteralAccess {
    @Accessor("keys") Expression[] zenplus$keys();
    @Accessor("values") Expression[] zenplus$values();
}
