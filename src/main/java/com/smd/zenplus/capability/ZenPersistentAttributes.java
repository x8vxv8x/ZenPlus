package com.smd.zenplus.capability;

import java.util.UUID;
import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.entity.attribute.IEntityAttributeModifier;
import crafttweaker.api.minecraft.CraftTweakerMC;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

@ZenRegister
@ZenClass("mods.zenplus.PersistentAttributes")
public final class ZenPersistentAttributes {
    private final EntityPlayer player;
    private final PersistentAttributes data;

    ZenPersistentAttributes(EntityPlayer player, PersistentAttributes data) {
        this.player = player;
        this.data = data;
    }

    @ZenMethod
    public boolean add(String name, IEntityAttributeModifier modifier) {
        return data.add(player.getAttributeMap(), name, CraftTweakerMC.getAttributeModifier(modifier));
    }

    @ZenMethod
    public boolean set(String name, String modifierName, double amount, int operation, String uuid) {
        return data.set(player.getAttributeMap(), name, modifierName, amount, operation, uuid);
    }

    public boolean setBound(ModifierKey key, String label, double amount, int operation) {
        return data.nativeSet(player.getAttributeMap(), key.attribute, key.name, label, amount, operation, key.id);
    }

    @ZenMethod
    public boolean set(String name, String modifierName, double amount, int operation, UUID uuid) {
        return data.set(player.getAttributeMap(), name, modifierName, amount, operation, uuid);
    }

    @ZenMethod
    public boolean has(String name, UUID uuid) {
        return data.find(player.getAttributeMap(), name, uuid) != null;
    }

    @ZenMethod
    public IEntityAttributeModifier get(String name, UUID uuid) {
        AttributeModifier value = data.find(player.getAttributeMap(), name, uuid);
        return value == null ? null : CraftTweakerMC.getIEntityAttributeModifier(PersistentAttributes.copy(value));
    }

    @ZenMethod
    public IEntityAttributeModifier[] getAll(String name) {
        return data.values(player.getAttributeMap(), name).stream().map(PersistentAttributes::copy)
                .map(CraftTweakerMC::getIEntityAttributeModifier).toArray(IEntityAttributeModifier[]::new);
    }

    @ZenMethod
    public boolean remove(String name, UUID uuid) {
        return data.remove(player.getAttributeMap(), name, uuid);
    }

    @ZenMethod
    public void clear(String name) {
        data.clear(player.getAttributeMap(), name);
    }

    @ZenMethod
    public void clearAll() {
        data.clearAll(player.getAttributeMap());
    }

}
