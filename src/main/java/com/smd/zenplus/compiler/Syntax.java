package com.smd.zenplus.compiler;

import stanhebben.zenscript.ZenTokener;
import stanhebben.zenscript.expression.ExpressionInt;
import stanhebben.zenscript.parser.*;
import stanhebben.zenscript.parser.expression.*;
import stanhebben.zenscript.type.ZenType;
import stanhebben.zenscript.util.ZenPosition;

import static stanhebben.zenscript.ZenTokener.*;

public final class Syntax {
    private Syntax() {}

    private static boolean adjacent(Token a, Token b) {
        ZenPosition p = a.getPosition(), q = b.getPosition();
        return p.getLine() == q.getLine() && p.getLineOffset() + a.getValue().length() == q.getLineOffset();
    }

    public static boolean pair(ZenTokener t, int first, int second) {
        if (t.peek() == null || !t.isNext(first)) return false;
        t.pushMark();
        try {
            Token a = t.next();
            return t.peek() != null && t.isNext(second) && adjacent(a, t.peek());
        } finally {
            t.reset();
        }
    }

    public static boolean consume(ZenTokener t, int first, int second) {
        if (!pair(t, first, second)) return false;
        t.next();
        t.next();
        return true;
    }

    public static Token update(ZenTokener t) {
        Token op = t.peek();
        if (op == null) return null;
        int kind = op.getType();
        return (kind == T_PLUS || kind == T_MINUS) && consume(t, kind, kind) ? op : null;
    }

    public static ParsedExpression number(ZenTokener t) {
        Token head = t.peek();
        if (head == null || head.getType() != T_INTVALUE) return null;
        t.pushMark();
        Token tail;
        try {
            t.next();
            tail = t.peek();
            if (tail == null || tail.getType() != T_ID || !adjacent(head, tail)) return null;
        } finally {
            t.reset();
        }
        String prefix = head.getValue(), suffix = tail.getValue();
        boolean binary = (prefix.equals("0") || prefix.equals("-0")) && suffix.startsWith("b");
        if (!binary && !suffix.startsWith("_")) return null;
        int radix = binary ? 2 : 10;
        boolean negative = prefix.startsWith("-");
        // Accumulate negatively so Long.MIN_VALUE is representable.
        try {
            long value = binary ? 0 : -Math.abs(Long.parseLong(prefix));
            boolean separator = binary;
            for (int i = binary ? 1 : 0; i < suffix.length(); i++) {
                char c = suffix.charAt(i);
                if (c == '_' && !separator) {
                    separator = true;
                    continue;
                }
                int digit = Character.digit(c, radix);
                if (digit < 0) throw new NumberFormatException();
                separator = false;
                value = Math.subtractExact(Math.multiplyExact(value, radix), digit);
            }
            if (separator) throw new NumberFormatException();
            if (!negative) value = Math.negateExact(value);
            t.next();
            t.next();
            ZenType type = (int) value == value ? ZenType.INT : ZenType.LONG;
            return new ParsedExpressionValue(head.getPosition(), new ExpressionInt(head.getPosition(), value, type));
        } catch (ArithmeticException | NumberFormatException ex) {
            throw new ParseException(head, "ZP101 invalid integer literal");
        }
    }
}
