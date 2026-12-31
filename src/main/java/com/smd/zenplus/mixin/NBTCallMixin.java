package com.smd.zenplus.mixin;

import com.smd.zenplus.compiler.NBTChain;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import stanhebben.zenscript.compiler.IEnvironmentMethod;
import stanhebben.zenscript.expression.*;
import stanhebben.zenscript.type.natives.IJavaMethod;

@Mixin(value = ExpressionCallVirtual.class, remap = false)
public abstract class NBTCallMixin implements NBTChain.Call {
    @Shadow @Final private Expression receiver;
    @Shadow @Final private Expression[] arguments;
    @Shadow @Final private IJavaMethod method;

    public Expression zenplus$root() { return receiver; }
    public Expression[] zenplus$args() { return arguments; }
    public IJavaMethod zenplus$method() { return method; }

    @Inject(method = "compile", at = @At("HEAD"), cancellable = true)
    private void zenplus$chain(boolean result, IEnvironmentMethod env, CallbackInfo ci) {
        if (NBTChain.plan(this, result, env) || receiver instanceof NBTChain.Call && NBTChain.compile(this, result, env)) ci.cancel();
    }
}
