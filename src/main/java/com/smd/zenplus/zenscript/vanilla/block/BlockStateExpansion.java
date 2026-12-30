package com.smd.zenplus.zenscript.vanilla.block;

import com.smd.zenplus.zenscript.collection.TypeSet;
import static com.smd.zenplus.matching.TypeKeys.key;
import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.block.IBlockState;
import stanhebben.zenscript.annotations.ZenMethod;
import crafttweaker.api.minecraft.CraftTweakerMC;
import net.minecraft.block.Block;
import stanhebben.zenscript.annotations.ZenExpansion;

@ZenRegister
@ZenExpansion("crafttweaker.block.IBlockState")
public final class BlockStateExpansion {
    private BlockStateExpansion() {}

    @ZenMethod
    public static boolean isVariant(IBlockState value, IBlockState target) {
        Block block = key(value);
        return block != null && block == key(target)
            && block.getMetaFromState(CraftTweakerMC.getBlockState(value))
                == block.getMetaFromState(CraftTweakerMC.getBlockState(target));
    }

    @ZenMethod
    public static boolean isExact(IBlockState value, IBlockState target) {
        return value != null && target != null
            && CraftTweakerMC.getBlockState(value).equals(CraftTweakerMC.getBlockState(target));
    }

    @ZenMethod
    public static boolean isType(IBlockState value, IBlockState target) {
        Object type = key(value);
        return type != null && type == key(target);
    }

    @ZenMethod
    public static boolean isAnyOf(IBlockState value, IBlockState... targets) {
        Object type = key(value);
        if (type == null || targets == null) return false;
        for (IBlockState target : targets) {
            if (type == key(target)) return true;
        }
        return false;
    }

    @ZenMethod
    public static boolean isIn(IBlockState value, TypeSet targets) {
        return targets != null && targets.contains(key(value));
    }
}
