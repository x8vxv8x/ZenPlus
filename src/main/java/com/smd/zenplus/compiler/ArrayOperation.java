package com.smd.zenplus.compiler;

import java.util.*;
import org.objectweb.asm.Label;
import stanhebben.zenscript.annotations.OperatorType;
import stanhebben.zenscript.compiler.*;
import stanhebben.zenscript.expression.*;
import stanhebben.zenscript.symbols.SymbolLocal;
import stanhebben.zenscript.type.*;
import stanhebben.zenscript.util.*;

/** A fallback member. CRT still predicts and compiles the argument through ParsedExpressionCall. */
public final class ArrayOperation extends Expression {
    private static final Set<String> METHODS = new HashSet<>(Arrays.asList(
            "map", "filter", "forEach", "any", "all", "none", "count", "sumOf", "take", "drop", "joinToString"));
    private final Expression source;
    private final String name;
    private final ZenType element;
    private final Arrow.ElementFunction callback;

    public static boolean supports(String name) { return METHODS.contains(name); }

    public ArrayOperation(ZenPosition pos, Expression source, String name) {
        super(pos);
        this.source = source;
        this.name = name;
        element = ((ZenTypeArrayBasic) source.getType()).getBaseType();
        callback = new Arrow.ElementFunction(element);
    }

    @Override public ZenType[] predictCallTypes(int count) {
        if (count != 1) return new ZenType[count];
        return new ZenType[]{name.equals("joinToString") ? ZenType.STRING :
                name.equals("take") || name.equals("drop") ? ZenType.INT : callback};
    }

    @Override public ZenType getType() { return ZenType.ANY; }

    @Override public void compile(boolean result, IEnvironmentMethod env) {
        env.error(getPosition(), "Expected call to " + name);
        if (result) env.getOutput().aConstNull();
    }

    @Override public Expression call(ZenPosition pos, IEnvironmentMethod env, Expression... args) {
        if (args.length != 1) return error(env, "expected one argument");
        Expression body = args[0];
        Expression function = null;
        if (predictCallTypes(1)[0] == callback && !callback.inline) {
            if (!(body.getType() instanceof ZenTypeFunctionCallable))
                return error(env, "expected a function");
            ZenTypeFunctionCallable signature = (ZenTypeFunctionCallable) body.getType();
            if (signature.getArgumentTypes().length != 1) return error(env, "expected a unary function");
            function = body;
            SymbolLocal slot = new SymbolLocal(signature, true);
            body = signature.call(pos, env, slot.instance(pos).eval(env), callback.parameters[0].instance(pos).eval(env));
            return operation(pos, env, body, function, slot);
        }
        return operation(pos, env, body, null, null);
    }

    private Expression operation(ZenPosition pos, IEnvironmentMethod env, Expression body,
                                 Expression function, SymbolLocal slot) {
        ZenType type;
        switch (name) {
            case "take": case "drop":
                body = body.cast(pos, env, ZenType.INT);
                type = source.getType();
                break;
            case "joinToString":
                body = body.cast(pos, env, ZenType.STRING);
                type = ZenType.STRING;
                break;
            case "map":
                if (body.getType() == ZenType.VOID) return error(env, "expected a value");
                type = new ZenTypeArrayBasic(body.getType());
                break;
            case "forEach":
                type = ZenType.VOID;
                break;
            case "sumOf":
                if (body.getType().getNumberType() <= 0) return error(env, "expected numeric result");
                type = body.getType().getNumberType() <= ZenType.NUM_INT ? ZenType.INT : body.getType();
                body = body.cast(pos, env, type);
                break;
            default:
                body = body.cast(pos, env, ZenType.BOOL);
                type = name.equals("filter") ? source.getType() : name.equals("count") ? ZenType.INT : ZenType.BOOL;
        }
        return new Loop(pos, body, type, env, function, slot);
    }

    private Expression error(IEnvironmentMethod env, String message) {
        env.error(getPosition(), name + " " + message);
        return new ExpressionInvalid(getPosition());
    }

    private final class Loop extends Expression {
        private final Expression body, item, addition;
        private final ZenType type;
        private final SymbolLocal accumulator;
        private final Expression function;
        private final SymbolLocal slot;

        Loop(ZenPosition pos, Expression body, ZenType type, IEnvironmentMethod env, Expression function, SymbolLocal slot) {
            super(pos);
            this.function = function;
            this.slot = slot;
            this.body = body;
            this.type = type;
            item = callback.parameters[0].instance(pos).eval(env);
            accumulator = new SymbolLocal(type, false);
            addition = name.equals("sumOf") ? type.binary(pos, env, accumulator.instance(pos).eval(env), body, OperatorType.ADD)
                    : name.equals("joinToString") ? item.cast(pos, env, ZenType.STRING) : null;
        }

        @Override public ZenType getType() { return type; }

        @Override public void compile(boolean result, IEnvironmentMethod env) {
            MethodOutput out = env.getOutput();
            int src = out.local(source.getType().toASMType());
            source.compile(true, env);
            out.storeObject(src);
            if (function != null) {
                function.compile(true, env);
                out.storeObject(env.getLocal(slot));
            }
            int arg = -1;
            boolean slicing = name.equals("take") || name.equals("drop");
            if (slicing || name.equals("joinToString")) {
                arg = out.local(body.getType().toASMType());
                body.compile(true, env);
                out.store(body.getType().toASMType(), arg);
            }
            int i = out.local(int.class);
            int size = out.local(int.class);
            out.iConst0();
            out.storeInt(size);
            boolean array = type instanceof ZenTypeArrayBasic;
            int dst = type == ZenType.VOID ? -1 : env.getLocal(accumulator);
            if (array) {
                out.loadObject(src);
                out.arrayLength();
                out.newArray(((ZenTypeArrayBasic) type).getBaseType().toASMType());
                out.storeObject(dst);
            } else if (type == ZenType.STRING) {
                out.constant("");
                out.storeObject(dst);
            } else if (type != ZenType.VOID) {
                if (name.equals("all") || name.equals("none")) out.iConst1();
                else type.defaultValue(getPosition()).compile(true, env);
                out.store(type.toASMType(), dst);
            }

            Label loop = new Label(), skip = new Label(), done = new Label();
            IZenIterator iterator = source.getType().makeIterator(2, env);
            int[] locals = {i, env.getLocal(callback.parameters[0])};
            out.loadObject(src);
            iterator.compileStart(locals);
            out.label(loop);
            iterator.compilePreIterate(locals, done);
            switch (name) {
                case "filter": case "map": case "take": case "drop":
                    if (slicing) {
                        out.loadInt(i);
                        out.loadInt(arg);
                        if (name.equals("take")) out.ifICmpGE(done);
                        else out.ifICmpLT(skip);
                    } else if (name.equals("filter")) body.compileIf(skip, env);
                    out.loadObject(dst);
                    out.loadInt(size);
                    Expression value = name.equals("map") ? body : item;
                    value.compile(true, env);
                    out.arrayStore(value.getType().toASMType());
                    out.iinc(size);
                    break;
                case "forEach":
                    body.compile(body.getType() == ZenType.VOID, env);
                    break;
                case "count":
                    body.compileIf(skip, env);
                    out.iinc(dst);
                    break;
                case "sumOf":
                    addition.compile(true, env);
                    out.store(type.toASMType(), dst);
                    break;
                case "joinToString":
                    Label first = new Label();
                    out.loadObject(dst);
                    out.loadInt(i);
                    out.ifEQ(first);
                    out.loadObject(arg);
                    out.invokeVirtual(String.class, "concat", String.class, String.class);
                    out.label(first);
                    addition.compile(true, env);
                    out.invokeVirtual(String.class, "concat", String.class, String.class);
                    out.storeObject(dst);
                    break;
                default:
                    body.compile(true, env);
                    if (name.equals("all")) out.ifNE(skip);
                    else out.ifEQ(skip);
                    if (name.equals("any")) out.iConst1();
                    else out.iConst0();
                    out.storeInt(dst);
                    out.goTo(done);
            }
            out.label(skip);
            iterator.compilePostIterate(locals, done, loop);
            out.label(done);
            iterator.compileEnd();
            if (!result || type == ZenType.VOID) return;
            out.load(type.toASMType(), dst);
            if (array && !name.equals("map")) {
                // Trim without boxing or changing the runtime component type.
                out.loadInt(size);
                out.newArray(element.toASMType());
                out.storeObject(src);
                out.iConst0();
                out.loadObject(src);
                out.iConst0();
                out.loadInt(size);
                out.invokeStatic("java/lang/System", "arraycopy", "(Ljava/lang/Object;ILjava/lang/Object;II)V");
                out.loadObject(src);
            }
        }
    }
}
