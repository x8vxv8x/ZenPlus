package com.smd.zenplus.mixin;

import com.smd.zenplus.compiler.*;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import stanhebben.zenscript.ZenTokener;
import stanhebben.zenscript.compiler.IEnvironmentGlobal;
import stanhebben.zenscript.compiler.EnvironmentScript;
import stanhebben.zenscript.definitions.*;
import stanhebben.zenscript.parser.Token;
import stanhebben.zenscript.parser.expression.ParsedExpression;
import stanhebben.zenscript.statements.*;
import stanhebben.zenscript.type.ZenType;

import static stanhebben.zenscript.ZenTokener.*;

@Mixin(value = ParsedFunction.class, remap = false)
public abstract class FunctionMixin {
    private static final String PARSE = "parse(Lstanhebben/zenscript/ZenTokener;Lstanhebben/zenscript/compiler/IEnvironmentGlobal;Ljava/util/List;)Lstanhebben/zenscript/definitions/ParsedFunction;";

    @Inject(method = PARSE, at = @At(value = "INVOKE", ordinal = 5,
            target = "Lstanhebben/zenscript/ZenTokener;required(ILjava/lang/String;)Lstanhebben/zenscript/parser/Token;"),
            locals = LocalCapture.CAPTURE_FAILHARD, cancellable = true)
    private static void zenplus$body(ZenTokener t, IEnvironmentGlobal env, List<ParsedFunctionArgument> args,
            CallbackInfoReturnable<ParsedFunction> cir, Token name, ZenType type) {
        if (!Syntax.consume(t, T_ASSIGN, T_GT)) return;
        ParsedExpression body = ParsedExpression.read(t, env);
        t.required(T_SEMICOLON, "; expected");
        if (type == ZenType.ANY) type = Inference.result(body, Inference.scope(env, args, name.getPosition()));
        Statement statement = type == ZenType.VOID ? new StatementExpression(body.getPosition(), body)
                : new StatementReturn(body.getPosition(), type, body);
        cir.setReturnValue(new ParsedFunction(name.getPosition(), name.getValue(), args, type, new Statement[]{statement}));
    }

    @ModifyVariable(method = PARSE, at = @At("HEAD"), argsOnly = true)
    private static IEnvironmentGlobal zenplus$scope(IEnvironmentGlobal env) {
        return new EnvironmentScript(env);
    }
}
