package com.smd.zenplus.smoke;

import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

@ZenClass("zenplus.test.CallbackProbe")
public final class CallbackProbe {
    @ZenClass("zenplus.test.Damage")
    @FunctionalInterface
    public interface Damage {
        @ZenMethod float apply(float damage, boolean active);
    }

    @ZenMethod
    public static float run(Damage callback, boolean active) {
        return callback.apply(10f, active);
    }
}
