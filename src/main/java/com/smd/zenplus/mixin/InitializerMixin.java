package com.smd.zenplus.mixin;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import stanhebben.zenscript.compiler.IEnvironmentMethod;
import stanhebben.zenscript.expression.Expression;
import stanhebben.zenscript.statements.StatementVar;
import stanhebben.zenscript.type.ZenType;

@Mixin(value = StatementVar.class, remap = false)
public abstract class InitializerMixin {
    @Shadow @Final private ZenType type;

    @ModifyVariable(method = "compile", at = @At("STORE"), ordinal = 0)
    private Expression zenplus$box(Expression value, IEnvironmentMethod env) {
        if (value == null || type != ZenType.ANY || value.getType() == type) return value;
        return value.cast(value.getPosition(), env, type);
    }
}
