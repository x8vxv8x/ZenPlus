package com.smd.zenplus.matching;

import crafttweaker.annotations.ZenRegister;
import stanhebben.zenscript.annotations.ZenMethod;
import crafttweaker.api.block.IBlock;
import crafttweaker.api.minecraft.CraftTweakerMC;
import stanhebben.zenscript.annotations.ZenExpansion;

@ZenRegister
@ZenExpansion("crafttweaker.block.IBlock")
public final class BlockExpansion {
    private BlockExpansion() {}

    private static Object key(IBlock value) {
        return value == null ? null : CraftTweakerMC.getBlock(value);
    }

    @ZenMethod
    public static boolean isVariant(IBlock value, IBlock target) {
        return isType(value, target) && value.getMeta() == target.getMeta();
    }

    @ZenMethod
    public static boolean isType(IBlock value, IBlock target) {
        Object type = key(value);
        return type != null && type == key(target);
    }

    @ZenMethod
    public static boolean isAnyOf(IBlock value, IBlock... targets) {
        Object type = key(value);
        if (type == null || targets == null) return false;
        for (IBlock target : targets) {
            if (type == key(target)) return true;
        }
        return false;
    }

    @ZenMethod
    public static boolean isIn(IBlock value, TypeSet targets) {
        return targets != null && targets.contains(key(value));
    }
}
