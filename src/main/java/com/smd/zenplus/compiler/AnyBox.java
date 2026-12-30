package com.smd.zenplus.compiler;

import stanhebben.zenscript.compiler.IEnvironmentMethod;
import stanhebben.zenscript.expression.Expression;
import stanhebben.zenscript.type.ZenType;
import stanhebben.zenscript.util.ZenPosition;

public final class AnyBox extends Expression {
    private final Expression value;
    public AnyBox(ZenPosition pos, Expression value) {
        super(pos);
        this.value = value;
    }
    @Override public ZenType getType() { return ZenType.ANY; }
    @Override public void compile(boolean needed, IEnvironmentMethod env) {
        ZenType type = value.getType();
        value.compile(true, env);
        env.getOutput().invokeStatic(type.getAnyClassName(env).replace('.', '/'), "valueOf",
                "(" + type.getSignature() + ")" + ZenType.ANY.getSignature());
        if (!needed) env.getOutput().pop();
    }
}
