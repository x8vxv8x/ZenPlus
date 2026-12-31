package com.smd.zenplus.zenscript.nbt;

import java.util.*;
import net.minecraft.nbt.*;

// Stage only changed branches. No writes until all input has been read and validated.
final class NBTMerge {
    private final List<Runnable> writes = new ArrayList<>();

    static void merge(NBTTagCompound target, NBTTagCompound source) {
        if (target == source) return;
        NBTMerge plan = new NBTMerge();
        plan.combine(target, source, null, false);
        plan.commit();
    }

    private void commit() {
        for (Runnable write : writes) write.run();
    }

    enum Rule { MERGE, KEEP, REMOVE, APPEND, INDEX, REPLACE }

    static final class Path {
        final Map<String,Path> children = new LinkedHashMap<>();
        Rule rule;

        void put(String path, Rule value) {
            Path node = this;
            StringBuilder key = new StringBuilder();
            for (int i = 0; i <= path.length(); i++) {
                char ch = i == path.length() ? '.' : path.charAt(i);
                if (ch == '\\') {
                    if (++i == path.length()) throw new IllegalArgumentException(path);
                    key.append(path.charAt(i));
                } else if (ch == '.') {
                    if (key.length() == 0) throw new IllegalArgumentException(path);
                    node = node.children.computeIfAbsent(key.toString(), k -> new Path());
                    key.setLength(0);
                } else key.append(ch);
            }
            node.rule = value;
        }
    }

    static Path select(String[] fields) {
        Path path = new Path();
        for (String field : fields) path.put(field, Rule.MERGE);
        return path;
    }

    static Path rules(Map<String,String> rules) {
        Path path = new Path();
        rules.forEach((k,v) -> path.put(k, Rule.valueOf(v.toUpperCase(Locale.ROOT))));
        return path;
    }

    static void apply(NBTTagCompound target, NBTTagCompound source, Path path, boolean only, boolean except) {
        NBTMerge plan = new NBTMerge();
        if (except) plan.exclude(target, source, path);
        else plan.combine(target, source, path, only);
        plan.commit();
    }

    private void exclude(NBTTagCompound dst, NBTTagCompound src, Path path) {
        for (String key : src.getKeySet()) {
            Path sub = path.children.get(key);
            if (sub != null && sub.rule != null) continue;
            NBTBase value = src.getTag(key);
            if (sub != null && value instanceof NBTTagCompound) {
                NBTTagCompound child = dst.getCompoundTag(key);
                exclude(child, (NBTTagCompound) value, sub);
                if (!dst.hasKey(key, 10)) set(dst, key, child);
            } else mergeValue(dst, key, value);
        }
    }

    private void set(NBTTagCompound dst, String key, NBTBase value) {
        writes.add(() -> dst.setTag(key, value));
    }

    private void mergeValue(NBTTagCompound dst, String key, NBTBase value) {
        if (value instanceof NBTTagCompound && dst.hasKey(key, 10))
            combine(dst.getCompoundTag(key), (NBTTagCompound) value, null, false);
        else set(dst, key, value.copy());
    }

    private void combine(NBTTagCompound dst, NBTTagCompound src, Path path, boolean only) {
        Set<String> keys = only ? path.children.keySet() : src.getKeySet();
        if (!only && path != null) {
            keys = new LinkedHashSet<>(keys);
            keys.addAll(path.children.keySet());
        }
        for (String key : keys) {
            Path sub = path == null ? null : path.children.get(key);
            Rule rule = sub == null ? null : sub.rule;
            NBTBase value = src.getTag(key), old = dst.getTag(key);
            if (rule == Rule.REMOVE) {
                writes.add(() -> dst.removeTag(key));
                continue;
            }
            if (rule == Rule.KEEP && old != null) continue;
            if (!only && value == null && old instanceof NBTTagCompound && sub != null && !sub.children.isEmpty()) {
                combine((NBTTagCompound) old, new NBTTagCompound(), sub, false);
                continue;
            }
            if (value == null) continue;
            if (rule == Rule.APPEND || rule == Rule.INDEX) {
                if (!(value instanceof NBTTagList) && (rule == Rule.INDEX ||
                        !(value instanceof NBTTagIntArray || value instanceof NBTTagByteArray || value instanceof NBTTagLongArray)))
                    throw new IllegalArgumentException("Invalid list or array rule at " + key);
                if (old == null) set(dst, key, value.copy());
                else if (old.getId() != value.getId()) throw new IllegalArgumentException("Type mismatch at " + key);
                else if (value instanceof NBTTagList) lists((NBTTagList) old, (NBTTagList) value, rule == Rule.INDEX);
                else set(dst, key, append(old, value));
            } else if (rule == Rule.REPLACE) set(dst, key, value.copy());
            else if (sub != null && !sub.children.isEmpty() && (!only || rule == null)) {
                if (!(value instanceof NBTTagCompound)) {
                    if (only) continue;
                    throw new IllegalArgumentException("Expected compound at " + key);
                }
                NBTTagCompound child = dst.getCompoundTag(key);
                int start = writes.size();
                combine(child, (NBTTagCompound) value, sub, only);
                if (!(old instanceof NBTTagCompound) && (!only || writes.size() > start)) set(dst, key, child);
            } else mergeValue(dst, key, value);
        }
    }

    private static NBTBase append(NBTBase a, NBTBase b) {
        if (a instanceof NBTTagIntArray) {
            int[] x = ((NBTTagIntArray) a).getIntArray(), y = ((NBTTagIntArray) b).getIntArray();
            int[] z = Arrays.copyOf(x, Math.addExact(x.length,y.length));
            System.arraycopy(y,0,z,x.length,y.length);
            return new NBTTagIntArray(z);
        }
        if (a instanceof NBTTagByteArray) {
            byte[] x = ((NBTTagByteArray) a).getByteArray(), y = ((NBTTagByteArray) b).getByteArray();
            byte[] z = Arrays.copyOf(x, Math.addExact(x.length,y.length));
            System.arraycopy(y,0,z,x.length,y.length);
            return new NBTTagByteArray(z);
        }
        long[] x = NBTArrays.longs((NBTTagLongArray) a), y = NBTArrays.longs((NBTTagLongArray) b);
        long[] z = Arrays.copyOf(x, Math.addExact(x.length,y.length));
        System.arraycopy(y,0,z,x.length,y.length);
        return new NBTTagLongArray(z);
    }

    private void lists(NBTTagList dst, NBTTagList src, boolean index) {
        if (dst.getTagType() != 0 && src.getTagType() != 0 && dst.getTagType() != src.getTagType())
            throw new IllegalArgumentException("List type mismatch");
        for (int i = 0; i < src.tagCount(); i++) {
            final int pos = i;
            NBTBase value = src.get(i);
            if (index && i < dst.tagCount() && value instanceof NBTTagCompound) {
                combine(dst.getCompoundTagAt(i), (NBTTagCompound) value, null, false);
            } else {
                NBTBase copy = value.copy();
                if (index && i < dst.tagCount()) writes.add(() -> dst.set(pos, copy));
                else writes.add(() -> dst.appendTag(copy));
            }
        }
    }

    private static Object key(NBTTagCompound child, String key, int type) {
        if (!child.hasKey(key, type)) throw new IllegalArgumentException("Invalid key " + key);
        return type == 3 ? child.getInteger(key) : child.getString(key);
    }

    static void keyed(NBTTagList dst, NBTTagList src, String key, int type) {
        NBTMerge plan = new NBTMerge();
        Map<Object,NBTTagCompound> index = dst.tagCount() > 8 ? new HashMap<>() : null;
        for (int i = 0; i < dst.tagCount(); i++) {
            NBTTagCompound item = dst.getCompoundTagAt(i);
            Object id = key(item, key, type);
            if (index != null ? index.put(id, item) != null : lookup(dst, i, key, type, id) != null)
                throw new IllegalArgumentException("Duplicate destination key " + id);
        }
        Set<Object> seen = new HashSet<>();
        for (int i = 0; i < src.tagCount(); i++) {
            NBTTagCompound item = src.getCompoundTagAt(i);
            Object id = key(item, key, type);
            if (!seen.add(id)) throw new IllegalArgumentException("Duplicate source key " + id);
            NBTTagCompound match = index == null ? lookup(dst, dst.tagCount(), key, type, id) : index.get(id);
            if (match != null) plan.combine(match, item, null, false);
            else {
                NBTTagCompound copy = item.copy();
                plan.writes.add(() -> dst.appendTag(copy));
            }
        }
        plan.commit();
    }

    private static NBTTagCompound lookup(NBTTagList list, int limit, String key, int type, Object id) {
        for (int i = 0; i < limit; i++) {
            NBTTagCompound item = list.getCompoundTagAt(i);
            if (id.equals(key(item,key,type))) return item;
        }
        return null;
    }
}
