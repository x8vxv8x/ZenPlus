package com.smd.zenplus.mixin;

import com.smd.zenplus.compiler.Inference;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import stanhebben.zenscript.compiler.IEnvironmentMethod;
import stanhebben.zenscript.expression.*;
import stanhebben.zenscript.parser.expression.ParsedExpressionConditional;
import stanhebben.zenscript.type.ZenType;
import stanhebben.zenscript.util.ZenPosition;

@Mixin(value = ParsedExpressionConditional.class, remap = false)
public abstract class ConditionalMixin {
    @Redirect(method = "compile", at = @At(value = "NEW", target = "stanhebben/zenscript/expression/ExpressionConditional"))
    private ExpressionConditional zenplus$branches(ZenPosition pos, Expression test, Expression yes, Expression no,
                                                  IEnvironmentMethod env, ZenType predicted) {
        Expression[] branches = {yes, no};
        Inference.promote(branches, env);
        return new ExpressionConditional(pos, test, branches[0], branches[1]);
    }
}
