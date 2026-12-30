package com.smd.zenplus.zenscript.vanilla.block;

import com.smd.zenplus.zenscript.collection.TypeSet;
import static com.smd.zenplus.matching.TypeKeys.key;
import crafttweaker.annotations.ZenRegister;
import stanhebben.zenscript.annotations.ZenMethod;
import crafttweaker.api.block.IBlock;
import stanhebben.zenscript.annotations.ZenExpansion;

@ZenRegister
@ZenExpansion("crafttweaker.block.IBlock")
public final class BlockExpansion {
    private BlockExpansion() {}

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
