package com.smd.zenplus.compiler;

import com.smd.zenplus.mixin.StringLiteralAccess;
import stanhebben.zenscript.compiler.IEnvironmentMethod;
import stanhebben.zenscript.expression.Expression;
import stanhebben.zenscript.type.ZenType;
import java.util.UUID;

public final class UuidInitializer extends Expression {
    private final Expression source;
    private final ZenType type;
    private final UUID literal;

    public UuidInitializer(Expression source, ZenType type, IEnvironmentMethod env) {
        super(source.getPosition());
        this.source = source;
        this.type = type;
        UUID parsed = null;
        if (source instanceof StringLiteralAccess) {
            parsed = parse(((StringLiteralAccess) source).zenplus$text());
            if (parsed == null) env.error(getPosition(), "Expected a lowercase UUID (8-4-4-4-12)");
        }
        literal = parsed;
    }

    public static UUID parse(String text) {
        if (text == null || text.length() != 36) return null;
        try {
            UUID id = UUID.fromString(text);
            return id.toString().equals(text) ? id : null;
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }

    public static UUID create(long high, long low) {
        return new UUID(high, low);
    }

    @Override public ZenType getType() { return type; }

    @Override public void compile(boolean result, IEnvironmentMethod env) {
        if (!result) {
            source.compile(false, env);
        } else if (literal != null) {
            env.getOutput().constant(literal.getMostSignificantBits());
            env.getOutput().constant(literal.getLeastSignificantBits());
            env.getOutput().invokeStatic(UuidInitializer.class, "create", UUID.class, long.class, long.class);
        } else {
            source.compile(true, env);
            env.getOutput().invokeStatic(UuidInitializer.class, "parse", UUID.class, String.class);
        }
    }
}
