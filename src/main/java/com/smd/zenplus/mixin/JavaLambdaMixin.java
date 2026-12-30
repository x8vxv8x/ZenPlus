package com.smd.zenplus.mixin;

import java.util.IdentityHashMap;
import java.util.Map;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import stanhebben.zenscript.compiler.IEnvironmentMethod;
import stanhebben.zenscript.expression.ExpressionJavaLambda;
import stanhebben.zenscript.statements.Statement;
import stanhebben.zenscript.statements.StatementReturn;
import stanhebben.zenscript.type.ZenType;
import stanhebben.zenscript.util.ZenTypeUtil;

@Mixin(value = ExpressionJavaLambda.class, remap = false)
public abstract class JavaLambdaMixin {
    @Shadow @Final private Class<?> interfaceClass;

    // CRT skips the return cast for an unannotated function. The JVM still
    // requires the primitive return opcode of the target interface.
    @Redirect(method = "compile", at = @At(value = "INVOKE",
            target = "Lstanhebben/zenscript/statements/Statement;compile(Lstanhebben/zenscript/compiler/IEnvironmentMethod;)V"))
    private void zenplus$compileStatement(Statement statement, IEnvironmentMethod env) {
        Class<?> result = ZenTypeUtil.findFunctionalInterfaceMethod(interfaceClass).getReturnType();
        if (!result.isPrimitive() || result == void.class || result == boolean.class) {
            statement.compile(env);
            return;
        }
        ZenType expected = env.getType(result);
        Map<ReturnAccess, ZenType> saved = new IdentityHashMap<>();
        try {
            for (Statement part : statement.getSubStatements()) {
                if (!(part instanceof StatementReturn)) continue;
                ReturnAccess access = (ReturnAccess) part;
                ZenType previous = access.zenplus$declaredResult();
                if (previous == null || previous == ZenType.ANY) {
                    saved.put(access, previous);
                    access.zenplus$result(expected);
                }
            }
            statement.compile(env);
        } finally {
            saved.forEach(ReturnAccess::zenplus$result);
        }
    }
}
