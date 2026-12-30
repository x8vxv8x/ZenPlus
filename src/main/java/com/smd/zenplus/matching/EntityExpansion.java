package com.smd.zenplus.matching;

import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.entity.IEntityDefinition;
import stanhebben.zenscript.annotations.ZenMethod;
import crafttweaker.api.entity.IEntity;
import net.minecraft.entity.Entity;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityRegistry;
import stanhebben.zenscript.annotations.ZenGetter;
import stanhebben.zenscript.annotations.ZenExpansion;

@ZenRegister
@ZenExpansion("crafttweaker.entity.IEntity")
public final class EntityExpansion {
    private EntityExpansion() {}

    static Class<?> key(IEntityDefinition target) {
        Object entry = target == null ? null : target.getInternal();
        return entry instanceof EntityEntry ? ((EntityEntry) entry).getEntityClass() : null;
    }

    private static Class<? extends Entity> entityType(IEntity value) {
        Entity entity = value == null ? null : (Entity) value.getInternal();
        return entity == null ? null : entity.getClass();
    }

    @ZenMethod
    public static boolean isInstanceOf(IEntity value, IEntityDefinition target) {
        Class<?> type = key(target);
        return type != null && value != null && type.isInstance(value.getInternal());
    }

    @ZenGetter("registryName")
    public static String registryName(IEntity value) {
        Class<? extends Entity> type = entityType(value);
        EntityEntry entry = type == null ? null : EntityRegistry.getEntry(type);
        return entry == null || entry.getRegistryName() == null ? null : entry.getRegistryName().toString();
    }

    @ZenMethod
    public static boolean isType(IEntity value, IEntityDefinition target) {
        Object type = entityType(value);
        return type != null && type == key(target);
    }

    @ZenMethod
    public static boolean isAnyOf(IEntity value, IEntityDefinition... targets) {
        Object type = entityType(value);
        if (type == null || targets == null) return false;
        for (IEntityDefinition target : targets) {
            if (type == key(target)) return true;
        }
        return false;
    }

    @ZenMethod
    public static boolean isIn(IEntity value, TypeSet targets) {
        return targets != null && targets.contains(entityType(value));
    }
}
