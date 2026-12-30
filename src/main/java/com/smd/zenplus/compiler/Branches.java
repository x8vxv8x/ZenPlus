package com.smd.zenplus.compiler;

import java.util.*;
import stanhebben.zenscript.ZenTokener;
import stanhebben.zenscript.annotations.CompareType;
import stanhebben.zenscript.compiler.*;
import stanhebben.zenscript.expression.*;
import stanhebben.zenscript.parser.*;
import stanhebben.zenscript.parser.expression.*;
import stanhebben.zenscript.symbols.SymbolLocal;
import stanhebben.zenscript.type.ZenType;
import stanhebben.zenscript.util.ZenPosition;
import static stanhebben.zenscript.ZenTokener.*;

public final class Branches extends ParsedExpression {
    private final ParsedExpression subject;
    private final List<ParsedExpression> tests = new ArrayList<>(), values = new ArrayList<>();
    private ParsedExpression fallback;
    private Branches(Token start, ParsedExpression subject) {
        super(start.getPosition());
        this.subject = subject;
    }

    private static ParsedExpression braced(ZenTokener t, IEnvironmentGlobal env) {
        t.required(T_AOPEN, "{ expected");
        ParsedExpression value = read(t, env);
        t.optional(T_SEMICOLON);
        t.required(T_ACLOSE, "} expected");
        return value;
    }

    public interface Condition { ParsedExpression read(ZenPosition pos, ZenTokener t, IEnvironmentGlobal env); }

    public static ParsedExpression parse(ZenTokener t, IEnvironmentGlobal env, Condition reader) {
        Token start = t.peek();
        if (start == null) return null;
        if (start.getType() == T_IF) {
            t.next();
            t.required(T_BROPEN, "( expected");
            ParsedExpression condition = read(t, env);
            t.required(T_BRCLOSE, ") expected");
            ParsedExpression yes = braced(t, env);
            t.required(T_ELSE, "else expected");
            ParsedExpression no = t.peek() != null && t.isNext(T_IF) ? parse(t, env, reader) : braced(t, env);
            return new ParsedExpressionConditional(start.getPosition(), condition, yes, no);
        }
        if (!"when".equals(start.getValue())) return null;
        t.pushMark();
        try {
            t.next();
            if (t.optional(T_BROPEN) != null) {
                int depth = 1;
                while (depth > 0 && t.peek() != null) {
                    int kind = t.next().getType();
                    if (kind == T_BROPEN) depth++;
                    if (kind == T_BRCLOSE) depth--;
                }
            }
            if (t.peek() == null || !t.isNext(T_AOPEN)) return null;
        } finally { t.reset(); }
        t.next();
        ParsedExpression subject = null;
        if (t.optional(T_BROPEN) != null) {
            subject = read(t, env);
            t.required(T_BRCLOSE, ") expected");
        }
        Branches node = new Branches(start, subject);
        t.required(T_AOPEN, "{ expected");
        while (t.peek() != null && !t.isNext(T_ACLOSE)) {
            Token branch = t.peek();
            if (node.fallback != null) throw new ParseException(branch, "ZP604 else must be last");
            boolean otherwise = t.optional(T_ELSE) != null;
            List<ParsedExpression> matches = new ArrayList<>();
            if (!otherwise) {
                do {
                    matches.add(reader.read(t.peek().getPosition(), t, env));
                } while (t.optional(T_COMMA) != null);
            }
            if (!Syntax.consume(t, T_ASSIGN, T_GT)) throw new ParseException(branch, "=> expected");
            ParsedExpression value = read(t, env);
            t.required(T_SEMICOLON, "; expected");
            if (otherwise) node.fallback = value;
            for (ParsedExpression match : matches) {
                node.tests.add(match);
                node.values.add(value);
            }
        }
        t.required(T_ACLOSE, "} expected");
        if (node.fallback == null) throw new ParseException(start, "ZP603 when requires else");
        return node;
    }

    @Override public Expression compile(IEnvironmentMethod env, ZenType predicted) {
        ZenPosition pos = getPosition();
        Expression src = subject == null ? null : subject.compile(env, null).eval(env);
        SymbolLocal local = src == null ? null : new SymbolLocal(src.getType(), false);
        ParsedExpression variable = local == null ? null : new ParsedExpressionValue(pos, local.instance(pos));
        ParsedExpression chain = fallback;
        for (int i = tests.size() - 1; i >= 0; i--) {
            ParsedExpression test = tests.get(i);
            if (variable != null) test = new ParsedExpressionCompare(test.getPosition(), variable, test, CompareType.EQ);
            chain = new ParsedExpressionConditional(test.getPosition(), test, values.get(i), chain);
        }
        Expression result = chain.compile(env, predicted).eval(env);
        if (src == null) return result;
        return new Expression(pos) {
            @Override public ZenType getType() { return result.getType(); }
            @Override public void compile(boolean needed, IEnvironmentMethod method) {
                new ExpressionLocalSet(pos, local, src).compile(false, method);
                result.compile(needed, method);
            }
        };
    }
}
