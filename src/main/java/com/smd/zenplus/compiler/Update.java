package com.smd.zenplus.compiler;

import stanhebben.zenscript.ZenTokener;
import stanhebben.zenscript.annotations.OperatorType;
import stanhebben.zenscript.compiler.*;
import stanhebben.zenscript.expression.*;
import stanhebben.zenscript.parser.Token;
import stanhebben.zenscript.parser.expression.*;
import stanhebben.zenscript.type.ZenType;
import stanhebben.zenscript.util.ZenPosition;

public final class Update extends ParsedExpression {
    public interface Member {
        ParsedExpression zenplus$value();
        String zenplus$member();
    }

    public interface Index {
        ParsedExpression zenplus$value();
        ParsedExpression zenplus$index();
    }

    private final ParsedExpression target;
    private final boolean post;
    private final OperatorType op;

    public Update(Token token, ParsedExpression target, boolean post) {
        super(token.getPosition());
        this.target = target;
        this.post = post;
        op = token.getType() == ZenTokener.T_PLUS ? OperatorType.ADD : OperatorType.SUB;
    }

    @Override
    public Expression compile(IEnvironmentMethod env, ZenType predicted) {
        ZenPosition pos = getPosition();
        AccessPath path = new AccessPath(target, pos, env);
        ZenType type = path.read.getType();
        if (type.getNumberType() <= 0) {
            env.error(pos, "ZP201 numeric lvalue required");
            return new ExpressionInvalid(pos);
        }
        Expression one = new ExpressionInt(pos, 1, ZenType.INT).cast(pos, env, type);
        return path.update(op, post, old -> type.binary(pos, env, old, one, op));
    }
}
