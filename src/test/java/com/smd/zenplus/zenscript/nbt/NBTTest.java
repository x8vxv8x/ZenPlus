package com.smd.zenplus.zenscript.nbt;

import net.minecraft.nbt.NBTTagCompound;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NBTTest {
    // Plain JUnit runs without the Mixin transformer.
    private static final class TestLongArray extends net.minecraft.nbt.NBTTagLongArray
            implements com.smd.zenplus.mixin.LongArrayAccess {
        private final long[] values;

        TestLongArray(long[] values) {
            super(values);
            this.values = values;
        }

        @Override public long[] zenplus$getLongs() { return values; }
    }

    @Test void defaultsAndArrays() {
        NBTCompound root = NBTCompound.create();
        root.setInt("zero", 0);
        assertEquals(0, root.getInt("zero", 42));
        assertEquals(42, root.getInt("unknown", 42));
        assertEquals("fallback", root.getString("zero", "fallback"));
        long[] values = {17};
        root.setLongArray("x", values);
        values[0] = 20;
        assertEquals(new net.minecraft.nbt.NBTTagLongArray(new long[]{17}), root.tag.getTag("x"));
        root.tag.setTag("x", new TestLongArray(new long[]{17}));
        root.getLongArray("x")[0] = 100;
        assertThrows(IllegalStateException.class, () -> NBTCompound.read(root.tag).setLongAt("x", 0, 1));
        assertEquals(17, root.getLongAt("x", 0));
        root.setByteArray("b", new byte[]{3});
        root.setIntArray("i", new int[]{4});
        root.getIntArray("i")[0] = 99;
        assertEquals(4, root.getIntAt("i", 0));
        assertThrows(IllegalStateException.class, () -> NBTCompound.read(root.tag).setIntAt("i", 0, 9));
        crafttweaker.api.data.IData snapshot = root.toIData();
        root.setLongAt("x", 0, 9);
        assertEquals(9, root.getLongAt("x", 0));
        root.setByteAt("b", 0, (byte) 9);
        assertEquals(17, snapshot.memberGet("x").asLongArray()[0]);
        assertEquals(3, snapshot.memberGet("b").asByteArray()[0]);
    }

    @Test void edits() {
        NBTList list = NBTCompound.create().getOrCreateList("list");
        list.addCompound().setInt("id", 1);
        NBTCompound entry = NBTCompound.create();
        entry.setString("key", "test");
        list.insertCompound(0, entry);
        assertEquals(1, list.indexOfInt("id", 1));
        assertEquals(0, list.indexOfString("key", "test"));
        entry.setInt("id", 3);
        assertNull(list.findInt("id", 3));
        list.replaceCompound(1, entry);
        assertEquals(3, list.toIData().asList().get(1).memberGet("id").asInt());
        assertThrows(IndexOutOfBoundsException.class, () -> list.insertCompound(3, entry));
    }

    @Test void modifiers() {
        NBTTagCompound raw = new NBTTagCompound();
        NBTCompound root = NBTCompound.edit(raw);
        NBTList mods = root.getOrCreateList("Modifiers");
        mods.addCompound();
        NBTCompound entry = mods.addCompound();
        entry.setString("identifier", "amphibious_armor");
        entry.setInt("oxygen", 3);
        NBTCompound snapshot = root.copy();
        mods.findString("identifier", "amphibious_armor", 1).addInt("oxygen", -1);
        assertEquals(2, raw.getTagList("Modifiers", 10).getCompoundTagAt(1).getInteger("oxygen"));
        assertEquals(3, snapshot.getList("Modifiers").getCompound(1).getInt("oxygen"));
        assertNull(mods.findString("identifier", ""));
        NBTList read = NBTCompound.read(raw).getList("Modifiers");
        assertThrows(IllegalStateException.class, () -> read.getCompound(1).remove("oxygen"));
        assertThrows(IllegalStateException.class, read::clear);
    }

    @Test void listTypes() {
        NBTList values = NBTCompound.create().getOrCreateList("values");
        values.addInt(5);
        assertThrows(IllegalArgumentException.class, () -> values.addString("x"));
        assertThrows(IndexOutOfBoundsException.class, () -> values.getInt(1));
        values.clear();
        values.addInt(9);
        assertEquals(9, values.getInt(0));
    }

    @Test void limits() {
        NBTCompound data = NBTCompound.create();
        data.setInt("mana", Integer.MAX_VALUE - 2);
        data.addIntClamped("mana", 2200, 0, Integer.MAX_VALUE - 1);
        assertEquals(Integer.MAX_VALUE - 1, data.getInt("mana"));
        assertThrows(IllegalArgumentException.class, () -> data.getOrCreateList("mana"));
        assertFalse(NBTCompound.read(null).has("mana"));
        assertThrows(IllegalStateException.class, () -> NBTCompound.read(null).setInt("mana", 1));
    }
}
