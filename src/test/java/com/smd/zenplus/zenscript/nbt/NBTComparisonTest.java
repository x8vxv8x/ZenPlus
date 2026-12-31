package com.smd.zenplus.zenscript.nbt;

import crafttweaker.api.data.*;
import net.minecraft.nbt.*;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import java.lang.invoke.*;
import java.lang.management.ManagementFactory;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class NBTComparisonTest {
    // Run the installed CrT converter without Forge's SRG transformer in JUnit.
    static final MethodHandle FROM, TO;
    static {
        try {
            String name = "crafttweaker.mc1120.data.NBTConverter";
            ClassWriter writer = new ClassWriter(0);
            try (java.io.InputStream in = NBTComparisonTest.class.getResourceAsStream(
                    "/" + name.replace('.', '/') + ".class")) {
                new ClassReader(in).accept(new ClassRemapper(writer, new Remapper() {
                    @Override public String mapFieldName(String owner, String field, String desc) {
                        return "field_74747_a".equals(field) ? "tagList" : field;
                    }
                    @Override public String mapMethodName(String owner, String method, String desc) {
                        switch (method) {
                            case "func_74732_a": return "getId";
                            case "func_150287_d": return "getInt";
                            case "func_150285_a_": return "getString";
                            case "func_150296_c": return "getKeySet";
                            case "func_74781_a": return "getTag";
                            case "func_74742_a": return "appendTag";
                            case "func_74782_a": return "setTag";
                            default: return method;
                        }
                    }
                }), 0);
            }
            byte[] bytes = writer.toByteArray();
            Class<?> converter = new ClassLoader(NBTComparisonTest.class.getClassLoader()) {
                Class<?> load() { return defineClass(name, bytes, 0, bytes.length); }
            }.load();
            FROM = MethodHandles.publicLookup().findStatic(converter, "from",
                    MethodType.methodType(IData.class, NBTBase.class, boolean.class));
            TO = MethodHandles.publicLookup().findStatic(converter, "from",
                    MethodType.methodType(NBTBase.class, IData.class));
        } catch (Exception e) { throw new ExceptionInInitializerError(e); }
    }

    static IData convert(NBTBase tag) throws Throwable { return (IData) FROM.invokeExact(tag, false); }
    static NBTTagCompound back(IData data) throws Throwable { return (NBTTagCompound) (NBTBase) TO.invokeExact(data); }

    static final com.sun.management.ThreadMXBean bean =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
    static volatile Object escape;
    static volatile long checksum;
    static volatile Object[] roots;
    static final String[] keys = {"mana", "energy"};
    static NBTCompound make(int count) {
        NBTCompound n = NBTCompound.create();
        n.setInt("mana", 200);
        n.setInt("energy", 1000);
        n.getOrCreateCompound("stats").getOrCreateCompound("fire").setInt("level", 5);
        NBTList mods = n.getOrCreateList("Modifiers");
        for (int i = 0; i < count; i++) {
            NBTCompound entry = mods.addCompound();
            entry.setInt("id", i);
            entry.setInt("oxygen", 300 + i);
        }
        return n;
    }

    enum Op { READ, NESTED, ADD, FIND, RAW_READ, RAW_EDIT, COPY, EXPORT }
    static class State {
        final NBTCompound n;
        final IData d;
        final int size;
        State(int count) throws Throwable {
            size = count;
            n = make(count);
            d = convert(n.tag);
            assertEquals(n.tag, back(d));
        }
        int step(Op op, boolean zp, int i) throws Throwable {
            String key = keys[i & 1];
            switch (op) {
                case READ: return zp ? n.getInt(key) : d.memberGet(key).asInt();
                case NESTED: return zp ? n.getCompound("stats").getCompound("fire").getInt("level")
                        : d.memberGet("stats").memberGet("fire").memberGet("level").asInt();
                case ADD:
                    if (zp) n.addInt(key, 1);
                    else d.memberSet(key, new DataInt(d.memberGet(key).asInt() + 1));
                    return 0;
                case FIND:
                    int id = size - 1 - (i & 1);
                    if (zp) return n.getList("Modifiers").findInt("id", id).getInt("oxygen");
                    IData list = d.memberGet("Modifiers");
                    for (int k = 0; k < list.length(); k++) {
                        IData entry = list.getAt(k);
                        if (entry.memberGet("id").asInt() == id) return entry.memberGet("oxygen").asInt();
                    }
                    throw new AssertionError();
                case RAW_READ: return zp ? NBTCompound.read(n.tag).getInt(key) : convert(n.tag).memberGet(key).asInt();
                case RAW_EDIT:
                    if (zp) NBTCompound.edit(n.tag).addInt(key, 1);
                    else {
                        IData value = convert(raw);
                        value.memberSet(key, new DataInt(value.memberGet(key).asInt() + 1));
                        raw = back(value);
                    }
                    return 0;
                case COPY: escape = zp ? n.copy().tag : back(convert(n.tag)); return 0;
                case EXPORT: escape = zp ? n.toIData() : convert(n.tag); return 0;
                default: throw new AssertionError();
            }
        }
        NBTTagCompound raw;
        long loop(Op op, boolean zp, int times) throws Throwable {
            long sum = 0;
            for (int i = 0; i < times; i++) sum += step(op, zp, i);
            checksum = sum;
            return sum;
        }
    }

    @Test void operations() throws Throwable {
        if (!bean.isThreadAllocatedMemoryEnabled()) bean.setThreadAllocatedMemoryEnabled(true);
        System.out.println("BENCH size op ZenPlus_ns CrT_ns ZenPlus_B CrT_B");
        long tid = Thread.currentThread().getId();
        for (int size : new int[]{4, 32, 128}) for (Op op : Op.values()) {
            if (size != 32 && op.ordinal() < Op.FIND.ordinal()) continue;
            State s = new State(size);
            s.raw = s.n.tag.copy();
            int times = op.ordinal() >= Op.RAW_READ.ordinal() ? 12000 / size :
                    op == Op.FIND ? 200000 / size : 100000;
            double[][] samples = new double[4][11];
            for (int r = -8; r < 11; r++) {
                long sum = 0;
                for (int turn = 0; turn < 2; turn++) {
                    int mode = (turn + r) & 1;
                    long before = bean.getThreadAllocatedBytes(tid);
                    long start = System.nanoTime();
                    long result = s.loop(op, mode == 0, times);
                    long elapsed = System.nanoTime() - start;
                    long bytes = bean.getThreadAllocatedBytes(tid) - before;
                    if (r >= 0) {
                        samples[mode][r] = (double) elapsed / times;
                        samples[mode + 2][r] = (double) bytes / times;
                    }
                    if (turn == 0) sum = result;
                    else assertEquals(sum, result);
                    if (op == Op.COPY) assertEquals(s.n.tag, escape);
                    if (op == Op.EXPORT) assertEquals(s.n.tag, back((IData) escape));
                }
                if (op == Op.ADD) assertEquals(s.n.tag, back(s.d));
                if (op == Op.RAW_EDIT) assertEquals(s.n.tag, s.raw);
            }
            for (double[] row : samples) Arrays.sort(row);
            System.out.printf(Locale.ROOT, "BENCH %d %s %.1f %.1f %.1f %.1f%n", size, op,
                    samples[0][5], samples[1][5], samples[2][5], samples[3][5]);
        }
    }

    static long used() throws InterruptedException {
        for (int i = 0; i < 3; i++) { System.gc(); Thread.sleep(50); }
        return Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
    }

    @Test void heap() throws Throwable {
        System.out.println("HEAP size ZenPlus_B IData_B raw_B");
        for (int size : new int[]{4, 32, 128}) {
            int count = 96000 / size;
            NBTCompound template = make(size);
            long[][] rows = new long[3][3];
            for (int r = 0; r < 9; r++) {
                roots = null;
                long base = used();
                Object[] live = new Object[count];
                for (int i = 0; i < count; i++) {
                    if (r % 3 == 0) live[i] = template.copy();
                    else if (r % 3 == 1) live[i] = convert(template.tag);
                    else live[i] = template.tag.copy();
                }
                roots = live;
                rows[r % 3][r / 3] = (used() - base) / count;
            }
            roots = null;
            for (long[] row : rows) Arrays.sort(row);
            System.out.printf("HEAP %d %d %d %d%n", size, rows[0][1], rows[1][1], rows[2][1]);
        }
    }

    @Test void mergeComparison() throws Throwable {
        long tid = Thread.currentThread().getId();
        if (!bean.isThreadAllocatedMemoryEnabled()) bean.setThreadAllocatedMemoryEnabled(true);
        for (int size : new int[]{4,32,128,1024}) {
            NBTCompound source = make(size);
            IData input = convert(source.tag);
            IData rules = new DataMap(new HashMap<>(), true);
            for (String mode : new String[]{"old","merge","selected","CrT","ZenUtils"}) {
                NBTCompound target = NBTCompound.create();
                String[] paths = {"stats.fire.level"};
                double[] times = new double[9], bytes = new double[9];
                int count = Math.max(10, 8000 / size);
                for (int r = -6; r < 9; r++) {
                    long before = bean.getThreadAllocatedBytes(tid);
                    long start = System.nanoTime();
                    for (int i = 0; i < count; i++) {
                        switch (mode) {
                            case "old": target.tag.merge(source.tag.copy()); break;
                            case "merge": target.merge(source); break;
                            case "selected": target.mergeOnly(source, paths); break;
                            case "CrT": target = NBTCompound.edit(back(convert(target.tag).update(input))); break;
                            case "ZenUtils": target = NBTCompound.edit(back(youyihj.zenutils.impl.util.DeepDataUpdater
                                    .deepUpdate(convert(target.tag), input, rules))); break;
                        }
                    }
                    long elapsed = System.nanoTime() - start;
                    long allocated = bean.getThreadAllocatedBytes(tid) - before;
                    if (r >= 0) {
                        times[r] = (double)elapsed/count;
                        bytes[r] = (double)allocated/count;
                    }
                    assertEquals(mode.equals("selected") ? source.copyOnly(paths).tag : source.tag, target.tag, mode);
                }
                Arrays.sort(times);
                Arrays.sort(bytes);
                System.out.printf(Locale.ROOT,"MERGE %d %s %.1f %.1f%n",size,mode,times[4],bytes[4]);
            }
        }
    }
}
