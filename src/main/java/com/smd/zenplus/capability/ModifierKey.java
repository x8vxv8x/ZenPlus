package com.smd.zenplus.capability;

import com.smd.zenplus.compiler.UuidInitializer;
import java.lang.invoke.*;
import java.util.UUID;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.IAttribute;

public final class ModifierKey {
    final IAttribute attribute;
    final String name;
    final UUID id;

    private ModifierKey(String name, String text) {
        this.name = name;
        id = UuidInitializer.parse(text);
        IAttribute match = null;
        for (IAttribute key : new IAttribute[]{SharedMonsterAttributes.MAX_HEALTH,
                SharedMonsterAttributes.ATTACK_DAMAGE, SharedMonsterAttributes.MOVEMENT_SPEED,
                SharedMonsterAttributes.ARMOR, SharedMonsterAttributes.ARMOR_TOUGHNESS,
                SharedMonsterAttributes.LUCK, SharedMonsterAttributes.FOLLOW_RANGE,
                SharedMonsterAttributes.ATTACK_SPEED, SharedMonsterAttributes.KNOCKBACK_RESISTANCE,
                SharedMonsterAttributes.FLYING_SPEED}) {
            if (key.getName().equalsIgnoreCase(name)) match = key;
        }
        attribute = match;
    }

    public static CallSite bind(MethodHandles.Lookup caller, String method, MethodType type,
                                String name, String text) {
        return new ConstantCallSite(MethodHandles.constant(ModifierKey.class, new ModifierKey(name, text)));
    }
}
