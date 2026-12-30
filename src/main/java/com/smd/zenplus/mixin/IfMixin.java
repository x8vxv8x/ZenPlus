package com.smd.zenplus.mixin;

import com.smd.zenplus.compiler.Narrow;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import stanhebben.zenscript.compiler.IEnvironmentMethod;
import stanhebben.zenscript.parser.expression.ParsedExpression;
import stanhebben.zenscript.statements.*;

@Mixin(value = StatementIf.class, remap = false)
public abstract class IfMixin {
    @Shadow @Final private ParsedExpression condition;
    @Shadow @Final private Statement onThen;

    @Redirect(method = "compile", at = @At(value = "INVOKE",
            target = "Lstanhebben/zenscript/statements/Statement;compile(Lstanhebben/zenscript/compiler/IEnvironmentMethod;)V"))
    private void zenplus$branch(Statement body, IEnvironmentMethod env) {
        body.compile(Narrow.branch(env, condition, body == onThen));
    }
}
