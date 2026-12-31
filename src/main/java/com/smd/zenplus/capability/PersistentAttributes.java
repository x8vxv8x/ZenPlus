package com.smd.zenplus.capability;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import java.util.*;
import net.minecraft.entity.ai.attributes.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

final class PersistentAttributes implements PlayerAbility {
    private final Table<IAttribute, UUID, AttributeModifier> managed = HashBasedTable.create();
    private AbstractAttributeMap owner;
    private NBTTagList pending;

    static AttributeModifier copy(AttributeModifier m) {
        return new AttributeModifier(m.getID(), m.getName(), m.getAmount(), m.getOperation()).setSaved(m.isSaved());
    }

    private IAttributeInstance resolve(AbstractAttributeMap map, String name) {
        if (owner != map || pending != null) restore(map);
        return name == null ? null : map.getAttributeInstanceByName(name);
    }

    private AttributeModifier owned(IAttributeInstance a, UUID id) {
        if (a == null || id == null) return null;
        AttributeModifier m = a.getModifier(id);
        return m != null && managed.get(a.getAttribute(), id) == m ? m : null;
    }

    AttributeModifier find(AbstractAttributeMap map, String name, UUID id) {
        return owned(resolve(map, name), id);
    }

    List<AttributeModifier> values(AbstractAttributeMap map, String name) {
        IAttributeInstance a = resolve(map, name);
        List<AttributeModifier> result = new ArrayList<>();
        if (a != null) managed.row(a.getAttribute()).forEach((id, m) -> {
            if (a.getModifier(id) == m) result.add(m);
        });
        return result;
    }

    private void detach(IAttributeInstance a, AttributeModifier m) {
        a.removeModifier(m);
        managed.remove(a.getAttribute(), m.getID());
    }

    private void attach(IAttributeInstance a, AttributeModifier m) {
        a.applyModifier(m);
        managed.put(a.getAttribute(), m.getID(), m);
    }

    boolean set(AbstractAttributeMap map, String name, String label, double amount, int op, String text) {
        return set(map, name, label, amount, op, com.smd.zenplus.compiler.UuidInitializer.parse(text));
    }

    boolean set(AbstractAttributeMap map, String name, String label, double amount, int op, UUID id) {
        return write(resolve(map, name), label, amount, op, id, true);
    }

    boolean add(AbstractAttributeMap map, String name, AttributeModifier m) {
        return m != null && write(resolve(map, name), m.getName(), m.getAmount(), m.getOperation(), m.getID(), false);
    }

    boolean nativeSet(AbstractAttributeMap map, IAttribute key, String name, String label, double amount, int op, UUID id) {
        if (owner != map || pending != null) restore(map);
        IAttributeInstance a = key == null ? null : map.getAttributeInstance(key);
        return write(a == null ? resolve(map, name) : a, label, amount, op, id, true);
    }

    private boolean write(IAttributeInstance a, String label, double amount, int op, UUID id,
                          boolean replace) {
        if (id == null || label == null || label.isEmpty() || op < 0 || op > 2 || !Double.isFinite(amount)) return false;
        if (a == null) return false;
        AttributeModifier old = a.getModifier(id);
        if (old != null && !replace) return false;
        if (old != null && managed.get(a.getAttribute(), id) == old
                && old.getOperation() == op && label.equals(old.getName()) && old.getAmount() == amount) {
            old.setSaved(true);
            return true;
        }
        // CrT can apply the same object to another instance with an independent value cache.
        if (old != null) detach(a, old);
        attach(a, new AttributeModifier(id, label, amount, op).setSaved(true));
        return true;
    }

    boolean remove(AbstractAttributeMap map, String name, UUID id) {
        IAttributeInstance a = resolve(map, name);
        AttributeModifier m = owned(a, id);
        if (m == null) return false;
        detach(a, m);
        return true;
    }

    void clear(AbstractAttributeMap map, String name) {
        IAttributeInstance a = resolve(map, name);
        if (a != null) clearMatching(a);
    }

    void clearAll(AbstractAttributeMap map) {
        if (owner != map || pending != null) restore(map);
        clearMatching(null);
    }

    private void clearMatching(IAttributeInstance selected) {
        managed.cellSet().removeIf(cell -> {
            IAttributeInstance a = owner.getAttributeInstance(cell.getRowKey());
            if (a == null || a.getModifier(cell.getColumnKey()) != cell.getValue()) return true;
            if (selected != null && selected != a) return false;
            a.removeModifier(cell.getValue());
            return true;
        });
    }

    private void prune() {
        managed.cellSet().removeIf(cell -> {
            IAttributeInstance a = owner.getAttributeInstance(cell.getRowKey());
            return a == null || a.getModifier(cell.getColumnKey()) != cell.getValue();
        });
    }

    @Override public void restore(EntityPlayer player) {
        restore(player.getAttributeMap());
    }

    void transferTo(PersistentAttributes target, AbstractAttributeMap map) {
        prune();
        if (target != this) target.restore(map);
        Iterator<Table.Cell<IAttribute, UUID, AttributeModifier>> it = managed.cellSet().iterator();
        while (it.hasNext()) {
            Table.Cell<IAttribute, UUID, AttributeModifier> cell = it.next();
            AttributeModifier m = cell.getValue();
            IAttributeInstance from = owner.getAttributeInstance(cell.getRowKey());
            IAttributeInstance to = map.getAttributeInstance(cell.getRowKey());
            if (to == null) {
                it.remove();
                continue;
            }
            AttributeModifier conflict = to.getModifier(m.getID());
            if (from != to) from.removeModifier(m);
            if (conflict != null && conflict != m) {
                to.removeModifier(conflict);
            }
            if (conflict != m) to.applyModifier(m);
            if (target != this) {
                target.managed.put(to.getAttribute(), m.getID(), m);
                it.remove();
            }
        }
    }

    void restore(AbstractAttributeMap map) {
        if (owner != map) {
            if (owner != null) transferTo(this, map);
            owner = map;
        } else prune();
        if (pending == null) return;
        NBTTagList list = pending;
        pending = null;
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound tag = list.getCompoundTagAt(i);
            String name = tag.getString("Attribute");
            if (name.isEmpty() || !tag.hasUniqueId("UUID")) continue;
            IAttributeInstance a = map.getAttributeInstanceByName(name);
            AttributeModifier current = a == null ? null : a.getModifier(tag.getUniqueId("UUID"));
            if (current != null && current.isSaved()) managed.put(a.getAttribute(), current.getID(), current);
        }
    }

    @Override public NBTTagCompound serializeNBT() {
        NBTTagCompound data = new NBTTagCompound();
        if (pending != null) {
            data.setTag("Modifiers", pending.copy());
            return data;
        }
        prune();
        NBTTagList list = new NBTTagList();
        managed.cellSet().forEach(cell -> {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setUniqueId("UUID", cell.getColumnKey());
            tag.setString("Attribute", cell.getRowKey().getName());
            list.appendTag(tag);
        });
        data.setTag("Modifiers", list);
        return data;
    }

    @Override public void deserializeNBT(NBTTagCompound data) {
        pending = null;
        if (owner != null) clearAll(owner);
        pending = data.getTagList("Modifiers", 10).copy();
    }
}
