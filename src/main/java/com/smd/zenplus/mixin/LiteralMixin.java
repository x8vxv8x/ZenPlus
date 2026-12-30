package com.smd.zenplus.mixin;

import com.smd.zenplus.compiler.Inference;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import stanhebben.zenscript.compiler.IEnvironmentMethod;
import stanhebben.zenscript.expression.*;
import stanhebben.zenscript.parser.expression.ParsedExpressionArray;
import stanhebben.zenscript.type.*;
import stanhebben.zenscript.util.ZenPosition;

@Mixin(value = ParsedExpressionArray.class, remap = false)
public abstract class LiteralMixin {
    @Redirect(method = "compile", at = @At(value = "NEW", target = "stanhebben/zenscript/expression/ExpressionArray"))
    private ExpressionArray zenplus$numbers(ZenPosition pos, ZenTypeArrayBasic type, Expression[] items,
                                           IEnvironmentMethod env, ZenType predicted) {
        if (predicted == null) Inference.promote(items, env);
        return new ExpressionArray(pos, type, items);
    }
}
