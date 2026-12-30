package com.smd.zenplus.compiler;

import java.util.*;
import stanhebben.zenscript.annotations.OperatorType;
import stanhebben.zenscript.compiler.*;
import stanhebben.zenscript.expression.*;
import stanhebben.zenscript.expression.partial.*;
import stanhebben.zenscript.parser.expression.*;
import stanhebben.zenscript.symbols.SymbolLocal;
import stanhebben.zenscript.type.ZenType;
import stanhebben.zenscript.util.ZenPosition;

/** A method-local read/modify/write binding. Emit the returned expression once per update. */
final class AccessPath {
    private final ZenPosition pos;
    private final IEnvironmentMethod env;
    private final List<Expression> steps = new ArrayList<>();
    private final IPartialExpression ref;
    private final Expression array, index;
    final Expression read;

    AccessPath(ParsedExpression target, ZenPosition pos, IEnvironmentMethod env) {
        this.pos = pos;
        this.env = env;
        Expression receiver = null, key = null;
        if (target instanceof Update.Index) {
            Update.Index access = (Update.Index) target;
            receiver = cache(access.zenplus$value().compile(env, null).eval(env));
            key = cache(access.zenplus$index().compile(env, null).eval(env));
            ref = receiver.getType().binary(pos, env, receiver, key, OperatorType.INDEXGET);
        } else if (target instanceof Update.Member) {
            Update.Member member = (Update.Member) target;
            IPartialExpression owner = member.zenplus$value().compile(env, null);
            if (!(owner instanceof PartialType)) owner = cache(owner.eval(env));
            ref = owner.getMember(target.getPosition(), env, member.zenplus$member());
        } else {
            ref = target.compile(env, null);
        }
        array = receiver;
        index = key;
        read = ref.eval(env);
    }

    private Expression cache(Expression value) {
        SymbolLocal slot = new SymbolLocal(value.getType(), false);
        steps.add(new ExpressionLocalSet(pos, slot, value));
        return new ExpressionLocalGet(pos, slot);
    }

    Expression update(OperatorType op, boolean post, java.util.function.UnaryOperator<Expression> change) {
        ZenType type = read.getType();
        Expression old = cache(read);
        Expression next = cache(change.apply(old).cast(pos, env, type));
        Expression write = array == null ? ref.assign(pos, env, next)
                : array.getType().trinary(pos, env, array, index, next, OperatorType.INDEXSET);
        boolean indexed = array != null;
        return new TypedExpression(pos, type, (post ? "post:" : "pre:") + op.name(),
                TypedExpression.Effect.WRITE, read) {

            @Override public void compile(boolean result, IEnvironmentMethod method) {
                for (Expression step : steps) step.compile(false, method);
                write.compile(indexed, method);
                if (indexed && write.getType() != ZenType.VOID) method.getOutput().pop(write.getType().isLarge());
                if (result) (post ? old : next).compile(true, method);
            }
        };
    }
}
