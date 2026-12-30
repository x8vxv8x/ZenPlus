package com.smd.zenplus.compiler;

import stanhebben.zenscript.compiler.EnvironmentScript;
import stanhebben.zenscript.ZenTokener;
import stanhebben.zenscript.compiler.IEnvironmentGlobal;
import stanhebben.zenscript.parser.*;
import stanhebben.zenscript.statements.Statement;
import stanhebben.zenscript.type.ZenType;
import stanhebben.zenscript.statements.StatementNull;

import static stanhebben.zenscript.ZenTokener.*;

public final class Aliases {
    private Aliases() {}

    public static Statement declaration(ZenTokener t, IEnvironmentGlobal env) {
        Token start = t.peek();
        if (start == null || !start.getValue().equals("typealias")) return null;
        t.pushMark();
        try {
            t.next();
            if (t.optional(T_ID) == null || t.optional(T_ASSIGN) == null) return null;
        } finally {
            t.reset();
        }
        t.next();
        Token name = t.next();
        t.next();
        // Resolve through CRT, including nested arrays and function signatures.
        // Only the definition itself sees the recursive reference sentinel.
        EnvironmentScript definition = new EnvironmentScript(env);
        definition.putValue(name.getValue(), pos -> {
            throw new ParseException(pos.getFile(), pos.getLine(), pos.getLineOffset(),
                    "ZP301 alias cycle " + name.getValue());
        }, name.getPosition());
        ZenType type = ZenType.read(t, definition);
        t.required(T_SEMICOLON, "; expected");
        TypeProvider alias = (scope, use) -> new TypeProvider.Snapshot(type);
        alias.install(env, name.getValue(), name.getPosition());
        return new StatementNull(name.getPosition());
    }
}
