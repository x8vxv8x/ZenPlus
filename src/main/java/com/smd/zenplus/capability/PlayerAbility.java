package com.smd.zenplus.capability;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.INBTSerializable;

public interface PlayerAbility extends INBTSerializable<NBTTagCompound> {
    default boolean keepOnDeath() {
        return true;
    }

    default void restore(EntityPlayer player) {}
}
