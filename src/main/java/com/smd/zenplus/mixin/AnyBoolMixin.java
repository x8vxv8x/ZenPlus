package com.smd.zenplus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import stanhebben.zenscript.util.MethodOutput;

// CRT 719 generates an empty stack for Object.hashCode and rejects bool -> bool.
@Mixin(targets = "stanhebben.zenscript.type.ZenTypeBool$AnyDefinitionBool", remap = false)
public abstract class AnyBoolMixin {
    @org.spongepowered.asm.mixin.Shadow private void getValue(MethodOutput out) { throw new AssertionError(); }

    @Inject(method = "defineHashCode", at = @At("HEAD"), cancellable = true)
    private void zenplus$hash(MethodOutput out, CallbackInfo ci) {
        out.loadObject(0);
        out.invokeSpecial("java/lang/Object", "hashCode", "()I");
        out.returnInt();
        ci.cancel();
    }

    @Inject(method = "defineAsBool", at = @At("HEAD"), cancellable = true)
    private void zenplus$boolean(MethodOutput out, CallbackInfo ci) {
        getValue(out);
        out.returnInt();
        ci.cancel();
    }
}
