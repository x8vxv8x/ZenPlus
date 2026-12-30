package com.smd.zenplus.compiler;

import java.util.*;
import org.objectweb.asm.*;
import stanhebben.zenscript.compiler.*;
import stanhebben.zenscript.definitions.ParsedFunctionArgument;
import stanhebben.zenscript.expression.*;
import stanhebben.zenscript.parser.expression.ParsedExpression;
import stanhebben.zenscript.statements.*;
import stanhebben.zenscript.symbols.SymbolArgument;
import stanhebben.zenscript.type.*;
import stanhebben.zenscript.util.*;

public final class Inference {
    private Inference() {}

    public static ZenType primitive(ZenType t) {
        if (t == ZenType.BOOLOBJECT) return ZenType.BOOL;
        if (t == ZenType.BYTEOBJECT) return ZenType.BYTE;
        if (t == ZenType.SHORTOBJECT) return ZenType.SHORT;
        if (t == ZenType.INTOBJECT) return ZenType.INT;
        if (t == ZenType.LONGOBJECT) return ZenType.LONG;
        if (t == ZenType.FLOATOBJECT) return ZenType.FLOAT;
        if (t == ZenType.DOUBLEOBJECT) return ZenType.DOUBLE;
        return t;
    }

    public static ZenType numeric(ZenType a, ZenType b) {
        a = primitive(a);
        b = primitive(b);
        if (a.isPointer() || b.isPointer() || a.getNumberType() <= 0 || b.getNumberType() <= 0) return null;
        return a.getNumberType() >= b.getNumberType() ? a : b;
    }

    public static void promote(Expression[] items, IEnvironmentMethod env) {
        if (items.length < 2) return;
        ZenType type = items[0].getType();
        boolean different = false;
        for (Expression item : items) {
            different |= type != item.getType();
            type = numeric(type, item.getType());
            if (type == null) return;
        }
        if (different) for (int i = 0; i < items.length; i++)
            items[i] = items[i].cast(items[i].getPosition(), env, type);
    }

    // Compile local declarations in a disposable method. No generated instructions
    // escape to the caller and the original lexical environment stays intact.
    public static IEnvironmentMethod scope(IEnvironmentGlobal parent, List<ParsedFunctionArgument> args, ZenPosition pos) {
        ClassWriter writer = new ClassWriter(0);
        MethodOutput output = new MethodOutput(writer, Opcodes.ACC_STATIC, "infer", "()V", null, null);
        EnvironmentMethod env = new EnvironmentMethod(output, new EnvironmentClass(writer, parent));
        int slot = 0;
        for (ParsedFunctionArgument arg : args) {
            env.putValue(arg.getName(), new SymbolArgument(slot, arg.getType()), pos);
            slot += arg.getType().isLarge() ? 2 : 1;
        }
        return env;
    }

    public static ZenType result(ParsedExpression expr, IEnvironmentMethod env) {
        return expr.compile(env, null).eval(env).getType();
    }

    public static ZenType block(List<Statement> statements, IEnvironmentMethod env) {
        ZenType result = null;
        for (Statement statement : statements) {
            if (statement instanceof StatementVar) statement.compile(env);
            for (Statement part : statement.getSubStatements()) {
                if (!(part instanceof StatementReturn)) continue;
                ParsedExpression expr = ((StatementReturn) part).getExpression();
                ZenType current = expr == null ? ZenType.VOID : result(expr, env);
                if (result == null || result.equals(current)) result = current;
                else {
                    ZenType wider = numeric(result, current);
                    if (wider == null) {
                        env.error(part.getPosition(), "ZP403 incompatible return types");
                        return ZenType.ANY;
                    }
                    result = wider;
                }
            }
        }
        return result == null ? ZenType.VOID : result;
    }
}
