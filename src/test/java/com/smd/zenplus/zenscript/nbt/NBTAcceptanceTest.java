package com.smd.zenplus.zenscript.nbt;

import java.util.*;
import net.minecraft.nbt.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NBTAcceptanceTest {
    @Test void paths() {
        NBTCompound a = NBTCompound.create();
        a.setInt("a.b", 6);
        NBTCompound stats = a.getOrCreateCompound("stats");
        stats.setInt("x", 1);
        stats.setInt("y", 2);
        stats.setIntArray("z", new int[]{3});
        String[] paths = {"stats.x","stats.z","a\\.b","missing.x"};
        NBTCompound b = a.copyOnly(paths);
        assertEquals(6, b.getInt("a.b"));
        assertFalse(b.getCompound("stats").has("y"));
        assertFalse(b.has("missing"));
        b.getCompound("stats").setIntAt("z",0,9);
        assertEquals(3, stats.getIntAt("z",0));
        assertFalse(a.copyExcept(paths).getCompound("stats").has("x"));
        NBTCompound c = NBTCompound.create();
        c.mergeOnly(a, paths);
        c.mergeExcept(a, new String[]{"stats.x"});
        assertEquals(2, c.getCompound("stats").getInt("y"));
        assertEquals(1, c.getCompound("stats").getInt("x"));
        assertThrows(IllegalArgumentException.class, () -> a.copyOnly(new String[]{"a..b"}));
    }

    @Test void rules() {
        NBTCompound a = NBTCompound.create(), b = NBTCompound.create();
        a.setInt("old", 1);
        a.setInt("keep", 1);
        b.setInt("keep", 2);
        a.setIntArray("a", new int[]{1});
        b.setIntArray("a", new int[]{2});
        a.getOrCreateList("l").addCompound().setInt("x",1);
        b.getOrCreateList("l").addCompound().setInt("y",2);
        Map<String,String> rules = new LinkedHashMap<>();
        rules.put("a","append");
        rules.put("old","remove");
        rules.put("keep","keep");
        rules.put("l","index");
        a.deepMerge(b, rules);
        assertFalse(a.has("old"));
        assertEquals(1,a.getInt("keep"));
        assertArrayEquals(new int[]{1,2},a.getIntArray("a"));
        assertEquals(1,a.getList("l").getCompound(0).getInt("x"));
        assertEquals(2,a.getList("l").getCompound(0).getInt("y"));
        NBTTagCompound snapshot = a.tag.copy();
        rules.put("keep","append");
        assertThrows(IllegalArgumentException.class, () -> a.deepMerge(b,rules));
        assertEquals(snapshot,a.tag);
    }

    @Test void keyed() {
        for (int size : new int[]{4,32,128,1024}) {
            NBTCompound root = NBTCompound.create();
            NBTList a = root.getOrCreateList("a"), b = root.getOrCreateList("b");
            for (int i=0;i<size;i++) {
                NBTCompound entry = a.addCompound();
                entry.setInt("id",i);
                entry.setInt("v",7);
                b.addCompound().setInt("id",i+1);
            }
            b.getCompound(0).setInt("x",2);
            a.mergeByInt(b,"id");
            assertEquals(size+1,a.size());
            assertEquals(7,a.getCompound(1).getInt("v"));
            assertEquals(2,a.getCompound(1).getInt("x"));
            b.getCompound(size-1).setInt("id",1);
            assertEquals(size,a.getCompound(size).getInt("id"));
            NBTTagList before = a.tag.copy();
            assertThrows(IllegalArgumentException.class, () -> a.mergeByInt(b,"id"));
            assertEquals(before,a.tag);
            assertThrows(IllegalArgumentException.class, () -> a.mergeByString(b,"id"));
            assertThrows(IllegalStateException.class, () -> NBTCompound.read(root.tag)
                    .getList("a").compounds().get(0).setInt("x",4));
        }
    }

    @Test void stringKeysAndArrays() {
        NBTCompound root = NBTCompound.create(), patch = NBTCompound.create();
        NBTList a = root.getOrCreateList("mods"), b = patch.getOrCreateList("mods");
        a.addCompound().setString("identifier","a");
        b.addCompound().setString("identifier","a");
        b.addCompound().setString("identifier","b");
        b.getCompound(0).setInt("level",3);
        a.mergeByString(b, "identifier");
        assertEquals(2,a.size());
        assertEquals(3,a.getCompound(0).getInt("level"));
        b.getCompound(0).setInt("level",4);
        assertEquals(3,a.getCompound(0).getInt("level"));
        root.setByteArray("data", new byte[]{1});
        patch.setByteArray("data", new byte[]{2});
        root.deepMerge(patch, Collections.singletonMap("data","append"));
        assertArrayEquals(new byte[]{1,2},root.getByteArray("data"));
        root.deepMerge(patch, Collections.singletonMap("mods","append"));
        assertEquals(4,root.getList("mods").size());
        assertThrows(IllegalStateException.class, () -> NBTCompound.read(root.tag).mergeOnly(patch,new String[]{"mods"}));
        assertThrows(IllegalStateException.class, () -> NBTAccess.setInt(root.tag,false,"level",4));
        assertThrows(IndexOutOfBoundsException.class, () -> NBTAccess.getCompound(a.tag,true,-1));
    }
}
