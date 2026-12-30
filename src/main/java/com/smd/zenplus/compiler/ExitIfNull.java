package com.smd.zenplus.compiler;

import org.objectweb.asm.Label;
import stanhebben.zenscript.compiler.IEnvironmentMethod;
import stanhebben.zenscript.expression.*;
import stanhebben.zenscript.parser.expression.ParsedExpression;
import stanhebben.zenscript.statements.StatementReturn;
import stanhebben.zenscript.type.ZenType;
import stanhebben.zenscript.util.*;

public final class ExitIfNull extends ParsedExpression {
    private final ParsedExpression source, fallback;
    private ZenType returnType;
    public ExitIfNull(ZenPosition pos, ParsedExpression source, ParsedExpression fallback) {
        super(pos);
        this.source = source;
        this.fallback = fallback;
    }
    public void bind(ZenType type) { returnType = type; }

    @Override public Expression compile(IEnvironmentMethod env, ZenType predicted) {
        Expression input = source.compile(env, null).eval(env);
        ZenPosition pos = getPosition();
        if (returnType == null || (returnType == ZenType.VOID) != (fallback == null) || !input.getType().isPointer()) {
            env.error(pos, "ZP605 expected nullable initializer and matching function return");
            return new ExpressionInvalid(pos);
        }
        return new Expression(pos) {
            @Override public ZenType getType() { return input.getType(); }
            @Override public void compile(boolean needed, IEnvironmentMethod method) {
                MethodOutput out = method.getOutput();
                Label present = new Label();
                input.compile(true, method);
                out.dup();
                out.ifNonNull(present);
                out.pop();
                new StatementReturn(pos, returnType, fallback).compile(method);
                out.label(present);
                if (!needed) out.pop();
            }
        };
    }
}
