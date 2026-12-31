package com.smd.zenplus.mixin;

import crafttweaker.mc1120.item.MCItemStack;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = MCItemStack.class, remap = false)
public interface StackOriginAccess {
    @Accessor("origin")
    ItemStack zenplus$getOrigin();
}
