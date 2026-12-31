package com.smd.zenplus.capability;

import java.util.*;
import crafttweaker.api.entity.attribute.IEntityAttributeInstance;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import crafttweaker.mc1120.entity.attribute.MCEntityAttributeModifier;
import net.minecraft.entity.ai.attributes.*;
import org.junit.jupiter.api.Test;

public class TickComparisonTest {
    static final String NAME = "generic.maxHealth";
    static final String ID = "c4737c85-1220-4ac4-8530-e170e8b4902e";
    static final UUID KEY = UUID.fromString(ID);
    static final int N = 20000;
    enum Mode { CRT, CRT_CHECK, SET, BOUND, TEXT, CRT_EVENT, EVENT }
    static final IAttribute ATTR = new RangedAttribute(null, NAME, 20, 0, 1024).setShouldWatch(true);
    static final com.sun.management.ThreadMXBean BEAN =
            (com.sun.management.ThreadMXBean) java.lang.management.ManagementFactory.getThreadMXBean();

    static AttributeModifier create(int v) {
        return new AttributeModifier(UUID.fromString(ID), "bonus", v, 0).setSaved(true);
    }

    // Forge normally remaps these calls on game startup. JUnit runs without LaunchWrapper.
    private static IEntityAttributeInstance crtInstance(IAttributeInstance health) {
        String name = "crafttweaker.mc1120.entity.attribute.MCEntityAttributeInstance";
        try (java.io.InputStream source = TickComparisonTest.class.getResourceAsStream(
                "/" + name.replace('.', '/') + ".class")) {
            ClassWriter writer = new ClassWriter(0);
            new ClassReader(source).accept(new ClassRemapper(writer, new Remapper() {
                @Override public String mapMethodName(String owner, String method, String desc) {
                    if (owner.equals(Type.getInternalName(IAttributeInstance.class))) {
                        switch (method) {
                            case "func_111127_a": return "getModifier";
                            case "func_188479_b": return "removeModifier";
                            case "func_111121_a": return "applyModifier";
                        }
                    }
                    return method;
                }
            }), 0);
            byte[] bytes = writer.toByteArray();
            Class<?> type = new ClassLoader(TickComparisonTest.class.getClassLoader()) {
                Class<?> load() { return defineClass(name, bytes, 0, bytes.length); }
            }.load();
            return (IEntityAttributeInstance) type.getConstructor(IAttributeInstance.class).newInstance(health);
        } catch (ReflectiveOperationException | java.io.IOException e) {
            throw new AssertionError(e);
        }
    }

    static class Player {
        final AttributeMap map = new AttributeMap();
        final IAttributeInstance health = map.registerAttribute(ATTR);
        final PersistentAttributes data = new PersistentAttributes();
        final IEntityAttributeInstance crt;
        final Mode mode;
        Player(Mode mode) {
            this.mode = mode;
            crt = mode.name().startsWith("CRT") ? crtInstance(health) : null;
        }

        void tick(int v) {
            if (crt != null) {
                crafttweaker.api.entity.attribute.IEntityAttributeModifier old = crt.getModifier(ID);
                if (old != null) {
                    // Only amount varies in these traces. Avoid an extra SRG mapping for getAmount.
                    if (mode == Mode.CRT_CHECK && v != 0 &&
                            ((AttributeModifier) old.getInternal()).getAmount() == v) return;
                    crt.removeModifier(ID);
                }
                if (v != 0) crt.applyModifier(new MCEntityAttributeModifier(create(v)));
            } else if (v == 0) data.remove(map, NAME, KEY);
            else if (mode == Mode.TEXT) data.set(map, NAME, "bonus", v, 0, ID);
            else if (mode == Mode.BOUND) data.nativeSet(map, ATTR, NAME, "bonus", v, 0, KEY);
            else data.set(map, NAME, "bonus", v, 0, KEY);
        }

        double bytes;
        double run(int[] trace, boolean verify) {
            int prev = -1;
            long tid = Thread.currentThread().getId();
            long before = BEAN.getThreadAllocatedBytes(tid);
            long start = System.nanoTime();
            for (int v : trace) {
                if ((mode != Mode.EVENT && mode != Mode.CRT_EVENT) || v != prev) tick(v);
                prev = v;
                if (health.getAttributeValue() != 20 + v) throw new AssertionError(mode);
                if (verify) {
                    AttributeModifier m = health.getModifier(KEY);
                    if (health.getModifiers().size() != (v == 0 ? 0 : 1)
                            || (v == 0 ? m != null : m == null || m.getAmount() != v ||
                            m.getOperation() != 0 || !m.getName().equals("bonus") || !m.isSaved()))
                        throw new AssertionError(mode);
                }
            }
            long elapsed = System.nanoTime() - start;
            bytes = (BEAN.getThreadAllocatedBytes(tid) - before) / (double) trace.length;
            return elapsed / (double) trace.length;
        }
    }

    @Test public void compare() {
        if (!BEAN.isThreadAllocatedMemoryEnabled()) BEAN.setThreadAllocatedMemoryEnabled(true);
        System.out.println("MODES " + Arrays.toString(Mode.values()) + " " + System.getProperty("java.version"));
        Random rng = new Random(724);
        for (int period : new int[]{100, 0, -1, 20, 1, -20, -2}) {
            int[] trace = new int[N];
            for (int i = 0; i < N; i++)
                trace[i] = period > 0 ? 1 + i / period % 2 :
                        period == 0 ? 1 : period == -1 ? 0 :
                        period == -2 ? new int[]{0,1,2,1}[i / 50 % 4] : i / (-period) % 2;
            List<Player> players = new ArrayList<>();
            for (Mode mode : Mode.values()) {
                Player p = new Player(mode);
                p.run(trace, true);
                players.add(p);
            }
            double[][] rows = new double[players.size()][15];
            double[][] allocations = new double[players.size()][15];
            for (int r = -12; r < 15; r++) {
                Collections.shuffle(players, rng);
                for (Player p : players) {
                    double ns = p.run(trace, false);
                    if (r >= 0) {
                        rows[p.mode.ordinal()][r] = ns;
                        allocations[p.mode.ordinal()][r] = p.bytes;
                    }
                }
            }
            StringBuilder line = new StringBuilder("RESULT " + period);
            for (int i = 0; i < rows.length; i++) {
                Arrays.sort(rows[i]);
                Arrays.sort(allocations[i]);
                line.append(String.format(Locale.ROOT, " %.1f/%.1f", rows[i][7], allocations[i][7]));
            }
            System.out.println(line);
        }
    }

    // Keep only the attribute map and optional ownership module alive across collections.
    static volatile Object[] roots;

    static long used() throws InterruptedException {
        for (int i = 0; i < 3; i++) {
            System.gc();
            Thread.sleep(50);
        }
        Runtime rt = Runtime.getRuntime();
        return rt.totalMemory() - rt.freeMemory();
    }

    static void populate(int n, int count, boolean managed) {
        Object[] live = new Object[2 * n];
        for (int i = 0; i < n; i++) {
            AttributeMap map = new AttributeMap();
            IAttributeInstance a = map.registerAttribute(ATTR);
            PersistentAttributes data = managed ? new PersistentAttributes() : null;
            for (int j = 1; j <= count; j++) {
                UUID id = new UUID(i + 1, j);
                if (managed) data.set(map, NAME, "bonus", 1, 0, id);
                else a.applyModifier(new AttributeModifier(id, "bonus", 1, 0));
            }
            if (a.getAttributeValue() != 20 + count) throw new AssertionError();
            live[2 * i] = map;
            live[2 * i + 1] = data;
        }
        roots = live;
    }

    @Test public void retainedHeap() throws InterruptedException {
        org.junit.jupiter.api.Assumptions.assumeTrue(BEAN != null);
        int n = 6000;
        populate(1000, 10, true);
        populate(1000, 10, false);
        for (int count : new int[]{0, 1, 10, 32}) {
            long[][] samples = new long[2][3];
            for (int r = 0; r < 6; r++) {
                roots = null;
                long baseline = used();
                populate(n, count, r % 2 == 1);
                samples[r % 2][r / 2] = (used() - baseline) / n;
            }
            roots = null;
            Arrays.sort(samples[0]);
            Arrays.sort(samples[1]);
            System.out.println("HEAP " + count + " " + samples[0][1] + " " + samples[1][1]);
        }
    }
}
