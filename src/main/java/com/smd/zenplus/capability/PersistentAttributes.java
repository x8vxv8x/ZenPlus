package com.smd.zenplus.capability;

import java.util.*;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

final class PersistentAttributes implements PlayerAbility {
    private final IdentityHashMap<AttributeModifier, IAttribute> managed = new IdentityHashMap<>(2);
    private AbstractAttributeMap owner;
    private NBTTagList pending;


    static AttributeModifier copy(AttributeModifier m) {
        return new AttributeModifier(m.getID(), m.getName(), m.getAmount(), m.getOperation()).setSaved(false);
    }

    private IAttributeInstance resolve(AbstractAttributeMap map, String name) {
        if (owner != map || pending != null) restore(map);
        return name == null ? null : map.getAttributeInstanceByName(name);
    }

    private AttributeModifier owned(IAttributeInstance a, UUID id) {
        if (a == null || id == null) return null;
        AttributeModifier m = a.getModifier(id);
        return m != null && managed.get(m) == a.getAttribute() ? m : null;
    }

    AttributeModifier find(AbstractAttributeMap map, String name, UUID id) {
        return owned(resolve(map, name), id);
    }

    List<AttributeModifier> values(AbstractAttributeMap map, String name) {
        IAttributeInstance a = resolve(map, name);
        List<AttributeModifier> result = new ArrayList<>();
        if (a != null) managed.forEach((m, attr) -> {
            if (attr == a.getAttribute() && a.getModifier(m.getID()) == m) result.add(m);
        });
        return result;
    }

    private void detach(IAttributeInstance a, AttributeModifier m) {
        a.removeModifier(m);
        managed.remove(m);
    }

    private void attach(IAttributeInstance a, AttributeModifier m) {
        a.applyModifier(m);
        managed.put(m, a.getAttribute());
    }

    private void update(IAttributeInstance a, AttributeModifier m, double amount) {
        if (m.getAmount() == amount && !m.isSaved()) return;
        if (a.getClass() == ModifiableAttributeInstance.class) {
            m.amount = amount;
            m.setSaved(false);
            ((ModifiableAttributeInstance) a).flagForUpdate();
        } else {
            detach(a, m);
            attach(a, new AttributeModifier(m.getID(), m.getName(), amount, m.getOperation()).setSaved(false));
        }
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
        if (old != null && managed.get(old) == a.getAttribute()
                && old.getOperation() == op && label.equals(old.getName())) {
            update(a, old, amount);
            return true;
        }
        if (old != null) detach(a, old);
        attach(a, new AttributeModifier(id, label, amount, op).setSaved(false));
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
        managed.entrySet().removeIf(entry -> {
            IAttributeInstance a = owner.getAttributeInstance(entry.getValue());
            AttributeModifier m = entry.getKey();
            if (a == null || a.getModifier(m.getID()) != m) return true;
            if (selected != null && selected != a) return false;
            a.removeModifier(m);
            return true;
        });
    }

    private void prune() {
        managed.entrySet().removeIf(e -> {
            IAttributeInstance a = owner.getAttributeInstance(e.getValue());
            return a == null || a.getModifier(e.getKey().getID()) != e.getKey();
        });
    }

    @Override public void restore(EntityPlayer player) {
        restore(player.getAttributeMap());
    }

    void transferTo(PersistentAttributes target, AbstractAttributeMap map) {
        prune();
        if (target != this) target.restore(map);
        Iterator<Map.Entry<AttributeModifier, IAttribute>> it = managed.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<AttributeModifier, IAttribute> e = it.next();
            AttributeModifier m = e.getKey();
            IAttributeInstance from = owner.getAttributeInstance(e.getValue());
            IAttributeInstance to = map.getAttributeInstance(e.getValue());
            if (to == null) {
                it.remove();
                continue;
            }
            AttributeModifier conflict = to.getModifier(m.getID());
            if (from != to) from.removeModifier(m);
            if (conflict != null && conflict != m) {
                to.removeModifier(conflict);
                if (target != this) target.managed.remove(conflict);
            }
            if (conflict != m) to.applyModifier(m);
            if (target != this) {
                target.managed.put(m, to.getAttribute());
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
            AttributeModifier m = SharedMonsterAttributes.readAttributeModifierFromNBT(tag);
            if (m != null) set(map, name, m.getName(), m.getAmount(), m.getOperation(), m.getID());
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
        managed.forEach((m, attr) -> {
            NBTTagCompound tag = SharedMonsterAttributes.writeAttributeModifierToNBT(m);
            tag.setString("Attribute", attr.getName().toLowerCase(Locale.ROOT));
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
