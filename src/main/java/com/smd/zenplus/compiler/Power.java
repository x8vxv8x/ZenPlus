package com.smd.zenplus.compiler;

import stanhebben.zenscript.compiler.IEnvironmentMethod;
import stanhebben.zenscript.expression.Expression;
import stanhebben.zenscript.parser.expression.ParsedExpression;
import stanhebben.zenscript.type.ZenType;
import stanhebben.zenscript.util.ZenPosition;

public final class Power extends ParsedExpression {
    private final ParsedExpression base;
    private final ParsedExpression exponent;

    public Power(ZenPosition pos, ParsedExpression base, ParsedExpression exponent) {
        super(pos);
        this.base = base;
        this.exponent = exponent;
    }

    @Override
    public Expression compile(IEnvironmentMethod env, ZenType predicted) {
        Expression left = base.compile(env, null).eval(env).cast(getPosition(), env, ZenType.DOUBLE);
        Expression right = exponent.compile(env, null).eval(env).cast(getPosition(), env, ZenType.DOUBLE);
        return new TypedExpression(getPosition(), ZenType.DOUBLE, "**",
                TypedExpression.Effect.PURE, left, right) {

            @Override
            public void compile(boolean result, IEnvironmentMethod method) {
                left.compile(true, method);
                right.compile(true, method);
                method.getOutput().invokeStatic("java/lang/Math", "pow", "(DD)D");
                if (!result) method.getOutput().pop(true);
            }
        };
    }
}
