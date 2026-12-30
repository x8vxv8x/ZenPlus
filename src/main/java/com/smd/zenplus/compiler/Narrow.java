package com.smd.zenplus.compiler;

import stanhebben.zenscript.annotations.OperatorType;
import stanhebben.zenscript.compiler.*;
import stanhebben.zenscript.expression.*;
import stanhebben.zenscript.expression.partial.*;
import stanhebben.zenscript.parser.expression.*;
import stanhebben.zenscript.symbols.SymbolLocal;
import stanhebben.zenscript.type.ZenType;

public final class Narrow {
    public interface Variable { String zenplus$name(); }
    public interface Test { ParsedExpression zenplus$base(); ZenType zenplus$type(); }
    public interface Unary { ParsedExpression zenplus$value(); OperatorType zenplus$operator(); }

    private Narrow() {}

    public static IEnvironmentMethod branch(IEnvironmentMethod env, ParsedExpression condition, boolean truth) {
        if (condition instanceof Unary && ((Unary) condition).zenplus$operator() == OperatorType.NOT)
            return branch(env, ((Unary) condition).zenplus$value(), !truth);
        if ((truth && condition instanceof ParsedExpressionAndAnd) ||
                (!truth && condition instanceof ParsedExpressionOrOr)) {
            Explain.Logical both = (Explain.Logical) condition;
            return branch(branch(env, both.zenplus$left(), truth), both.zenplus$right(), truth);
        }
        if (!truth || !(condition instanceof Test)) return env;
        Test test = (Test) condition;
        if (!(test.zenplus$base() instanceof Variable)) return env;
        String name = ((Variable) test.zenplus$base()).zenplus$name();
        IPartialExpression original = env.getValue(name, condition.getPosition());
        if (!(original instanceof ExpressionArgument || original instanceof PartialLocal &&
                ((SymbolLocal) original.toSymbol()).isFinal())) return env;
        ZenType target = test.zenplus$type();
        if (!target.isPointer() || target == original.getType() || target == ZenType.ANY) return env;
        Class<?> from = original.getType().toJavaClass(), to = target.toJavaClass();
        if (from == null || to == null || !from.isAssignableFrom(to) || from == to) return env;
        EnvironmentScope scope = new EnvironmentScope(env);
        Expression source = original.eval(env);
        scope.putValue(name, pos -> new Expression(pos) {
            @Override public ZenType getType() { return target; }
            @Override public void compile(boolean result, IEnvironmentMethod method) {
                source.compile(result, method);
                if (result) method.getOutput().checkCast(target.toASMType().getInternalName());
            }
        }, condition.getPosition());
        return scope;
    }
}
