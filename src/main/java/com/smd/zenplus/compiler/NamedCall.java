package com.smd.zenplus.compiler;

import java.util.*;
import stanhebben.zenscript.ZenTokener;
import stanhebben.zenscript.compiler.*;
import stanhebben.zenscript.definitions.ParsedFunctionArgument;
import stanhebben.zenscript.expression.*;
import stanhebben.zenscript.expression.partial.IPartialExpression;
import stanhebben.zenscript.parser.Token;
import stanhebben.zenscript.parser.expression.ParsedExpression;
import stanhebben.zenscript.symbols.SymbolLocal;
import stanhebben.zenscript.type.ZenType;
import stanhebben.zenscript.util.ZenPosition;

public final class NamedCall extends ParsedExpression {
    public interface Signature { List<ParsedFunctionArgument> zenplus$arguments(); }

    private final String name;
    private final ParsedExpression value;

    private NamedCall(Token label, ParsedExpression value) {
        super(label.getPosition());
        this.name = label.getValue();
        this.value = value;
    }

    public static ParsedExpression argument(ZenTokener tokens, IEnvironmentGlobal env) {
        Token label = tokens.peek();
        if (label != null && label.getType() == ZenTokener.T_ID) {
            tokens.pushMark();
            boolean named;
            try {
                tokens.next();
                named = tokens.optional(ZenTokener.T_COLON) != null;
            } finally { tokens.reset(); }
            if (named) {
                tokens.next();
                tokens.next();
                return new NamedCall(label, read(tokens, env));
            }
        }
        return read(tokens, env);
    }

    @Override public Expression compile(IEnvironmentMethod env, ZenType predicted) {
        return error(env, getPosition(), "named arguments require a script function");
    }

    private static Expression error(IEnvironmentMethod env, ZenPosition pos, String message) {
        env.error(pos, "ZP410 " + message);
        return new ExpressionInvalid(pos);
    }

    public static Expression bind(ParsedExpression receiver, List<ParsedExpression> args, IEnvironmentMethod env) {
        ZenPosition pos = receiver.getPosition();
        IPartialExpression fn = receiver.compile(env, null);
        if (!(fn instanceof Signature)) return error(env, pos, "named arguments require a script function");
        List<ParsedFunctionArgument> params = ((Signature) fn).zenplus$arguments();
        Map<String, Integer> index = new HashMap<>();
        for (int i = 0; i < params.size(); i++) index.put(params.get(i).getName(), i);
        Expression[] ordered = new Expression[params.size()];
        List<Expression> steps = new ArrayList<>();
        boolean named = false;
        for (int i = 0; i < args.size(); i++) {
            ParsedExpression arg = args.get(i);
            ZenPosition at = arg.getPosition();
            int slot = i;
            if (arg instanceof NamedCall) {
                named = true;
                NamedCall pair = (NamedCall) arg;
                slot = index.getOrDefault(pair.name, -1);
                if (slot < 0) return error(env, at, "unknown parameter " + pair.name);
                arg = pair.value;
            } else if (named || i >= params.size()) {
                return error(env, at, "unexpected positional argument");
            }
            ParsedFunctionArgument param = params.get(slot);
            if (ordered[slot] != null) return error(env, at, "duplicate parameter " + param.getName());
            ZenType type = param.getType();
            SymbolLocal temp = new SymbolLocal(type, true);
            Expression value = arg.compile(env, type).eval(env).cast(at, env, type);
            steps.add(new ExpressionLocalSet(at, temp, value));
            ordered[slot] = new ExpressionLocalGet(at, temp);
        }
        for (int i = 0; i < params.size(); i++) {
            if (ordered[i] != null) continue;
            ParsedFunctionArgument param = params.get(i);
            ParsedExpression fallback = param.getDefaultExpression();
            if (fallback == null) return error(env, pos, "missing parameter " + param.getName());
            ordered[i] = fallback.compile(env, param.getType()).eval(env);
        }
        Expression call = fn.call(pos, env, ordered);
        return new Expression(pos) {
            @Override public ZenType getType() { return call.getType(); }
            @Override public void compile(boolean needed, IEnvironmentMethod method) {
                for (Expression step : steps) step.compile(false, method);
                call.compile(needed, method);
            }
        };
    }
}
