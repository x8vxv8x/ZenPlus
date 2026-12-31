package com.smd.zenplus.zenscript.nbt;

import net.minecraft.nbt.*;

// Stable entry points for generated script classes. Keep Minecraft method names inside the mod.
public final class NBTAccess {
    private NBTAccess() {}

    public static NBTTagCompound raw(NBTCompound c) { return c == null ? null : c.tag; }
    public static NBTTagList raw(NBTList l) { return l == null ? null : l.tag; }
    public static boolean writable(NBTCompound c) { return c != null && c.writable; }
    public static boolean writable(NBTList l) { return l != null && l.writable; }

    private static void check(NBTBase tag, boolean writable) {
        if (tag == null) throw new NullPointerException();
        if (!writable) throw new IllegalStateException("Read-only NBT");
    }

    public static NBTTagCompound getCompound(NBTTagCompound c, boolean w, String key) {
        NBTBase v = c.getTag(key);
        return v instanceof NBTTagCompound ? (NBTTagCompound) v : null;
    }

    public static NBTTagList getList(NBTTagCompound c, boolean w, String key) {
        NBTBase v = c.getTag(key);
        return v instanceof NBTTagList ? (NBTTagList) v : null;
    }

    public static NBTTagCompound getOrCreateCompound(NBTTagCompound c, boolean w, String key) {
        check(c, w);
        if (!c.hasKey(key)) c.setTag(key, new NBTTagCompound());
        if (!c.hasKey(key, 10)) throw new IllegalArgumentException("Expected Compound at " + key);
        return c.getCompoundTag(key);
    }

    public static NBTTagList getOrCreateList(NBTTagCompound c, boolean w, String key) {
        check(c, w);
        if (!c.hasKey(key)) c.setTag(key, new NBTTagList());
        NBTTagList list = getList(c, w, key);
        if (list == null) throw new IllegalArgumentException("Expected List at " + key);
        return list;
    }

    private static void type(NBTTagList l, int id) {
        if (l.getTagType() != 0 && l.getTagType() != id)
            throw new IllegalArgumentException("Unexpected NBT list element type");
    }

    public static void checkCompounds(NBTList l) { type(l.tag, 10); }
    public static NBTTagCompound element(NBTList l, int i) { return l.tag.getCompoundTagAt(i); }

    private static void index(NBTTagList l, int i, int id) {
        if (i < 0 || i >= l.tagCount()) throw new IndexOutOfBoundsException(Integer.toString(i));
        type(l, id);
    }

    public static NBTTagCompound getCompound(NBTTagList l, boolean w, int i) {
        index(l, i, 10);
        return l.getCompoundTagAt(i);
    }

    public static NBTTagCompound addCompound(NBTTagList l, boolean w) {
        check(l, w);
        type(l, 10);
        NBTTagCompound child = new NBTTagCompound();
        l.appendTag(child);
        return child;
    }

    public static NBTTagCompound findString(NBTTagList l, boolean w, String key, String value) {
        return findString(l, w, key, value, 0);
    }

    public static NBTTagCompound findString(NBTTagList l, boolean w, String key, String value, int start) {
        if (l == null) throw new NullPointerException();
        if (start < 0) throw new IndexOutOfBoundsException(Integer.toString(start));
        type(l, 10);
        for (int i = start; i < l.tagCount(); i++) {
            NBTTagCompound child = l.getCompoundTagAt(i);
            NBTBase v = child.getTag(key);
            if (v instanceof NBTTagString && value.equals(((NBTTagString) v).getString())) return child;
        }
        return null;
    }

    public static NBTTagCompound findInt(NBTTagList l, boolean w, String key, int value) {
        type(l, 10);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound child = l.getCompoundTagAt(i);
            NBTBase v = child.getTag(key);
            if (v instanceof NBTTagInt && ((NBTTagInt) v).getInt() == value) return child;
        }
        return null;
    }

    public static boolean has(NBTTagCompound c, boolean w, String k) { return c.hasKey(k); }
    public static boolean hasKey(NBTTagCompound c, boolean w, String k) { return c.hasKey(k); }
    public static int typeOf(NBTTagCompound c, boolean w, String k) { return c.getTagId(k); }
    public static void remove(NBTTagCompound c, boolean w, String k) { check(c, w); c.removeTag(k); }
    public static int size(NBTTagList l, boolean w) { return l.tagCount(); }

    public static void addIntClamped(NBTTagCompound c, boolean w, String k, int v, int min, int max) {
        if (c == null) throw new NullPointerException();
        if (min > max) throw new IllegalArgumentException("Inverted bounds");
        setInt(c, w, k, (int) Math.max(min, Math.min(max, (long) c.getInteger(k) + v)));
    }

    public static int getInt(NBTTagCompound c, boolean w, String k) { return c.getInteger(k); }
    public static int getInt(NBTTagCompound c, boolean w, String k, int fallback) {
        return c.hasKey(k, 99) ? c.getInteger(k) : fallback;
    }
    public static void setInt(NBTTagCompound c, boolean w, String k, int v) {
        check(c, w);
        c.setInteger(k, v);
    }
    public static void addInt(NBTTagCompound c, boolean w, String k, int v) {
        setInt(c, w, k, c.getInteger(k) + v);
    }
    public static int getInt(NBTTagList l, boolean w, int i) {
        index(l, i, 3);
        return ((NBTTagInt) l.get(i)).getInt();
    }
    public static void setInt(NBTTagList l, boolean w, int i, int v) {
        check(l, w);
        index(l, i, 3);
        l.set(i, new NBTTagInt(v));
    }
    public static void addInt(NBTTagList l, boolean w, int v) {
        check(l, w);
        type(l, 3);
        l.appendTag(new NBTTagInt(v));
    }

    public static long getLong(NBTTagCompound c, boolean w, String k) { return c.getLong(k); }
    public static long getLong(NBTTagCompound c, boolean w, String k, long fallback) {
        return c.hasKey(k, 99) ? c.getLong(k) : fallback;
    }
    public static void setLong(NBTTagCompound c, boolean w, String k, long v) {
        check(c, w);
        c.setLong(k, v);
    }
    public static void addLong(NBTTagCompound c, boolean w, String k, long v) {
        setLong(c, w, k, c.getLong(k) + v);
    }
    public static long getLong(NBTTagList l, boolean w, int i) {
        index(l, i, 4);
        return ((NBTTagLong) l.get(i)).getLong();
    }
    public static void setLong(NBTTagList l, boolean w, int i, long v) {
        check(l, w);
        index(l, i, 4);
        l.set(i, new NBTTagLong(v));
    }
    public static void addLong(NBTTagList l, boolean w, long v) {
        check(l, w);
        type(l, 4);
        l.appendTag(new NBTTagLong(v));
    }

    public static double getDouble(NBTTagCompound c, boolean w, String k) { return c.getDouble(k); }
    public static double getDouble(NBTTagCompound c, boolean w, String k, double fallback) {
        return c.hasKey(k, 99) ? c.getDouble(k) : fallback;
    }
    public static void setDouble(NBTTagCompound c, boolean w, String k, double v) {
        check(c, w);
        c.setDouble(k, v);
    }
    public static void addDouble(NBTTagCompound c, boolean w, String k, double v) {
        setDouble(c, w, k, c.getDouble(k) + v);
    }
    public static double getDouble(NBTTagList l, boolean w, int i) {
        index(l, i, 6);
        return ((NBTTagDouble) l.get(i)).getDouble();
    }
    public static void setDouble(NBTTagList l, boolean w, int i, double v) {
        check(l, w);
        index(l, i, 6);
        l.set(i, new NBTTagDouble(v));
    }
    public static void addDouble(NBTTagList l, boolean w, double v) {
        check(l, w);
        type(l, 6);
        l.appendTag(new NBTTagDouble(v));
    }

    public static float getFloat(NBTTagCompound c, boolean w, String k) { return c.getFloat(k); }
    public static float getFloat(NBTTagCompound c, boolean w, String k, float fallback) {
        return c.hasKey(k, 99) ? c.getFloat(k) : fallback;
    }
    public static void setFloat(NBTTagCompound c, boolean w, String k, float v) {
        check(c, w);
        c.setFloat(k, v);
    }
    public static void addFloat(NBTTagCompound c, boolean w, String k, float v) {
        setFloat(c, w, k, c.getFloat(k) + v);
    }
    public static float getFloat(NBTTagList l, boolean w, int i) {
        index(l, i, 5);
        return ((NBTTagFloat) l.get(i)).getFloat();
    }
    public static void setFloat(NBTTagList l, boolean w, int i, float v) {
        check(l, w);
        index(l, i, 5);
        l.set(i, new NBTTagFloat(v));
    }
    public static void addFloat(NBTTagList l, boolean w, float v) {
        check(l, w);
        type(l, 5);
        l.appendTag(new NBTTagFloat(v));
    }

    public static short getShort(NBTTagCompound c, boolean w, String k) { return c.getShort(k); }
    public static short getShort(NBTTagCompound c, boolean w, String k, short fallback) {
        return c.hasKey(k, 99) ? c.getShort(k) : fallback;
    }
    public static void setShort(NBTTagCompound c, boolean w, String k, short v) {
        check(c, w);
        c.setShort(k, v);
    }
    public static short getShort(NBTTagList l, boolean w, int i) {
        index(l, i, 2);
        return ((NBTTagShort) l.get(i)).getShort();
    }
    public static void setShort(NBTTagList l, boolean w, int i, short v) {
        check(l, w);
        index(l, i, 2);
        l.set(i, new NBTTagShort(v));
    }
    public static void addShort(NBTTagList l, boolean w, short v) {
        check(l, w);
        type(l, 2);
        l.appendTag(new NBTTagShort(v));
    }

    public static byte getByte(NBTTagCompound c, boolean w, String k) { return c.getByte(k); }
    public static byte getByte(NBTTagCompound c, boolean w, String k, byte fallback) {
        return c.hasKey(k, 99) ? c.getByte(k) : fallback;
    }
    public static void setByte(NBTTagCompound c, boolean w, String k, byte v) {
        check(c, w);
        c.setByte(k, v);
    }
    public static byte getByte(NBTTagList l, boolean w, int i) {
        index(l, i, 1);
        return ((NBTTagByte) l.get(i)).getByte();
    }
    public static void setByte(NBTTagList l, boolean w, int i, byte v) {
        check(l, w);
        index(l, i, 1);
        l.set(i, new NBTTagByte(v));
    }
    public static void addByte(NBTTagList l, boolean w, byte v) {
        check(l, w);
        type(l, 1);
        l.appendTag(new NBTTagByte(v));
    }

    public static String getString(NBTTagCompound c, boolean w, String k) { return c.getString(k); }
    public static String getString(NBTTagCompound c, boolean w, String k, String fallback) {
        return c.hasKey(k, 8) ? c.getString(k) : fallback;
    }
    public static void setString(NBTTagCompound c, boolean w, String k, String v) {
        check(c, w);
        c.setString(k, v);
    }
    public static String getString(NBTTagList l, boolean w, int i) {
        index(l, i, 8);
        return ((NBTTagString) l.get(i)).getString();
    }
    public static void setString(NBTTagList l, boolean w, int i, String v) {
        check(l, w);
        index(l, i, 8);
        l.set(i, new NBTTagString(v));
    }
    public static void addString(NBTTagList l, boolean w, String v) {
        check(l, w);
        type(l, 8);
        l.appendTag(new NBTTagString(v));
    }

    public static boolean getBoolean(NBTTagCompound c, boolean w, String k) { return c.getBoolean(k); }
    public static boolean getBoolean(NBTTagCompound c, boolean w, String k, boolean fallback) {
        return c.hasKey(k, 99) ? c.getBoolean(k) : fallback;
    }
    public static void setBoolean(NBTTagCompound c, boolean w, String k, boolean v) {
        check(c, w);
        c.setBoolean(k, v);
    }
}
