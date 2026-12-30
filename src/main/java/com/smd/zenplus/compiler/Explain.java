package com.smd.zenplus.compiler;

import java.util.*;
import stanhebben.zenscript.ZenTokener;
import stanhebben.zenscript.compiler.*;
import stanhebben.zenscript.expression.*;
import stanhebben.zenscript.parser.expression.*;
import stanhebben.zenscript.symbols.SymbolLocal;
import stanhebben.zenscript.type.*;
import stanhebben.zenscript.util.*;

import static stanhebben.zenscript.ZenTokener.*;

public final class Explain extends ParsedExpression {
    public interface Logical {
        ParsedExpression zenplus$left();
        ParsedExpression zenplus$right();
    }

    private final ParsedExpression condition;

    private Explain(ZenPosition pos, ParsedExpression condition) {
        super(pos);
        this.condition = condition;
    }

    public static ParsedExpression parse(ZenTokener tokens, IEnvironmentGlobal env) {
        if (tokens.peek() == null || !"explain".equals(tokens.peek().getValue())) return null;
        tokens.pushMark();
        try {
            tokens.next();
            if (tokens.optional(T_AOPEN) == null) return null;
        } finally { tokens.reset(); }
        ZenPosition pos = tokens.next().getPosition();
        tokens.next();
        ParsedExpression test = read(tokens, env);
        tokens.optional(T_SEMICOLON);
        tokens.required(T_ACLOSE, "} expected");
        return new Explain(pos, test);
    }

    // One report per evaluation. The skipped marker identifies operands skipped by CRT short circuiting.
    public static Map<String, String> start(String locations) {
        Map<String, String> report = new LinkedHashMap<>();
        String[] positions = locations.split(",");
        for (int i = 0; i < positions.length; i++) {
            report.put("at" + i, positions[i]);
            report.put("test" + i, "skipped");
        }
        return report;
    }

    public static boolean record(Map<String, String> report, String key, boolean result) {
        report.put(key, Boolean.toString(result));
        return result;
    }

    private static void emitRecord(MethodOutput out) {
        out.invokeStatic(Explain.class, "record", boolean.class, Map.class, String.class, boolean.class);
    }

    private static Expression observe(ParsedExpression node, IEnvironmentMethod env,
                                      SymbolLocal report, List<String> locations) {
        ZenPosition pos = node.getPosition();
        if (node instanceof Logical) {
            Logical pair = (Logical) node;
            Expression left = observe(pair.zenplus$left(), env, report, locations);
            Expression right = observe(pair.zenplus$right(), env, report, locations);
            return node instanceof ParsedExpressionAndAnd ? new ExpressionAndAnd(pos, left, right)
                    : new ExpressionOrOr(pos, left, right);
        }
        String key = "test" + locations.size();
        locations.add(pos.getLine() + ":" + pos.getLineOffset());
        Expression value = node.compile(env, ZenType.BOOL).eval(env);
        if (value.getType() != ZenType.BOOL && value.getType() != ZenType.BOOLOBJECT) {
            env.error(pos, "ZP610 explain expects a boolean condition");
            return ZenType.BOOL.defaultValue(pos);
        }
        Expression test = value.cast(pos, env, ZenType.BOOL);
        return new Expression(pos) {
            @Override public ZenType getType() { return ZenType.BOOL; }
            @Override public void compile(boolean needed, IEnvironmentMethod method) {
                MethodOutput out = method.getOutput();
                out.loadObject(method.getLocal(report));
                out.constant(key);
                test.compile(true, method);
                emitRecord(out);
                if (!needed) out.pop();
            }
        };
    }

    @Override public Expression compile(IEnvironmentMethod env, ZenType predicted) {
        ZenType type = new ZenTypeAssociative(ZenType.STRING, ZenType.STRING);
        SymbolLocal report = new SymbolLocal(type, false);
        List<String> locations = new ArrayList<>();
        Expression tree = observe(condition, env, report, locations);
        String positions = String.join(",", locations);
        return new Expression(getPosition()) {
            @Override public ZenType getType() { return type; }
            @Override public void compile(boolean needed, IEnvironmentMethod method) {
                MethodOutput out = method.getOutput();
                int slot = method.getLocal(report);
                out.constant(positions);
                out.invokeStatic(Explain.class, "start", Map.class, String.class);
                out.storeObject(slot);
                out.loadObject(slot);
                out.constant("result");
                tree.compile(true, method);
                emitRecord(out);
                out.pop();
                if (needed) out.loadObject(slot);
            }
        };
    }
}
