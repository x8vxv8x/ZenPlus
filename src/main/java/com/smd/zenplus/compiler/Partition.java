package com.smd.zenplus.compiler;

import java.lang.reflect.Array;
import java.util.*;
import stanhebben.zenscript.ZenTokener;
import stanhebben.zenscript.compiler.*;
import stanhebben.zenscript.expression.*;
import stanhebben.zenscript.expression.partial.IPartialExpression;
import stanhebben.zenscript.parser.*;
import stanhebben.zenscript.parser.expression.ParsedExpression;
import stanhebben.zenscript.type.*;
import stanhebben.zenscript.util.*;
import static stanhebben.zenscript.ZenTokener.*;

public final class Partition extends ParsedExpression {
    private final ParsedExpression base;
    private final Map<String, ZenType> groups = new LinkedHashMap<>();
    private final boolean single;

    private Partition(Token op, ParsedExpression base) {
        super(op.getPosition());
        this.base = base;
        single = "matching".equals(op.getValue());
    }

    public static ParsedExpression parse(ParsedExpression base, ZenTokener t, IEnvironmentGlobal env) {
        Token op = t.next();
        Partition node = new Partition(op, base);
        if (node.single) {
            node.groups.put("matches", target(t, env));
            return node;
        }
        t.required(T_AOPEN, "{ expected");
        boolean rest = false;
        while (t.peek() != null && !t.isNext(T_ACLOSE)) {
            Token start = t.peek();
            if (rest) throw new ParseException(start, "ZP621 else must be last");
            rest = t.optional(T_ELSE) != null;
            ZenType type = rest ? null : target(t, env);
            if (!Syntax.consume(t, T_ASSIGN, T_GT)) throw new ParseException(start, "=> expected");
            Token name = t.required(T_ID, "group name expected");
            if (node.groups.containsKey(name.getValue()))
                throw new ParseException(name, "ZP622 duplicate group " + name.getValue());
            node.groups.put(name.getValue(), type);
            t.required(T_SEMICOLON, "; expected");
        }
        t.required(T_ACLOSE, "} expected");
        if (!rest || node.groups.size() < 2) throw new ParseException(op, "ZP623 expected type and else groups");
        return node;
    }

    private static ZenType target(ZenTokener t, IEnvironmentGlobal env) {
        Token start = t.peek();
        ZenType type = ZenType.read(t, env);
        if (type == ZenType.VOID || type instanceof ZenTypeArrayList || type instanceof ZenTypeAssociative)
            throw new ParseException(start, "ZP624 expected a runtime-checkable type");
        return type;
    }

    private static final class Groups extends ZenTypeAssociative {
        private final Map<String, ZenType> fields;

        Groups(Map<String, ZenType> fields) {
            super(new ZenTypeArrayList(ANY), STRING);
            this.fields = fields;
        }

        @Override public IPartialExpression getMember(ZenPosition pos, IEnvironmentGlobal env,
                                                       IPartialExpression receiver, String name) {
            ZenType field = fields.get(name);
            if (field == null) {
                env.error(pos, "ZP625 unknown group " + name);
                return new ExpressionInvalid(pos);
            }
            return new Expression(pos) {
                @Override public ZenType getType() { return field; }
                @Override public void compile(boolean needed, IEnvironmentMethod method) {
                    receiver.eval(method).compile(true, method);
                    method.getOutput().constant(name);
                    method.getOutput().invokeStatic(Partition.class, "group", List.class, Map.class, String.class);
                    if (!needed) method.getOutput().pop();
                }
            };
        }
    }

    public static List<?> group(Map<String, List<?>> groups, String key) { return groups.get(key); }

    @Override public Expression compile(IEnvironmentMethod env, ZenType predicted) {
        Expression source = base.compile(env, null).eval(env);
        ZenType type = source.getType();
        if (!(type instanceof ZenTypeArray || type instanceof ZenTypeAssociative)) {
            env.error(getPosition(), "ZP620 expected array, List or Map");
            return new ExpressionInvalid(getPosition());
        }
        ZenType item = type instanceof ZenTypeArray ? ((ZenTypeArray) type).getBaseType()
                : ((ZenTypeAssociative) type).getValueType();
        Map<String, ZenType> fields = new LinkedHashMap<>();
        groups.forEach((name, target) -> fields.put(name, new ZenTypeArrayList(target == null ? item : target)));
        ZenType result = single ? fields.get("matches") : new Groups(fields);
        return new TypedExpression(getPosition(), result, single ? "matching" : "splitby",
                TypedExpression.Effect.UNKNOWN, source) {
            @Override public void compile(boolean needed, IEnvironmentMethod method) {
                MethodOutput out = method.getOutput();
                source.compile(true, method);
                out.constant(String.join(",", groups.keySet()));
                out.constant(groups.size());
                out.newArray(org.objectweb.asm.Type.getType(Class.class));
                int i = 0;
                for (ZenType target : groups.values()) {
                    if (target != null) {
                        out.dup();
                        out.constant(i);
                        out.constant(ZenTypeUtil.checkPrimitive(target).toASMType());
                        out.arrayStore(org.objectweb.asm.Type.getType(Class.class));
                    }
                    i++;
                }
                out.invokeStatic(Partition.class, "split", Map.class, Object.class, String.class, Class[].class);
                if (single) {
                    out.constant("matches");
                    out.invokeStatic(Partition.class, "group", List.class, Map.class, String.class);
                }
                if (!needed) out.pop();
            }
        };
    }

    public static Map<String, List<Object>> split(Object input, String labels, Class<?>[] types) {
        Map<String, List<Object>> result = new LinkedHashMap<>();
        List<List<Object>> buckets = new ArrayList<>();
        for (String name : labels.split(",")) {
            List<Object> bucket = new ArrayList<>();
            result.put(name, bucket);
            buckets.add(bucket);
        }
        if (input instanceof Map) input = ((Map<?, ?>) input).values();
        if (input instanceof Iterable) {
            for (Object value : (Iterable<?>) input) accept(value, types, buckets);
        } else {
            int length = Array.getLength(input);
            for (int i = 0; i < length; i++) accept(Array.get(input, i), types, buckets);
        }
        return result;
    }

    private static void accept(Object value, Class<?>[] types, List<List<Object>> buckets) {
        for (int i = 0; i < types.length; i++) {
            Object match = types[i] == null ? value : Safe.checked(value, types[i]);
            if (match != null || types[i] == null) {
                buckets.get(i).add(match);
                return;
            }
        }
    }
}
