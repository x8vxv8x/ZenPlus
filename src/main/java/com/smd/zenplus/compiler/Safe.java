package com.smd.zenplus.compiler;

import java.lang.reflect.Array;
import java.util.*;
import org.objectweb.asm.Label;
import stanhebben.zenscript.compiler.IEnvironmentMethod;
import stanhebben.zenscript.expression.*;
import stanhebben.zenscript.parser.expression.ParsedExpression;
import stanhebben.zenscript.type.*;
import stanhebben.zenscript.util.*;
import stanhebben.zenscript.value.IAny;

public final class Safe extends ParsedExpression {
    private final ParsedExpression base, index;
    private final ZenType target;
    public Safe(ZenPosition pos, ParsedExpression base, ParsedExpression index, ZenType target) {
        super(pos);
        this.base = base;
        this.index = index;
        this.target = target;
    }

    public static Object get(Object source, Object key) {
        if (source instanceof Map) return ((Map<?, ?>) source).get(key);
        int i = (Integer) key;
        int size = source instanceof List ? ((List<?>) source).size()
                : source instanceof String ? ((String) source).length() : Array.getLength(source);
        if (i < 0) i += size;
        if (i < 0 || i >= size) return null;
        if (source instanceof List) return ((List<?>) source).get(i);
        if (source instanceof String) return ((String) source).substring(i, i + 1);
        return Array.get(source, i);
    }

    public static Object checked(Object value, Class<?> type) {
        if (type.isInstance(value)) return value;
        if (!(value instanceof IAny)) return null;
        IAny any = (IAny) value;
        // CRT 719 emits invalid primitive class literals in generated IAny.is().
        switch (any.getNumberType()) {
            case IAny.NUM_INT: return type == Integer.class ? any.asInt() : null;
            case IAny.NUM_LONG: return type == Long.class ? any.asLong() : null;
            case IAny.NUM_DOUBLE: return type == Double.class ? any.asDouble() : null;
            case IAny.NUM_FLOAT: return type == Float.class ? any.asFloat() : null;
            case IAny.NUM_BYTE: return type == Byte.class ? any.asByte() : null;
            case IAny.NUM_SHORT: return type == Short.class ? any.asShort() : null;
        }
        if (value.getClass().getName().equals("any.AnyBool"))
            return type == Boolean.class ? any.asBool() : null;
        if (type == String.class) return any.is(String.class) ? any.asString() : null;
        return any.is(type) ? any.as(type) : null;
    }

    @Override public Expression compile(IEnvironmentMethod env, ZenType predicted) {
        ZenPosition pos = getPosition();
        Expression source = base.compile(env, null).eval(env);
        ZenType t = source.getType(), result = target, keyType = ZenType.INT;
        if (index != null) {
            if (t instanceof ZenTypeArray) result = ((ZenTypeArray) t).getBaseType();
            else if (t instanceof ZenTypeAssociative) {
                result = ((ZenTypeAssociative) t).getValueType();
                keyType = ((ZenTypeAssociative) t).getKeyType();
            } else if (t == ZenType.STRING) result = t;
            else {
                env.error(pos, "ZP601 expected array, list, map or string");
                return new ExpressionInvalid(pos);
            }
        }
        if (result == ZenType.VOID || t == ZenType.VOID) {
            env.error(pos, "ZP602 void has no value");
            return new ExpressionInvalid(pos);
        }
        ZenType boxed = ZenTypeUtil.checkPrimitive(result);
        Expression key = index == null ? null : index.compile(env, keyType).eval(env).cast(pos, env, keyType)
                .cast(pos, env, ZenTypeUtil.checkPrimitive(keyType));
        Expression input = source.cast(pos, env, ZenTypeUtil.checkPrimitive(t));
        return new Expression(pos) {
            @Override public ZenType getType() { return boxed; }
            @Override public void compile(boolean needed, IEnvironmentMethod method) {
                MethodOutput out = method.getOutput();
                input.compile(true, method);
                if (key == null) {
                    out.constant(boxed.toASMType());
                    out.invokeStatic(Safe.class, "checked", Object.class, Object.class, Class.class);
                } else {
                    Label end = new Label();
                    out.dup();
                    out.ifNull(end);
                    key.compile(true, method);
                    out.invokeStatic(Safe.class, "get", Object.class, Object.class, Object.class);
                    out.label(end);
                }
                if (needed) out.checkCast(boxed.toASMType().getInternalName());
                else out.pop();
            }
        };
    }
}
