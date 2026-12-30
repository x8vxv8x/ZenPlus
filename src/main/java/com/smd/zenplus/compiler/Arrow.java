package com.smd.zenplus.compiler;

import java.util.*;
import java.lang.reflect.Method;
import stanhebben.zenscript.ZenTokener;
import stanhebben.zenscript.compiler.*;
import stanhebben.zenscript.definitions.ParsedFunctionArgument;
import stanhebben.zenscript.expression.*;
import stanhebben.zenscript.expression.partial.IPartialExpression;
import stanhebben.zenscript.parser.*;
import stanhebben.zenscript.parser.expression.*;
import stanhebben.zenscript.statements.*;
import stanhebben.zenscript.symbols.SymbolLocal;
import stanhebben.zenscript.type.*;
import stanhebben.zenscript.util.*;
import static stanhebben.zenscript.ZenTokener.*;

public final class Arrow extends ParsedExpression {
    public interface ReturnType { void zenplus$result(ZenType type); }
    private final List<ParsedFunctionArgument> parameters = new ArrayList<>();
    private final List<Statement> block = new ArrayList<>();
    private ParsedExpression body;
    private Token reference;
    private Token owner;

    private Arrow(Token start) { super(start.getPosition()); }

    // Only tokenize a possible parameter list. Type lookup and diagnostics happen
    // after the closing parenthesis and adjacent arrow have been confirmed.
    private static boolean ahead(ZenTokener t) {
        t.pushMark();
        try {
            if (t.optional(T_ID) != null) return Syntax.pair(t, T_ASSIGN, T_GT);
            if (t.optional(T_BROPEN) == null) return false;
            if (t.optional(T_BRCLOSE) == null) {
                do {
                    if (t.optional(T_ID) == null) return false;
                    if (t.optional(T_AS) != null) {
                        int depth = 0;
                        while (t.peek() != null) {
                            int kind = t.peek().getType();
                            if (depth == 0 && (kind == T_COMMA || kind == T_BRCLOSE)) break;
                            if (kind == T_SEMICOLON || kind == T_AOPEN || kind == T_ACLOSE) return false;
                            if (kind == T_BROPEN) depth++;
                            if (kind == T_BRCLOSE) depth--;
                            t.next();
                        }
                    }
                } while (t.optional(T_COMMA) != null);
                if (t.optional(T_BRCLOSE) == null) return false;
            }
            return Syntax.pair(t, T_ASSIGN, T_GT);
        } finally { t.reset(); }
    }

    public static Arrow readArrow(ZenTokener t, IEnvironmentGlobal env) {
        Token start = t.peek();
        if (start == null) return null;
        if (start.getType() == T_COLON || start.getType() == T_ID) {
            t.pushMark();
            boolean ref;
            try {
                t.optional(T_ID);
                ref = Syntax.pair(t, T_COLON, T_COLON);
            } finally { t.reset(); }
            if (ref) {
                Arrow arrow = new Arrow(start);
                arrow.owner = t.optional(T_ID);
                t.next();
                t.next();
                arrow.reference = t.required(T_ID, "method name expected");
                return arrow;
            }
        }
        if ((start.getType() != T_BROPEN && start.getType() != T_ID) || !ahead(t)) return null;
        Arrow arrow = new Arrow(start);
        boolean parens = t.optional(T_BROPEN) != null;
        Set<String> names = new HashSet<>();
        if (!parens || t.optional(T_BRCLOSE) == null) {
            do {
                Token name = t.required(T_ID, "parameter expected");
                if (!names.add(name.getValue())) throw new ParseException(name, "ZP401 duplicate parameter");
                ZenType type = t.optional(T_AS) == null ? null : ZenType.read(t, env);
                arrow.parameters.add(new ParsedFunctionArgument(name.getValue(), type, null));
            } while (parens && t.optional(T_COMMA) != null);
            if (parens) t.required(T_BRCLOSE, ") expected");
        }
        t.next();
        t.next();
        if (t.optional(T_AOPEN) == null) arrow.body = ParsedExpression.read(t, env);
        else {
            EnvironmentScript local = new EnvironmentScript(env);
            while (t.optional(T_ACLOSE) == null) {
                if (t.peek() == null) throw new ParseException(start, "} expected");
                arrow.block.add(Statement.read(t, local, null));
            }
        }
        return arrow;
    }

    static final class ElementFunction extends ZenTypeFunction {
        final SymbolLocal[] parameters;
        boolean inline;

        ElementFunction(ZenType... types) {
            super(ZenType.ANY, types);
            parameters = new SymbolLocal[types.length];
            for (int i = 0; i < types.length; i++) parameters[i] = new SymbolLocal(types[i], true);
        }
    }

    private ExpressionInvalid error(IEnvironmentMethod env, String message) {
        env.error(getPosition(), message);
        return new ExpressionInvalid(getPosition());
    }

    @Override
    public IPartialExpression compile(IEnvironmentMethod env, ZenType predicted) {
        ElementFunction inline = predicted instanceof ElementFunction ? (ElementFunction) predicted : null;
        ZenType[] types = null;
        ZenType result = null;
        if (predicted instanceof ZenTypeFunction) {
            ZenTypeFunction signature = (ZenTypeFunction) predicted;
            types = signature.getArgumentTypes();
            if (inline == null) result = signature.getReturnType();
        } else if (predicted instanceof ZenTypeNative) {
            Method method = ZenTypeUtil.findFunctionalInterfaceMethod(((ZenTypeNative) predicted).getNativeClass());
            if (method != null) {
                types = Arrays.stream(method.getParameterTypes()).map(env::getType).toArray(ZenType[]::new);
                result = env.getType(method.getReturnType());
            }
        }
        List<ParsedFunctionArgument> args = new ArrayList<>();
        ParsedExpression expression = body;
        if (reference != null) {
            if (types == null) return error(env, "ZP402 reference requires a target signature");
            List<ParsedExpression> values = new ArrayList<>();
            for (int i = 0; i < types.length; i++) {
                String name = "$zpArg" + i;
                args.add(new ParsedFunctionArgument(name, types[i], null));
                values.add(new ParsedExpressionVariable(getPosition(), name));
            }
            ParsedExpression target = owner == null ? new ParsedExpressionVariable(getPosition(), reference.getValue())
                    : new ParsedExpressionMember(getPosition(), new ParsedExpressionVariable(getPosition(), owner.getValue()), reference.getValue());
            expression = new ParsedExpressionCall(getPosition(), target, values);
        } else {
            if (types != null && types.length != parameters.size())
                return error(env, "ZP402 expected " + types.length + " parameters, got " + parameters.size());
            for (int i = 0; i < parameters.size(); i++) {
                ParsedFunctionArgument parameter = parameters.get(i);
                ZenType type = parameter.getType();
                if (type == null && types != null) type = types[i];
                if (type == null) return error(env, "ZP402 missing type for " + parameter.getName());
                if (types != null && !type.equals(types[i])) return error(env, "ZP402 parameter type mismatch");
                args.add(new ParsedFunctionArgument(parameter.getName(), type, null));
            }
        }
        if (inline != null && expression != null) {
            EnvironmentScope scope = new EnvironmentScope(env);
            inline.inline = true;
            for (int i = 0; i < args.size(); i++)
                scope.putValue(args.get(i).getName(), inline.parameters[i], getPosition());
            return expression.compile(scope, null).eval(scope);
        }
        if (result == null) {
            IEnvironmentMethod scope = Inference.scope(env, args, getPosition());
            result = expression == null ? Inference.block(block, scope) : Inference.result(expression, scope);
        }
        List<Statement> statements = new ArrayList<>(block);
        if (expression != null) {
            statements.add(result == ZenType.VOID ? new StatementExpression(expression.getPosition(), expression)
                    : new StatementReturn(expression.getPosition(), result, expression));
        } else {
            for (Statement s : statements) for (Statement sub : s.getSubStatements())
                if (sub instanceof StatementReturn) ((ReturnType) sub).zenplus$result(result);
        }
        return new ParsedExpressionFunction(getPosition(), result, args, statements).compile(env, predicted);
    }
}
