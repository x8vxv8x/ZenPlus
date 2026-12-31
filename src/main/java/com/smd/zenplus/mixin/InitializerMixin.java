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
    private Expression zenplus$convertInitializer(Expression value, IEnvironmentMethod env) {
        if (value == null || type == null || value.getType() == type) return value;
        // Numeric promotion can leave a wider operand than the declared local's store accepts.
        ZenType source = value.getType();
        if (source == ZenType.STRING && type.toJavaClass() == java.util.UUID.class)
            return new com.smd.zenplus.compiler.UuidInitializer(value, type, env);
        if (type != ZenType.ANY && (type.isPointer() || type.getNumberType() <= 0
                || source == null || source.isPointer() || source.getNumberType() <= 0)) return value;
        return value.cast(value.getPosition(), env, type);
    }
}
