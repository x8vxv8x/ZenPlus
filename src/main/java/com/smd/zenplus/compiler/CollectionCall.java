package com.smd.zenplus.compiler;

import java.util.*;
import org.objectweb.asm.Label;
import stanhebben.zenscript.compiler.IEnvironmentMethod;
import stanhebben.zenscript.expression.*;
import stanhebben.zenscript.parser.expression.ParsedExpression;
import stanhebben.zenscript.symbols.SymbolLocal;
import stanhebben.zenscript.type.*;
import stanhebben.zenscript.util.*;
import static stanhebben.zenscript.type.ZenType.*;

public final class CollectionCall extends Expression {
    private static final Set<String> METHODS = new HashSet<>(Arrays.asList(
        "map","mapIndexed","mapNotNull","filter","filterNot","filterNotNull","forEach","forEachIndexed",
        "any","all","none","count","sumOf","sum","take","drop","takeWhile","dropWhile","joinToString",
        "fold","reduce","zip","flatMap","flatten","distinct","distinctBy","groupBy","associateBy",
        "mapValues","mapKeys","sortedBy","sortedByDescending","find","first","firstOrNull","last","lastOrNull",
        "toList","toArray"));
    private static final Set<String> PREDICATES = new HashSet<>(Arrays.asList("filter","filterNot","any","all",
        "none","count","takeWhile","dropWhile","find","first","firstOrNull","last","lastOrNull"));
    private static final String CURSOR = "com/smd/zenplus/compiler/CollectionCursor";
    private final Expression source;
    private final String op;
    private Expression argument, function, body;
    private SymbolLocal slot;
    private Arrow.ElementFunction callback;
    private ZenType result, component;
    private String kind = "scalar";

    private CollectionCall(ZenPosition pos, Expression source, String op) {
        super(pos);
        this.source = source;
        this.op = op;
    }

    public static boolean supports(String name) { return METHODS.contains(name); }

    public static Expression bind(ZenPosition pos, Expression source, String name, List<ParsedExpression> args,
                                  IEnvironmentMethod env) {
        return new CollectionCall(pos, source, name).resolve(args, env);
    }

    private Expression error(IEnvironmentMethod env, String reason) {
        env.error(getPosition(), "ZP501 " + op + " " + reason);
        return new ExpressionInvalid(getPosition());
    }

    private static ZenType element(ZenType seq) {
        return Inference.primitive(((ZenTypeArray) seq).getBaseType());
    }

    private Expression resolve(List<ParsedExpression> args, IEnvironmentMethod env) {
        ZenPosition pos = getPosition();
        ZenType src = source.getType();
        ZenTypeAssociative map = src instanceof ZenTypeAssociative ? (ZenTypeAssociative) src : null;
        ZenType item = map == null ? element(src) : Inference.primitive(map.getValueType());
        ZenType key = map == null ? null : Inference.primitive(map.getKeyType());
        boolean pair = op.equals("fold") || op.equals("zip");
        boolean scalar = op.equals("take") || op.equals("drop") || op.equals("joinToString");
        boolean identity = Arrays.asList("distinct","sum","flatten","filterNotNull","toList","toArray").contains(op);
        boolean noPredicate = args.isEmpty() && Arrays.asList("count","first","last","firstOrNull","lastOrNull").contains(op);
        if (args.size() != (pair ? 2 : identity || noPredicate ? 0 : 1)) return error(env, "wrong argument count");
        if (map == null && (op.equals("mapKeys") || op.equals("mapValues"))) return error(env, "requires a map");
        if (map != null && op.equals("zip")) return error(env, "requires a sequence");
        if (scalar || pair) {
            ZenType expected = scalar ? (op.equals("joinToString") ? STRING : INT) : null;
            argument = args.get(0).compile(env, expected).eval(env);
            if (expected != null) argument = argument.cast(pos, env, expected);
        }
        List<ZenType> params = new ArrayList<>();
        if (op.equals("fold")) params.add(argument.getType());
        if (op.equals("reduce")) params.add(item);
        if (op.endsWith("Indexed")) params.add(INT);
        if (map != null) params.add(key);
        params.add(item);
        if (op.equals("zip")) {
            if (!(argument.getType() instanceof ZenTypeArray)) return error(env, "requires an array or list");
            params.add(element(argument.getType()));
        }
        callback = new Arrow.ElementFunction(params.toArray(new ZenType[0]));
        if (scalar || identity) body = callback.parameters[params.size()-1].instance(pos).eval(env);
        else if (noPredicate) body = new ExpressionBool(pos, true);
        else {
            body = args.get(args.size()-1).compile(env, callback).eval(env);
            if (body instanceof ExpressionInvalid) return body;
            if (!callback.inline) {
                if (!(body.getType() instanceof ZenTypeFunctionCallable)) return error(env, "expected a function");
                ZenTypeFunctionCallable signature = (ZenTypeFunctionCallable) body.getType();
                if (signature.getArgumentTypes().length != params.size()) return error(env, "callback arity mismatch");
                function = body;
                slot = new SymbolLocal(signature, true);
                Expression[] inputs = new Expression[params.size()];
                for (int i = 0; i < inputs.length; i++) inputs[i] = callback.parameters[i].instance(pos).eval(env);
                body = signature.call(pos, env, slot.instance(pos).eval(env), inputs);
            }
        }
        if (PREDICATES.contains(op)) body = body.cast(pos, env, BOOL);
        ZenType mapped = body.getType();
        if (mapped == VOID && !op.startsWith("forEach")) return error(env, "expected a value");
        boolean list = !(src instanceof ZenTypeArrayBasic);
        switch (op) {
            case "forEach": case "forEachIndexed": result = VOID; break;
            case "count": result = INT; break;
            case "any": case "all": case "none": result = BOOL; break;
            case "joinToString": result = STRING; break;
            case "first": case "last": result = item; break;
            case "firstOrNull": case "lastOrNull": case "find": result = ZenTypeUtil.checkPrimitive(item); break;
            case "sum": case "sumOf":
                result = Inference.primitive(mapped);
                if (result.getNumberType() <= 0) return error(env, "requires numbers");
                if (result.getNumberType() < NUM_INT) result = INT;
                body = body.cast(pos, env, result);
                break;
            case "fold": case "reduce":
                result = op.equals("fold") ? argument.getType() : item;
                body = body.cast(pos, env, result);
                break;
            case "groupBy": case "associateBy": case "mapKeys": case "mapValues":
                kind = "map";
                result = op.equals("mapValues") ? new ZenTypeAssociative(mapped, key)
                        : new ZenTypeAssociative(op.equals("groupBy") ? new ZenTypeArrayList(item) : item, mapped);
                break;
            case "flatMap": case "flatten":
                if (!(mapped instanceof ZenTypeArray)) return error(env, "requires nested arrays or lists");
                component = element(mapped);
                break;
            case "map": case "mapNotNull": case "mapIndexed": case "zip": component = mapped; break;
            case "toArray": case "toList": list = op.equals("toList"); component = item; break;
            case "sortedBy": case "sortedByDescending": component = item; break;
            default:
                if (map != null) { kind = "map"; result = map; }
                else component = item;
        }
        if (component != null) {
            kind = list ? "list" : "array";
            result = list ? new ZenTypeArrayList(component) : new ZenTypeArrayBasic(component);
        }
        if (kind.equals("scalar")) kind = result.getSignature();
        return this;
    }

    @Override public ZenType getType() { return result; }

    private static void boxed(Expression e, IEnvironmentMethod env) {
        if (e == null) { env.getOutput().aConstNull(); return; }
        if (e.getType() == VOID) {
            e.compile(true, env);
            env.getOutput().aConstNull();
        } else e.cast(e.getPosition(), env, ZenTypeUtil.checkPrimitive(e.getType())).compile(true, env);
    }

    private static void unbox(MethodOutput out, ZenType type) {
        ZenType wrapper = ZenTypeUtil.checkPrimitive(type);
        String cls = wrapper.toASMType().getInternalName();
        out.checkCast(cls);
        if (wrapper != type) out.invokeVirtual(cls, type.toJavaClass().getName() + "Value", "()" + type.getSignature());
    }

    @Override public void compile(boolean needed, IEnvironmentMethod env) {
        MethodOutput out = env.getOutput();
        if (callback.inline && callback.parameters.length == 1 &&
                NBTChain.loop(source, op, body, callback.parameters[0], needed, env)) return;
        int cursor = out.local(CollectionCursor.class);
        out.newObject(CollectionCursor.class);
        out.dup();
        source.compile(true, env);
        out.constant(op);
        boxed(argument, env);
        out.construct(CollectionCursor.class, Object.class, String.class, Object.class);
        out.storeObject(cursor);
        if (function != null) {
            function.compile(true, env);
            out.storeObject(env.getLocal(slot));
        }
        Label repeat = new Label(), done = new Label();
        out.label(repeat);
        out.loadObject(cursor);
        out.invokeVirtual(CURSOR, "next", "()Z");
        out.ifEQ(done);
        for (int i = 0; i < callback.parameters.length; i++) {
            SymbolLocal local = callback.parameters[i];
            out.loadObject(cursor);
            out.constant(i);
            out.invokeVirtual(CURSOR, "argument", "(I)Ljava/lang/Object;");
            unbox(out, local.getType());
            out.store(local.getType().toASMType(), env.getLocal(local));
        }
        out.loadObject(cursor);
        if (op.equals("dropWhile")) {
            Label test = new Label(), accept = new Label();
            out.dup();
            out.invokeVirtual(CURSOR, "needsPredicate", "()Z");
            out.ifNE(test);
            out.aConstNull();
            out.goTo(accept);
            out.label(test);
            boxed(body, env);
            out.label(accept);
        } else boxed(body, env);
        out.invokeVirtual(CURSOR, "accept", "(Ljava/lang/Object;)V");
        out.goTo(repeat);
        out.label(done);
        out.loadObject(cursor);
        if (kind.equals("array")) {
            if (component.isPointer()) out.constant(component.toASMType());
            else out.getStaticField(ZenTypeUtil.checkPrimitive(component).toASMType().getInternalName(), "TYPE", "Ljava/lang/Class;");
        } else out.aConstNull();
        out.constant(kind);
        out.invokeVirtual(CURSOR, "finish", "(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Object;");
        if (needed && result != VOID) unbox(out, result);
        else out.pop();
    }
}
