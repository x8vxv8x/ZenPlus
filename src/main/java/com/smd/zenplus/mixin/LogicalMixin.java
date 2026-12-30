package com.smd.zenplus.mixin;

import com.smd.zenplus.compiler.Narrow;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import stanhebben.zenscript.compiler.IEnvironmentMethod;
import stanhebben.zenscript.parser.expression.*;

@Mixin(value = {ParsedExpressionAndAnd.class, ParsedExpressionOrOr.class}, remap = false)
public abstract class LogicalMixin {

    @ModifyArg(method = "compile", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lstanhebben/zenscript/parser/expression/ParsedExpression;compile(Lstanhebben/zenscript/compiler/IEnvironmentMethod;Lstanhebben/zenscript/type/ZenType;)Lstanhebben/zenscript/expression/partial/IPartialExpression;"), index = 0)
    private IEnvironmentMethod zenplus$rightScope(IEnvironmentMethod env) {
        ParsedExpression left = ((com.smd.zenplus.compiler.Explain.Logical) this).zenplus$left();
        return Narrow.branch(env, left, (Object) this instanceof ParsedExpressionAndAnd);
    }
}
