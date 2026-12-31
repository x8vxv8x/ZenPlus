package com.smd.zenplus.capability;

import net.minecraft.entity.ai.attributes.*;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.MathHelper;
import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

public class PersistentAttributesTest {
    @Test
    public void textSet() {
        AttributeMap map = new AttributeMap();
        PersistentAttributes data = new PersistentAttributes();
        UUID id = UUID.randomUUID();
        String text = id.toString();
        assertFalse(data.set(map, "test.hp", "hp", 1, 0, text));
        map.registerAttribute(new RangedAttribute(null, "test.hp", 10, 0, 100));
        assertTrue(data.set(map, "test.hp", "hp", 1, 0, text));
        AttributeModifier first = data.find(map, "test.hp", id);
        assertTrue(data.set(map, "test.hp", "hp", 2, 0, new String(text)));
        assertNotSame(first, data.find(map, "test.hp", id));
        assertEquals(2, data.find(map, "test.hp", id).getAmount(), 0);
        assertFalse(data.set(map, "test.hp", "hp", 3, 0, "bad"));
    }

    @Test
    public void canonicalUuidOnly() {
        AttributeMap map = new AttributeMap();
        String name = "test.health";
        map.registerAttribute(new RangedAttribute(null, name, 20, 0, 100));
        PersistentAttributes data = new PersistentAttributes();
        UUID id = UUID.fromString("00000000-0000-0000-0000-0000000000ab");
        assertTrue(data.set(map, name, "bonus", 1, 0, id));
        assertFalse(data.set(map, name, "bonus", 2, 3, id));
        for (String bad : new String[]{id.toString().toUpperCase(java.util.Locale.ROOT), "0-0-0-0-ab", id + " ", null}) {
            assertNull(com.smd.zenplus.compiler.UuidInitializer.parse(bad));
        }
        assertFalse(data.remove(map, name, null));
        assertEquals(1, data.find(map, name, id).getAmount(), 0);
        assertTrue(data.remove(map, name, id));
    }

    @Test
    public void dynamicAmount() {
        String name = "generic.maxHealth";
        UUID id = UUID.randomUUID();
        AttributeMap map = new AttributeMap();
        IAttributeInstance a = map.registerAttribute(new RangedAttribute(null, name, 20, 0, 100).setShouldWatch(true));
        PersistentAttributes data = new PersistentAttributes();
        assertTrue(data.set(map, name, "bonus", 1, 0, id));
        AttributeModifier first = a.getModifier(id);
        assertEquals(21, a.getAttributeValue(), 0);
        map.getDirtyInstances().clear();
        assertTrue(data.set(map, name, "bonus", 1, 0, id));
        assertTrue(map.getDirtyInstances().isEmpty());
        assertTrue(data.set(map, name, "bonus", 2, 0, id));
        assertTrue(map.getDirtyInstances().contains(a));
        assertNotSame(first, a.getModifier(id));
        assertEquals(22, a.getAttributeValue(), 0);
        assertTrue(data.set(map, name, "bonus", 3, 0, id));
        assertNotSame(first, a.getModifier(id));
        assertFalse(data.set(map, name, "bonus", Double.NaN, 0, id));
        assertEquals(23, a.getAttributeValue(), 0);
        PersistentAttributes restored = new PersistentAttributes();
        restored.deserializeNBT(data.serializeNBT());
        NBTTagList vanilla = SharedMonsterAttributes.writeBaseAttributeMapToNBT(map);
        a.removeModifier(id);
        SharedMonsterAttributes.setAttributeModifiers(map, vanilla);
        restored.restore(map);
        assertEquals(23, a.getAttributeValue(), 0);
        a.removeModifier(id);
        restored.restore(map);
        assertNull(a.getModifier(id));
        assertTrue(restored.set(map, name, "bonus", 3, 0, id));
        assertEquals(23, a.getAttributeValue(), 0);
        AttributeModifier previous = a.getModifier(id);
        assertTrue(restored.set(map, name, "other", 0.5, 1, id));
        assertNotSame(previous, a.getModifier(id));
        assertEquals(30, a.getAttributeValue(), 0);
    }

    @Test
    public void ownershipTransfer() {
        AttributeMap before = new AttributeMap(), after = new AttributeMap();
        IAttribute key = new RangedAttribute(null, "test.hp", 10, 0, 100);
        IAttributeInstance a = before.registerAttribute(key), b = after.registerAttribute(key);
        PersistentAttributes old = new PersistentAttributes(), next = new PersistentAttributes();
        UUID id = UUID.randomUUID();
        assertTrue(old.set(before, "test.hp", "bonus", 2, 0, id));
        AttributeModifier m = a.getModifier(id);
        old.transferTo(next, after);
        assertNull(a.getModifier(id));
        assertSame(m, next.find(after, "test.hp", id));
        next.restore(after);
        assertSame(m, b.getModifier(id));
        b.removeModifier(id);
        AttributeModifier external = PersistentAttributes.copy(m);
        b.applyModifier(external);
        assertFalse(next.remove(after, "test.hp", id));
        assertEquals(0, next.serializeNBT().getTagList("Modifiers", 10).tagCount());
        next.clearAll(after);
        assertSame(external, b.getModifier(id));
    }

    @Test
    public void roundTripAndRestore() {
        String name = "test.health";
        UUID id = UUID.randomUUID();
        AttributeModifier input = new AttributeModifier(id, "bonus", 2, 0);
        AttributeMap map = new AttributeMap();
        IAttributeInstance attr = map.registerAttribute(new RangedAttribute(null, name, 10, 0, 100));
        PersistentAttributes data = new PersistentAttributes();
        assertTrue(data.add(map, name, input));
        assertTrue(input.isSaved());
        AttributeModifier first = attr.getModifier(id);
        assertTrue(first.isSaved());
        assertFalse(data.add(map, name, input));
        assertTrue(data.set(map, name, "bonus", 2, 0, id));
        assertSame(first, attr.getModifier(id));
        assertTrue(data.set(map, name, "bonus", 4, 0, id));
        assertEquals(14, attr.getAttributeValue(), 0);

        PersistentAttributes clone = new PersistentAttributes();
        clone.deserializeNBT(data.serializeNBT());
        NBTTagList vanilla = SharedMonsterAttributes.writeBaseAttributeMapToNBT(map);
        data.clearAll(map);
        assertNull(attr.getModifier(id));
        SharedMonsterAttributes.setAttributeModifiers(map, vanilla);
        clone.restore(map);
        clone.restore(map);
        assertEquals(14, attr.getAttributeValue(), 0);
        AttributeModifier other = new AttributeModifier(UUID.randomUUID(), "other", 1, 0);
        attr.applyModifier(other);
        clone.clear(map, name);
        clone.restore(map);
        assertEquals(11, attr.getAttributeValue(), 0);
    }

    @Test
    public void savedHealthBeforeOwnershipBinding() {
        String name = "generic.maxHealth";
        UUID id = UUID.randomUUID();
        IAttribute key = new RangedAttribute(null, name, 20, 0, 1024);
        AttributeMap base = new AttributeMap();
        base.registerAttribute(key);
        PersistentAttributes initial = new PersistentAttributes();
        assertTrue(initial.set(base, name, "bonus", 25, 0, id));
        NBTTagCompound cap = initial.serializeNBT();
        NBTTagList vanilla = SharedMonsterAttributes.writeBaseAttributeMapToNBT(base);
        for (int load = 0; load < 3; load++) {
            AttributeMap map = new AttributeMap();
            IAttributeInstance a = map.registerAttribute(key);
            PersistentAttributes data = new PersistentAttributes();
            data.deserializeNBT(cap);
            assertNull(a.getModifier(id));
            SharedMonsterAttributes.setAttributeModifiers(map, vanilla);
            assertEquals(45F, MathHelper.clamp(45F, 0F, (float) a.getAttributeValue()));
            AttributeModifier m = a.getModifier(id);
            assertTrue(m.isSaved());
            data.restore(map);
            assertSame(m, data.find(map, name, id));
            assertEquals(1, a.getModifiers().size());
            cap = data.serializeNBT();
            assertFalse(cap.getTagList("Modifiers", 10).getCompoundTagAt(0).hasKey("Amount"));
            vanilla = SharedMonsterAttributes.writeBaseAttributeMapToNBT(map);
        }
    }

    @Test
    public void sharedModifierAndExternalRemoval() throws Exception {
        AttributeMap map = new AttributeMap();
        IAttributeInstance a = map.registerAttribute(new RangedAttribute(null, "a", 10, 0, 100));
        IAttributeInstance b = map.registerAttribute(new RangedAttribute(null, "b", 10, 0, 100));
        UUID id = UUID.randomUUID();
        PersistentAttributes data = new PersistentAttributes();
        data.set(map, "a", "bonus", 1, 0, id);
        b.applyModifier(a.getModifier(id));
        assertEquals(11, b.getAttributeValue());
        data.set(map, "a", "bonus", 2, 0, id);
        assertEquals(1, b.getModifier(id).getAmount());
        assertEquals(11, b.getAttributeValue());
        assertEquals(12, a.getAttributeValue());
        for (int i = 0; i < 1000; i++) {
            a.removeModifier(id);
            assertTrue(data.set(map, "a", "bonus", 2, 0, id));
        }
        java.lang.reflect.Field field = PersistentAttributes.class.getDeclaredField("managed");
        field.setAccessible(true);
        assertEquals(1, ((com.google.common.collect.Table<?, ?, ?>) field.get(data)).size());
        assertTrue(data.set(map, "b", "bonus", 4, 0, id));
        data.clear(map, "a");
        assertSame(b.getModifier(id), data.find(map, "b", id));
        assertEquals(14, b.getAttributeValue());
    }
}
