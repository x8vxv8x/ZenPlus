package com.smd.zenplus.zenscript.nbt;

import crafttweaker.annotations.ZenRegister;
import net.minecraft.nbt.*;
import stanhebben.zenscript.annotations.*;

@ZenRegister
@ZenClass("mods.zenplus.nbt.NBTList")
public final class NBTList {
    @ZenMethod
    public crafttweaker.api.data.IData toIData() {
        return NBTDataExport.snapshot(tag);
    }

    @ZenMethod
    public void replaceCompound(int index, NBTCompound value) {
        checkWrite();
        checkIndex(index);
        checkType(10);
        tag.set(index, value.tag.copy());
    }

    @ZenMethod
    public void insertCompound(int index, NBTCompound value) {
        checkWrite();
        if (index < 0 || index > size()) throw new IndexOutOfBoundsException(Integer.toString(index));
        checkType(10);
        NBTTagCompound inserted = value.tag.copy();
        tag.appendTag(inserted);
        for (int i = size() - 1; i > index; i--) tag.set(i, tag.get(i - 1));
        tag.set(index, inserted);
    }

    @ZenMethod
    public NBTCompound findInt(String key, int value) {
        int i = indexOfInt(key, value);
        return i < 0 ? null : getCompound(i);
    }

    @ZenMethod
    public int indexOfInt(String key, int value) {
        checkType(10);
        for (int i = 0; i < size(); i++) {
            NBTTagCompound child = tag.getCompoundTagAt(i);
            if (child.hasKey(key, 3) && child.getInteger(key) == value) return i;
        }
        return -1;
    }

    @ZenMethod
    public int indexOfString(String key, String value) {
        checkType(10);
        for (int i = 0; i < size(); i++) {
            NBTTagCompound child = tag.getCompoundTagAt(i);
            if (child.hasKey(key, 8) && value.equals(child.getString(key))) return i;
        }
        return -1;
    }

    final NBTTagList tag;
    final boolean writable;

    NBTList(NBTTagList tag, boolean writable) {
        this.tag = tag;
        this.writable = writable;
    }

    @ZenGetter("size") public int size() { return tag.tagCount(); }
    @ZenMethod public NBTList copy() { return new NBTList(tag.copy(), true); }

    private void checkIndex(int i) {
        if (i < 0 || i >= size()) throw new IndexOutOfBoundsException(Integer.toString(i));
    }

    private void checkWrite() {
        if (!writable) throw new IllegalStateException("Read-only list");
    }

    private void checkType(int id) {
        if (tag.getTagType() != 0 && tag.getTagType() != id)
            throw new IllegalArgumentException("Unexpected NBT list element type");
    }

    private void append(NBTBase value) {
        checkWrite();
        checkType(value.getId());
        tag.appendTag(value);
    }

    @ZenMethod
    public void removeAt(int index) {
        checkWrite();
        checkIndex(index);
        tag.removeTag(index);
    }

    @ZenMethod
    public void clear() {
        checkWrite();
        while (size() > 0) tag.removeTag(size() - 1);
    }

    @ZenMethod
    public NBTCompound getCompound(int index) {
        checkIndex(index);
        checkType(10);
        return new NBTCompound(tag.getCompoundTagAt(index), writable);
    }

    @ZenMethod
    public NBTCompound addCompound() {
        NBTTagCompound child = new NBTTagCompound();
        append(child);
        return NBTCompound.edit(child);
    }

    @ZenMethod public void addCopy(NBTCompound child) { append(child.tag.copy()); }

    @ZenMethod
    public NBTCompound findString(String key, String value) {
        return findString(key, value, 0);
    }

    @ZenMethod
    public NBTCompound findString(String key, String value, int start) {
        if (start < 0) throw new IndexOutOfBoundsException(Integer.toString(start));
        checkType(10);
        for (int i = start; i < size(); i++) {
            NBTTagCompound child = tag.getCompoundTagAt(i);
            if (child.hasKey(key, 8) && value.equals(child.getString(key)))
                return new NBTCompound(child, writable);
        }
        return null;
    }

    @ZenMethod public void addInt(int value) { append(new NBTTagInt(value)); }

    @ZenMethod
    public int getInt(int index) {
        checkIndex(index);
        checkType(3);
        return ((NBTTagInt) tag.get(index)).getInt();
    }

    @ZenMethod
    public void setInt(int index, int value) {
        checkWrite();
        checkIndex(index);
        checkType(3);
        tag.set(index, new NBTTagInt(value));
    }

    @ZenMethod public void addString(String value) { append(new NBTTagString(value)); }

    @ZenMethod
    public String getString(int index) {
        checkIndex(index);
        checkType(8);
        return ((NBTTagString) tag.get(index)).getString();
    }

    @ZenMethod
    public void setString(int index, String value) {
        checkWrite();
        checkIndex(index);
        checkType(8);
        tag.set(index, new NBTTagString(value));
    }

    @ZenMethod public void addLong(long value) { append(new NBTTagLong(value)); }

    @ZenMethod
    public long getLong(int index) {
        checkIndex(index);
        checkType(4);
        return ((NBTTagLong) tag.get(index)).getLong();
    }

    @ZenMethod
    public void setLong(int index, long value) {
        checkWrite();
        checkIndex(index);
        checkType(4);
        tag.set(index, new NBTTagLong(value));
    }

    @ZenMethod public void addDouble(double value) { append(new NBTTagDouble(value)); }

    @ZenMethod
    public double getDouble(int index) {
        checkIndex(index);
        checkType(6);
        return ((NBTTagDouble) tag.get(index)).getDouble();
    }

    @ZenMethod
    public void setDouble(int index, double value) {
        checkWrite();
        checkIndex(index);
        checkType(6);
        tag.set(index, new NBTTagDouble(value));
    }

    @ZenMethod public void addFloat(float value) { append(new NBTTagFloat(value)); }

    @ZenMethod
    public float getFloat(int index) {
        checkIndex(index);
        checkType(5);
        return ((NBTTagFloat) tag.get(index)).getFloat();
    }

    @ZenMethod
    public void setFloat(int index, float value) {
        checkWrite();
        checkIndex(index);
        checkType(5);
        tag.set(index, new NBTTagFloat(value));
    }

    @ZenMethod public void addByte(byte value) { append(new NBTTagByte(value)); }

    @ZenMethod
    public byte getByte(int index) {
        checkIndex(index);
        checkType(1);
        return ((NBTTagByte) tag.get(index)).getByte();
    }

    @ZenMethod
    public void setByte(int index, byte value) {
        checkWrite();
        checkIndex(index);
        checkType(1);
        tag.set(index, new NBTTagByte(value));
    }

    @ZenMethod public void addShort(short value) { append(new NBTTagShort(value)); }

    @ZenMethod
    public short getShort(int index) {
        checkIndex(index);
        checkType(2);
        return ((NBTTagShort) tag.get(index)).getShort();
    }

    @ZenMethod
    public void setShort(int index, short value) {
        checkWrite();
        checkIndex(index);
        checkType(2);
        tag.set(index, new NBTTagShort(value));
    }

    @ZenMethod public void mergeByInt(NBTList other, String key) { keyed(other, key, 3); }
    @ZenMethod public void mergeByString(NBTList other, String key) { keyed(other, key, 8); }
    private void keyed(NBTList other, String key, int type) {
        checkWrite();
        checkType(10);
        other.checkType(10);
        NBTMerge.keyed(tag, other.tag, key, type);
    }

    @ZenMethod public java.util.List<NBTCompound> compounds() {
        checkType(10);
        return new java.util.AbstractList<NBTCompound>() {
            @Override public int size() { return NBTList.this.size(); }
            @Override public NBTCompound get(int index) { return getCompound(index); }
        };
    }
}
