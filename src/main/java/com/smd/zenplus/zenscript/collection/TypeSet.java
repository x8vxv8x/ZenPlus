package com.smd.zenplus.zenscript.collection;

import com.smd.zenplus.matching.TypeKeys;
import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.block.IBlockState;
import crafttweaker.api.entity.IEntityDefinition;
import crafttweaker.api.item.IItemStack;
import stanhebben.zenscript.annotations.ZenMethod;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.function.Function;
import stanhebben.zenscript.annotations.ZenClass;

@ZenRegister
@ZenClass("mods.zenplus.TypeSet")
public final class TypeSet {
    private final Set<Object> keys = Collections.newSetFromMap(new IdentityHashMap<>());

    private <T> TypeSet(T[] targets, Function<T, Object> key) {
        if (targets == null) return;
        for (T target : targets) {
            Object value = key.apply(target);
            if (value != null) keys.add(value);
        }
    }

    public boolean contains(Object key) {
        return key != null && keys.contains(key);
    }

    @ZenMethod
    public static TypeSet items(IItemStack... targets) {
        return new TypeSet(targets, TypeKeys::key);
    }

    @ZenMethod
    public static TypeSet blocks(IBlockState... targets) {
        return new TypeSet(targets, TypeKeys::key);
    }

    @ZenMethod
    public static TypeSet entities(IEntityDefinition... targets) {
        return new TypeSet(targets, TypeKeys::key);
    }
}
