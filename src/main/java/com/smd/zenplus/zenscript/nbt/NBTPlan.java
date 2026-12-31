package com.smd.zenplus.zenscript.nbt;

import java.lang.invoke.*;
import java.util.*;

// One path tree per constant script call site. Never retain a player's tags.
public final class NBTPlan {
    private final NBTMerge.Path path;
    private final boolean only, except;

    private NBTPlan(String method, String[] fields) {
        only = method.endsWith("Only");
        except = method.endsWith("Except");
        if (only || except) path = NBTMerge.select(fields);
        else {
            Map<String,String> rules = new LinkedHashMap<>();
            for (int i = 0; i < fields.length; i += 2) rules.put(fields[i], fields[i+1]);
            path = NBTMerge.rules(rules);
        }
    }

    public static CallSite bind(MethodHandles.Lookup caller, String name, MethodType type, String... fields) {
        return new ConstantCallSite(MethodHandles.constant(NBTPlan.class, new NBTPlan(name, fields)));
    }

    public static void validate(String name, String[] fields) { new NBTPlan(name, fields); }

    NBTCompound apply(NBTCompound target, NBTCompound source) {
        NBTMerge.apply(target.write(), source.tag, path, only, except);
        return target;
    }
}
