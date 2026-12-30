package com.smd.zenplus.matching;

import crafttweaker.api.block.IBlock;
import crafttweaker.api.block.IBlockState;
import crafttweaker.api.entity.IEntity;
import crafttweaker.api.entity.IEntityDefinition;
import crafttweaker.api.item.IItemStack;
import crafttweaker.api.minecraft.CraftTweakerMC;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.registry.EntityEntry;

public final class TypeKeys {
    private TypeKeys() {}

    public static Block key(IBlock value) {
        return value == null ? null : CraftTweakerMC.getBlock(value);
    }

    public static Block key(IBlockState value) {
        return value == null ? null : CraftTweakerMC.getBlockState(value).getBlock();
    }

    public static ItemStack unwrap(IItemStack value) {
        return value == null ? ItemStack.EMPTY : (ItemStack) value.getInternal();
    }

    public static Item key(IItemStack value) {
        ItemStack stack = unwrap(value);
        return stack == null || stack.isEmpty() ? null : stack.getItem();
    }

    public static Class<?> key(IEntityDefinition target) {
        Object entry = target == null ? null : target.getInternal();
        return entry instanceof EntityEntry ? ((EntityEntry) entry).getEntityClass() : null;
    }

    public static Class<? extends Entity> entityType(IEntity value) {
        Entity entity = value == null ? null : (Entity) value.getInternal();
        return entity == null ? null : entity.getClass();
    }
}
