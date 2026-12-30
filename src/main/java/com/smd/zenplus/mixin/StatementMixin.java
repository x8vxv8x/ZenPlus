package com.smd.zenplus.mixin;

import com.smd.zenplus.compiler.Aliases;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import stanhebben.zenscript.ZenTokener;
import stanhebben.zenscript.compiler.IEnvironmentGlobal;
import stanhebben.zenscript.compiler.EnvironmentScript;
import stanhebben.zenscript.statements.Statement;
import stanhebben.zenscript.type.ZenType;

@Mixin(value = Statement.class, remap = false)
public abstract class StatementMixin {
    @Redirect(method = "read", at = @At(value = "INVOKE",
            target = "Lstanhebben/zenscript/parser/expression/ParsedExpression;read(Lstanhebben/zenscript/ZenTokener;Lstanhebben/zenscript/compiler/IEnvironmentGlobal;)Lstanhebben/zenscript/parser/expression/ParsedExpression;"))
    private static stanhebben.zenscript.parser.expression.ParsedExpression zenplus$expression(ZenTokener t, IEnvironmentGlobal env,
            ZenTokener parser, IEnvironmentGlobal outer, ZenType type) {
        stanhebben.zenscript.parser.expression.ParsedExpression expr =
                stanhebben.zenscript.parser.expression.ParsedExpression.read(t, env);
        if (expr instanceof com.smd.zenplus.compiler.ExitIfNull)
            ((com.smd.zenplus.compiler.ExitIfNull) expr).bind(type);
        return expr;
    }

    @Inject(method = "read", at = @At("HEAD"), cancellable = true)
    private static void zenplus$alias(ZenTokener t, IEnvironmentGlobal env, ZenType type,
                                       CallbackInfoReturnable<Statement> cir) {
        Statement alias = Aliases.declaration(t, env);
        if (alias != null) cir.setReturnValue(alias);
    }

    @ModifyVariable(method = "read", at = @At("HEAD"), argsOnly = true)
    private static IEnvironmentGlobal zenplus$block(IEnvironmentGlobal env, ZenTokener t,
                                                    IEnvironmentGlobal outer, ZenType type) {
        return t.peek() != null && t.isNext(ZenTokener.T_AOPEN) ? new EnvironmentScript(env) : env;
    }
}
