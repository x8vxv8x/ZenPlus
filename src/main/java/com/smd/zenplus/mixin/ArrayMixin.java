package com.smd.zenplus.mixin;

import com.smd.zenplus.compiler.ArrayOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import stanhebben.zenscript.compiler.IEnvironmentGlobal;
import stanhebben.zenscript.expression.Expression;
import stanhebben.zenscript.expression.partial.IPartialExpression;
import stanhebben.zenscript.type.*;
import stanhebben.zenscript.util.ZenPosition;

@Mixin(value = ZenType.class, remap = false)
public abstract class ArrayMixin {
    @Inject(method = "memberExpansion", at = @At("RETURN"), cancellable = true)
    private void zenplus$array(ZenPosition pos, IEnvironmentGlobal env, Expression value, String name,
                               CallbackInfoReturnable<IPartialExpression> cir) {
        if (cir.getReturnValue() == null && (Object) this instanceof ZenTypeArrayBasic && ArrayOperation.supports(name))
            cir.setReturnValue(new ArrayOperation(pos, value, name));
    }
}
