package com.smd.zenplus.mixin;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.Accessor;
import com.smd.zenplus.compiler.Arrow;
import stanhebben.zenscript.statements.StatementReturn;
import stanhebben.zenscript.type.ZenType;

@Mixin(value = StatementReturn.class, remap = false)
public interface ReturnAccess extends Arrow.ReturnType {
    @Accessor("returnType") ZenType zenplus$declaredResult();
    @Mutable @Accessor("returnType") void zenplus$result(ZenType type);
}
