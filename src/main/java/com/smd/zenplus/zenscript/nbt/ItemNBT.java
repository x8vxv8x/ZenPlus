package com.smd.zenplus.zenscript.nbt;

import com.smd.zenplus.mixin.StackOriginAccess;
import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.item.IItemStack;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import stanhebben.zenscript.annotations.*;

@ZenRegister
@ZenExpansion("crafttweaker.item.IItemStack")
public final class ItemNBT {
    private ItemNBT() {}

    @ZenMethod
    public static IItemStack withNBT(IItemStack item, NBTCompound data) {
        ItemStack source = origin(item);
        if (source.isEmpty()) throw new IllegalStateException("Cannot copy an empty stack");
        ItemStack result = source.copy();
        result.setTagCompound(data.tag.copy());
        return new crafttweaker.mc1120.item.MCItemStack(result);
    }

    private static ItemStack origin(IItemStack item) {
        if (!(item instanceof StackOriginAccess))
            throw new IllegalArgumentException("Expected a CraftTweaker MCItemStack");
        return ((StackOriginAccess) item).zenplus$getOrigin();
    }

    @ZenGetter("nbt")
    public static NBTCompound read(IItemStack item) {
        return NBTCompound.read(origin(item).getTagCompound());
    }

    @ZenGetter("mutableNBT")
    public static NBTCompound edit(IItemStack item) {
        ItemStack stack = origin(item);
        if (stack.isEmpty()) throw new IllegalStateException("Cannot edit an empty stack");
        if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
        return NBTCompound.edit(stack.getTagCompound());
    }
}
