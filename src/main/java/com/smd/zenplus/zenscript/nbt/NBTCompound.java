package com.smd.zenplus.zenscript.nbt;

import crafttweaker.annotations.ZenRegister;
import net.minecraft.nbt.*;
import stanhebben.zenscript.annotations.*;

@ZenRegister
@ZenClass("mods.zenplus.nbt.NBTCompound")
public final class NBTCompound {
    @ZenMethod
    public crafttweaker.api.data.IData toIData() {
        return NBTDataExport.snapshot(tag);
    }

    @ZenMethod
    public int getInt(String key, int fallback) {
        return tag.hasKey(key, 99) ? getInt(key) : fallback;
    }

    @ZenMethod
    public long getLong(String key, long fallback) {
        return tag.hasKey(key, 99) ? getLong(key) : fallback;
    }

    @ZenMethod
    public double getDouble(String key, double fallback) {
        return tag.hasKey(key, 99) ? getDouble(key) : fallback;
    }

    @ZenMethod
    public float getFloat(String key, float fallback) {
        return tag.hasKey(key, 99) ? getFloat(key) : fallback;
    }

    @ZenMethod
    public byte getByte(String key, byte fallback) {
        return tag.hasKey(key, 99) ? getByte(key) : fallback;
    }

    @ZenMethod
    public short getShort(String key, short fallback) {
        return tag.hasKey(key, 99) ? getShort(key) : fallback;
    }

    @ZenMethod
    public boolean getBoolean(String key, boolean fallback) {
        return tag.hasKey(key, 99) ? getBoolean(key) : fallback;
    }

    @ZenMethod
    public String getString(String key, String fallback) {
        return tag.hasKey(key, 8) ? getString(key) : fallback;
    }

    private byte[] byteArray(String key) {
        if (!tag.hasKey(key, 7)) throw new IllegalArgumentException("Expected byte array at " + key);
        return tag.getByteArray(key);
    }

    @ZenMethod public byte[] getByteArray(String key) { return byteArray(key).clone(); }
    @ZenMethod public byte getByteAt(String key, int index) { return byteArray(key)[index]; }

    @ZenMethod
    public void setByteArray(String key, byte[] values) {
        write().setTag(key, new NBTTagByteArray(values.clone()));
    }

    @ZenMethod
    public void setByteAt(String key, int index, byte value) {
        write();
        byteArray(key)[index] = value;
    }

    private int[] intArray(String key) {
        if (!tag.hasKey(key, 11)) throw new IllegalArgumentException("Expected int array at " + key);
        return tag.getIntArray(key);
    }

    @ZenMethod public int[] getIntArray(String key) { return intArray(key).clone(); }
    @ZenMethod public int getIntAt(String key, int index) { return intArray(key)[index]; }

    @ZenMethod
    public void setIntArray(String key, int[] values) {
        write().setTag(key, new NBTTagIntArray(values.clone()));
    }

    @ZenMethod
    public void setIntAt(String key, int index, int value) {
        write();
        intArray(key)[index] = value;
    }

    private long[] longArray(String key) {
        if (!tag.hasKey(key, 12)) throw new IllegalArgumentException("Expected long array at " + key);
        return NBTArrays.longs((NBTTagLongArray) tag.getTag(key));
    }

    @ZenMethod public long[] getLongArray(String key) { return longArray(key).clone(); }
    @ZenMethod public long getLongAt(String key, int index) { return longArray(key)[index]; }

    @ZenMethod
    public void setLongArray(String key, long[] values) {
        write().setTag(key, new NBTTagLongArray(values.clone()));
    }

    @ZenMethod
    public void setLongAt(String key, int index, long value) {
        write();
        longArray(key)[index] = value;
    }
    final NBTTagCompound tag;
    final boolean writable;
    private static final NBTCompound EMPTY = new NBTCompound(new NBTTagCompound(), false);

    NBTCompound(NBTTagCompound tag, boolean writable) {
        this.tag = tag;
        this.writable = writable;
    }

    public static NBTCompound read(NBTTagCompound tag) {
        return tag == null ? EMPTY : new NBTCompound(tag, false);
    }

    public static NBTCompound edit(NBTTagCompound tag) {
        return new NBTCompound(java.util.Objects.requireNonNull(tag), true);
    }

    NBTTagCompound write() {
        if (!writable) throw new IllegalStateException("Read-only compound");
        return tag;
    }

    @ZenMethod public static NBTCompound create() { return edit(new NBTTagCompound()); }
    @ZenMethod public NBTCompound copy() { return edit(tag.copy()); }
    @ZenMethod public boolean has(String key) { return tag.hasKey(key); }
    @ZenMethod public boolean hasKey(String key) { return tag.hasKey(key); }
    @ZenMethod public int typeOf(String key) { return tag.getTagId(key); }
    @ZenMethod public void remove(String key) { write().removeTag(key); }
    @ZenMethod public void merge(NBTCompound other) { NBTMerge.merge(write(), other.tag); }

    @ZenMethod public int getInt(String key) { return tag.getInteger(key); }
    @ZenMethod public void setInt(String key, int value) { write().setInteger(key, value); }
    @ZenMethod public long getLong(String key) { return tag.getLong(key); }
    @ZenMethod public void setLong(String key, long value) { write().setLong(key, value); }
    @ZenMethod public double getDouble(String key) { return tag.getDouble(key); }
    @ZenMethod public void setDouble(String key, double value) { write().setDouble(key, value); }
    @ZenMethod public float getFloat(String key) { return tag.getFloat(key); }
    @ZenMethod public void setFloat(String key, float value) { write().setFloat(key, value); }
    @ZenMethod public byte getByte(String key) { return tag.getByte(key); }
    @ZenMethod public void setByte(String key, byte value) { write().setByte(key, value); }
    @ZenMethod public short getShort(String key) { return tag.getShort(key); }
    @ZenMethod public void setShort(String key, short value) { write().setShort(key, value); }
    @ZenMethod public boolean getBoolean(String key) { return tag.getBoolean(key); }
    @ZenMethod public void setBoolean(String key, boolean value) { write().setBoolean(key, value); }
    @ZenMethod public String getString(String key) { return tag.getString(key); }
    @ZenMethod public void setString(String key, String value) { write().setString(key, value); }

    @ZenMethod
    public void addInt(String key, int amount) {
        setInt(key, getInt(key) + amount);
    }

    @ZenMethod
    public void addLong(String key, long amount) {
        setLong(key, getLong(key) + amount);
    }

    @ZenMethod
    public void addDouble(String key, double amount) {
        setDouble(key, getDouble(key) + amount);
    }

    @ZenMethod
    public void addFloat(String key, float amount) {
        setFloat(key, getFloat(key) + amount);
    }

    @ZenMethod
    public void addIntClamped(String key, int amount, int min, int max) {
        if (min > max) throw new IllegalArgumentException("Inverted bounds");
        setInt(key, (int) Math.max(min, Math.min(max, (long) getInt(key) + amount)));
    }

    @ZenMethod
    public NBTCompound getCompound(String key) {
        NBTBase child = tag.getTag(key);
        return child instanceof NBTTagCompound ? new NBTCompound((NBTTagCompound) child, writable) : null;
    }

    @ZenMethod
    public NBTCompound getOrCreateCompound(String key) {
        if (!write().hasKey(key)) tag.setTag(key, new NBTTagCompound());
        NBTCompound child = getCompound(key);
        if (child == null) throw new IllegalArgumentException("Expected Compound at " + key);
        return child;
    }

    @ZenMethod
    public void setCompound(String key, NBTCompound value) {
        write().setTag(key, value.tag.copy());
    }

    @ZenMethod
    public NBTList getList(String key) {
        NBTBase child = tag.getTag(key);
        return child instanceof NBTTagList ? new NBTList((NBTTagList) child, writable) : null;
    }

    @ZenMethod
    public NBTList getOrCreateList(String key) {
        if (!write().hasKey(key)) tag.setTag(key, new NBTTagList());
        NBTList child = getList(key);
        if (child == null) throw new IllegalArgumentException("Expected List at " + key);
        return child;
    }

    @ZenMethod
    public void setList(String key, NBTList value) {
        write().setTag(key, value.tag.copy());
    }

    @ZenMethod public java.util.Map<String,Integer> ints() {
        java.util.Map<String,Integer> result = new java.util.LinkedHashMap<>();
        for (String key : tag.getKeySet()) if (tag.hasKey(key, 3)) result.put(key, tag.getInteger(key));
        return result;
    }

    public NBTCompound copyPlan(NBTPlan plan) { return plan.apply(create(), this); }
    public void mergePlan(NBTCompound source, NBTPlan plan) { plan.apply(this, source); }

    @ZenMethod public NBTCompound copyOnly(String[] paths) { return selected(paths, false); }
    @ZenMethod public NBTCompound copyExcept(String[] paths) { return selected(paths, true); }
    private NBTCompound selected(String[] paths, boolean except) {
        NBTCompound result = create();
        NBTMerge.apply(result.tag, tag, NBTMerge.select(paths), !except, except);
        return result;
    }

    @ZenMethod public void mergeOnly(NBTCompound other, String[] paths) {
        NBTMerge.apply(write(), other.tag, NBTMerge.select(paths), true, false);
    }
    @ZenMethod public void mergeExcept(NBTCompound other, String[] paths) {
        NBTMerge.apply(write(), other.tag, NBTMerge.select(paths), false, true);
    }
    @ZenMethod public void deepMerge(NBTCompound other) { merge(other); }
    @ZenMethod public void deepMerge(NBTCompound other, java.util.Map<String,String> rules) {
        NBTMerge.apply(write(), other.tag, NBTMerge.rules(rules), false, false);
    }
}
