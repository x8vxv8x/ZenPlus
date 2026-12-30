package com.smd.zenplus.mixin;

import com.smd.zenplus.compiler.AnyBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import stanhebben.zenscript.compiler.IEnvironmentGlobal;
import stanhebben.zenscript.expression.Expression;
import stanhebben.zenscript.type.ZenType;
import stanhebben.zenscript.util.ZenPosition;

@Mixin(value = Expression.class, remap = false)
public abstract class AnyMixin {
    @Inject(method = "cast", at = @At("HEAD"), cancellable = true)
    private void zenplus$any(ZenPosition pos, IEnvironmentGlobal env, ZenType target,
                              CallbackInfoReturnable<Expression> cir) {
        if (target != ZenType.ANY) return;
        Expression value = (Expression) (Object) this;
        ZenType type = value.getType();
        if (type == ZenType.STRING || type == ZenType.BOOL || (!type.isPointer() && type.getNumberType() > 0))
            cir.setReturnValue(new AnyBox(pos, value));
    }
}
