package com.smd.zenplus.capability;

import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.player.IPlayer;
import crafttweaker.api.minecraft.CraftTweakerMC;
import net.minecraft.entity.player.EntityPlayer;
import stanhebben.zenscript.annotations.ZenExpansion;
import stanhebben.zenscript.annotations.ZenGetter;

@ZenRegister
@ZenExpansion("crafttweaker.player.IPlayer")
public final class ExpandPlayer {
    @ZenGetter("persistentAttributes")
    public static ZenPersistentAttributes attributes(IPlayer self) {
        EntityPlayer player = CraftTweakerMC.getPlayer(self);
        if (player == null || player.world.isRemote) return null;
        PlayerAbilities abilities = PlayerAbilities.of(player);
        return abilities == null ? null : new ZenPersistentAttributes(player,
                (PersistentAttributes) abilities.get("zenplus:attributes"));
    }
}
