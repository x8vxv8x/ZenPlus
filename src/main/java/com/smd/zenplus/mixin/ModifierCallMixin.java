package com.smd.zenplus.mixin;

import com.smd.zenplus.capability.*;
import org.objectweb.asm.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import stanhebben.zenscript.compiler.IEnvironmentMethod;
import stanhebben.zenscript.expression.*;
import stanhebben.zenscript.type.ZenType;
import stanhebben.zenscript.type.natives.IJavaMethod;
import stanhebben.zenscript.type.natives.JavaMethod;

@Mixin(value = ExpressionCallVirtual.class, remap = false)
public abstract class ModifierCallMixin {
    @Shadow @Final private Expression receiver;
    @Shadow @Final private IJavaMethod method;
    @Shadow @Final private Expression[] arguments;

    @Inject(method = "compile", at = @At("HEAD"), cancellable = true)
    private void zenplus$bind(boolean result, IEnvironmentMethod env, CallbackInfo ci) {
        if (arguments.length != 5 || receiver.getType().toJavaClass() != ZenPersistentAttributes.class
                || !(arguments[0] instanceof StringLiteralAccess) || !(arguments[4] instanceof StringLiteralAccess)
                || arguments[1].getType() != ZenType.STRING || arguments[2].getType() != ZenType.DOUBLE
                || arguments[3].getType() != ZenType.INT) return;
        if (!(method instanceof JavaMethod)) return;
        java.lang.reflect.Method target = ((JavaMethod) method).getMethod();
        if (target.getDeclaringClass() != ZenPersistentAttributes.class || !target.getName().equals("set")
                || !Type.getMethodDescriptor(target).equals("(Ljava/lang/String;Ljava/lang/String;DILjava/lang/String;)Z")) return;
        receiver.compile(true, env);
        MethodVisitor out = env.getOutput().getVisitor();
        out.visitInvokeDynamicInsn("modifierKey", "()" + Type.getDescriptor(ModifierKey.class),
                new Handle(Opcodes.H_INVOKESTATIC, Type.getInternalName(ModifierKey.class), "bind",
                        "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/invoke/CallSite;", false),
                ((StringLiteralAccess) arguments[0]).zenplus$text(), ((StringLiteralAccess) arguments[4]).zenplus$text());
        for (int i = 1; i <= 3; i++) arguments[i].compile(true, env);
        out.visitMethodInsn(Opcodes.INVOKEVIRTUAL, Type.getInternalName(ZenPersistentAttributes.class),
                "setBound", "(" + Type.getDescriptor(ModifierKey.class) + "Ljava/lang/String;DI)Z", false);
        if (!result) out.visitInsn(Opcodes.POP);
        ci.cancel();
    }
}
