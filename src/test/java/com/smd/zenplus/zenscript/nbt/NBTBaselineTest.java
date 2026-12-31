package com.smd.zenplus.zenscript.nbt;

import com.smd.zenplus.compiler.CollectionCursor;
import java.util.*;
import net.minecraft.nbt.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NBTBaselineTest {
    static class Counted extends NBTTagCompound {
        static int copies;
        @Override public NBTTagCompound copy() {
            copies++;
            return super.copy();
        }
    }

    @Test void singleCopyAndOverlap() {
        Counted.copies = 0;
        Counted source = new Counted();
        source.setTag("child", new Counted());
        NBTCompound root = NBTCompound.create();
        root.merge(NBTCompound.read(source));
        assertEquals(1, Counted.copies);
        root.setInt("value", 4);
        NBTCompound child = root.getCompound("child");
        child.merge(root);
        assertEquals(4, child.getInt("value"));
        assertFalse(child.getCompound("child").has("value"));
        root.merge(child);
        root.merge(root);
        assertThrows(IllegalStateException.class, () -> NBTCompound.read(root.tag).merge(root));
    }

    @Test void scalarCursor() throws Exception {
        CollectionCursor c = new CollectionCursor(Arrays.asList(1,2), "sumOf", null);
        for (String name : Arrays.asList("output","table","seen","sorted","text")) {
            java.lang.reflect.Field field = CollectionCursor.class.getDeclaredField(name);
            field.setAccessible(true);
            assertNull(field.get(c), name);
        }
    }

}
