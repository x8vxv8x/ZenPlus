package com.smd.zenplus.compiler;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import stanhebben.zenscript.expression.Expression;
import stanhebben.zenscript.type.ZenType;
import stanhebben.zenscript.util.ZenPosition;

/** Metadata on the actual CRT bytecode node. Children are for inspection, never re-emission. */
public abstract class TypedExpression extends Expression {
    public enum Effect { PURE, UNKNOWN, WRITE }

    private final ZenType type;
    public final String operation;
    public final List<Expression> operands;
    public final Effect effect;

    protected TypedExpression(ZenPosition position, ZenType type, String operation,
                              Effect localEffect, Expression... operands) {
        super(position);
        this.type = type;
        this.operation = operation;
        this.operands = Collections.unmodifiableList(Arrays.asList(operands.clone()));
        Effect combined = localEffect;
        for (Expression operand : operands) {
            Effect child = operand instanceof TypedExpression
                    ? ((TypedExpression) operand).effect : Effect.UNKNOWN;
            if (child == Effect.WRITE || combined == Effect.PURE) combined = child;
        }
        effect = combined;
    }

    @Override public final ZenType getType() { return type; }
}
