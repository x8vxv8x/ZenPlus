package com.smd.zenplus.zenscript.nbt;

import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.entity.IEntity;
import crafttweaker.api.minecraft.CraftTweakerMC;
import stanhebben.zenscript.annotations.*;

@ZenRegister
@ZenExpansion("crafttweaker.entity.IEntity")
public final class EntityNBT {
    private EntityNBT() {}

    @ZenGetter("forgeNBT")
    public static NBTCompound forgeData(IEntity entity) {
        return NBTCompound.edit(CraftTweakerMC.getEntity(entity).getEntityData());
    }
}
