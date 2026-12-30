package com.smd.zenplus.matching;

import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.item.IItemStack;
import stanhebben.zenscript.annotations.ZenMethod;
import net.minecraft.item.ItemStack;
import stanhebben.zenscript.annotations.ZenExpansion;

@ZenRegister
@ZenExpansion("crafttweaker.item.IItemStack")
public final class ItemExpansion {
    private ItemExpansion() {}

    private static ItemStack unwrap(IItemStack value) {
        return value == null ? ItemStack.EMPTY : (ItemStack) value.getInternal();
    }

    static Object key(IItemStack value) {
        ItemStack stack = unwrap(value);
        return stack == null || stack.isEmpty() ? null : stack.getItem();
    }

    @ZenMethod
    public static boolean isVariant(IItemStack value, IItemStack target) {
        return isType(value, target) && unwrap(value).getItemDamage() == unwrap(target).getItemDamage();
    }

    @ZenMethod
    public static boolean isExact(IItemStack value, IItemStack target) {
        return isVariant(value, target) && ItemStack.areItemStackTagsEqual(unwrap(value), unwrap(target));
    }

    @ZenMethod
    public static boolean isType(IItemStack value, IItemStack target) {
        Object type = key(value);
        return type != null && type == key(target);
    }

    @ZenMethod
    public static boolean isAnyOf(IItemStack value, IItemStack... targets) {
        Object type = key(value);
        if (type == null || targets == null) return false;
        for (IItemStack target : targets) {
            if (type == key(target)) return true;
        }
        return false;
    }

    @ZenMethod
    public static boolean isIn(IItemStack value, TypeSet targets) {
        return targets != null && targets.contains(key(value));
    }
}
