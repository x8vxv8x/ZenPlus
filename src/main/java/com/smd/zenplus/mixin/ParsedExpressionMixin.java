package com.smd.zenplus.mixin;

import com.smd.zenplus.compiler.*;
import stanhebben.zenscript.parser.Token;
import static stanhebben.zenscript.ZenTokener.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import stanhebben.zenscript.compiler.EnvironmentScript;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import stanhebben.zenscript.ZenTokener;
import stanhebben.zenscript.compiler.IEnvironmentGlobal;
import stanhebben.zenscript.parser.expression.ParsedExpression;
import stanhebben.zenscript.util.ZenPosition;

@Mixin(value = ParsedExpression.class, remap = false)
public abstract class ParsedExpressionMixin {
    @Shadow private static ParsedExpression readOrOrExpression(ZenPosition pos, ZenTokener t, IEnvironmentGlobal env) {
        throw new AssertionError();
    }

    @Inject(method = "readOrOrExpression", at = @At("RETURN"), cancellable = true)
    private static void zenplus$exit(ZenPosition pos, ZenTokener t, IEnvironmentGlobal env,
                                     CallbackInfoReturnable<ParsedExpression> cir) {
        if (t.peek() == null || !"??".equals(t.peek().getValue())) return;
        ZenPosition op = t.peek().getPosition();
        t.pushMark();
        try {
            t.next();
            if (t.peek() == null || !t.isNext(T_RETURN)) return;
        } finally { t.reset(); }
        t.next();
        t.next();
        ParsedExpression fallback = t.peek() != null && t.isNext(T_SEMICOLON) ? null : ParsedExpression.read(t, env);
        cir.setReturnValue(new ExitIfNull(op, cir.getReturnValue(), fallback));
    }

    @ModifyVariable(method = "readPostfixExpression", at = @At(value = "INVOKE",
            target = "Lstanhebben/zenscript/ZenTokener;peek()Lstanhebben/zenscript/parser/Token;", ordinal = 0),
            index = 3)
    private static ParsedExpression zenplus$safe(ParsedExpression base, ZenPosition pos, ZenTokener t, IEnvironmentGlobal env) {
        while (t.peek() != null) {
            ZenPosition op = t.peek().getPosition();
            if ("matching".equals(t.peek().getValue()) || "splitby".equals(t.peek().getValue())) {
                base = Partition.parse(base, t, env);
            } else if (Syntax.consume(t, T_AS, T_QUEST)) {
                base = new Safe(op, base, null, stanhebben.zenscript.type.ZenType.read(t, env));
            } else if (Syntax.consume(t, T_QUEST, T_SQBROPEN)) {
                ParsedExpression index = ParsedExpression.read(t, env);
                t.required(T_SQBRCLOSE, "] expected");
                base = new Safe(op, base, index, null);
            } else break;
        }
        return base;
    }

    @ModifyVariable(method = "readPrimaryExpression", at = @At("HEAD"), argsOnly = true)
    private static IEnvironmentGlobal zenplus$functionScope(IEnvironmentGlobal env, ZenPosition pos,
                                                            ZenTokener t, IEnvironmentGlobal outer) {
        return t.peek() != null && t.isNext(T_FUNCTION) ? new EnvironmentScript(env) : env;
    }

    @Redirect(method = "readPostfixExpression", at = @At(value = "INVOKE",
            target = "Lstanhebben/zenscript/ZenTokener;optional([I)Lstanhebben/zenscript/parser/Token;"))
    private static Token zenplus$member(ZenTokener t, int[] kinds) {
        Token member = t.optional(kinds);
        return member == null ? t.optional(T_ANY) : member;
    }

    @Shadow
    private static ParsedExpression readUnaryExpression(ZenPosition pos, ZenTokener tokens,
                                                         IEnvironmentGlobal env) {
        throw new AssertionError();
    }

    @Inject(method = "readPrimaryExpression", at = @At("HEAD"), cancellable = true)
    private static void zenplus$number(ZenPosition pos, ZenTokener t, IEnvironmentGlobal env,
                                       CallbackInfoReturnable<ParsedExpression> cir) {
        ParsedExpression explanation = Explain.parse(t, env);
        if (explanation != null) { cir.setReturnValue(explanation); return; }
        ParsedExpression branch = Branches.parse(t, env, ParsedExpressionMixin::readOrOrExpression);
        if (branch != null) { cir.setReturnValue(branch); return; }
        ParsedExpression number = Syntax.number(t);
        if (number != null) cir.setReturnValue(number);
    }

    private static final String ZENPLUS_ARGUMENT = "Lstanhebben/zenscript/parser/expression/ParsedExpression;readAssignExpression(Lstanhebben/zenscript/ZenTokener;Lstanhebben/zenscript/compiler/IEnvironmentGlobal;)Lstanhebben/zenscript/parser/expression/ParsedExpression;";

    @Redirect(method = "readPostfixExpression", at = @At(value = "INVOKE", ordinal = 3, target = ZENPLUS_ARGUMENT))
    private static ParsedExpression zenplus$firstArgument(ZenTokener t, IEnvironmentGlobal env) {
        return NamedCall.argument(t, env);
    }

    @Redirect(method = "readPostfixExpression", at = @At(value = "INVOKE", ordinal = 4, target = ZENPLUS_ARGUMENT))
    private static ParsedExpression zenplus$nextArgument(ZenTokener t, IEnvironmentGlobal env) {
        return NamedCall.argument(t, env);
    }

    @Inject(method = "readAssignExpression", at = @At("HEAD"), cancellable = true)
    private static void zenplus$arrow(ZenTokener t, IEnvironmentGlobal env,
                                      CallbackInfoReturnable<ParsedExpression> cir) {
        Arrow arrow = Arrow.readArrow(t, env);
        if (arrow != null) cir.setReturnValue(arrow);
    }

    @Inject(method = "readUnaryExpression", at = @At("HEAD"), cancellable = true)
    private static void zenplus$prefix(ZenPosition pos, ZenTokener t, IEnvironmentGlobal env,
                                       CallbackInfoReturnable<ParsedExpression> cir) {
        Token op = Syntax.update(t);
        if (op != null) cir.setReturnValue(new Update(op, readUnaryExpression(pos, t, env), false));
    }

    @Inject(method = "readPostfixExpression", at = @At("RETURN"), cancellable = true)
    private static void zenplus$power(ZenPosition pos, ZenTokener tokens, IEnvironmentGlobal env,
                                      CallbackInfoReturnable<ParsedExpression> result) {
        Token update = Syntax.update(tokens);
        if (update != null) result.setReturnValue(new Update(update, result.getReturnValue(), true));
        if (tokens.peek() != null && tokens.isNext(T_MUL)) {
            ZenPosition op = tokens.peek().getPosition();
            if (Syntax.consume(tokens, T_MUL, T_MUL)) {
                result.setReturnValue(new Power(op, result.getReturnValue(),
                        readUnaryExpression(op, tokens, env)));
            }
        }
    }
}
