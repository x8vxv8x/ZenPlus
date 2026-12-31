package com.smd.zenplus.zenscript.nbt;

import java.lang.invoke.*;
import java.lang.management.ManagementFactory;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class ScriptPerformanceTest {
    private static volatile long sink;
    private static final com.sun.management.ThreadMXBean BEAN =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();

    private static NBTCompound tree(int size) {
        NBTCompound root = NBTCompound.create(), p = root;
        for (int i = 0; i < 10; i++) {
            p = p.getOrCreateCompound("x");
            p.setInt("v", 7);
            p.setInt("y", 8);
        }
        NBTList list = root.getOrCreateList("mods");
        for (int i = 0; i < size; i++) list.addCompound().setInt("v", 200);
        return root;
    }

    @Test void generatedScripts() throws Throwable {
        String file = System.getProperty("zenplus.perf.class");
        Assumptions.assumeTrue(file != null, "Set zenplus.perf.class to the captured nbtChain script");
        byte[] code = Files.readAllBytes(Paths.get(file));
        Class<?> script = new ClassLoader(getClass().getClassLoader()) {
            Class<?> load() { return defineClass(null, code, 0, code.length); }
        }.load();
        List<String> methods = new ArrayList<>();
        for (java.lang.reflect.Method m : script.getDeclaredMethods())
            if (m.getName().startsWith("perf")) methods.add(m.getName());
        assertEquals(28, methods.size());
        Collections.sort(methods);
        Collections.shuffle(methods, new Random(122));
        if (!BEAN.isThreadAllocatedMemoryEnabled()) BEAN.setThreadAllocatedMemoryEnabled(true);
        long tid = Thread.currentThread().getId();
        for (String name : methods) {
            MethodHandle method = MethodHandles.publicLookup().findStatic(script,name,
                    MethodType.methodType(int.class,NBTCompound.class,String.class));
            boolean write = name.startsWith("perfwrite");
            boolean loop = name.equals("perfInline") || name.equals("perfGeneric");
            for (int size : loop ? new int[]{4,32,128,1024} : new int[]{32}) {
                int count = loop ? 100000 / size : name.startsWith("perfD") || name.startsWith("perfF") ? 4000 : 30000;
                double[] ns = new double[15], alloc = new double[15];
                for (int r=-10;r<15;r++) {
                    NBTCompound n = tree(size);
                    long sum = 0;
                    long before = BEAN.getThreadAllocatedBytes(tid), start = System.nanoTime();
                    for (int i=0;i<count;i++) sum += (int) method.invokeExact(n,"x");
                    long elapsed = System.nanoTime()-start;
                    long bytes = BEAN.getThreadAllocatedBytes(tid)-before;
                    sink = sum;
                    assertEquals(loop ? 200L*size*count : 7L*count + (write ? (long)count*(count+1)/2 : 0),sum,name);
                    if (r>=0) {
                        ns[r] = (double)elapsed/count;
                        alloc[r] = (double)bytes/count;
                    }
                }
                Arrays.sort(ns);
                Arrays.sort(alloc);
                System.out.printf(Locale.ROOT,"SCRIPT %s %d %.1f %.1f %.1f%n",name,size,ns[7],ns[13],alloc[7]);
            }
        }
    }

    @Test void keyedAndCopies() {
        long tid = Thread.currentThread().getId();
        if (!BEAN.isThreadAllocatedMemoryEnabled()) BEAN.setThreadAllocatedMemoryEnabled(true);
        for (int size : new int[]{4,32,128,1024}) {
            NBTCompound a = tree(size), b = tree(size);
            NBTList left = a.getList("mods"), right = b.getList("mods");
            for (int i=0;i<size;i++) {
                left.getCompound(i).setInt("id",i);
                right.getCompound(i).setInt("id",size-i-1);
                right.getCompound(i).setInt("v",i);
            }
            String[] fields = {"x.v","x.y"};
            for (String mode : new String[]{"keyed","scan","copy","only","except","find"}) {
                int count = mode.equals("find") ? 300000/size : Math.max(3, 4000/size);
                double[] ns = new double[15], alloc = new double[15];
                for (int r=-10;r<15;r++) {
                    long sum = 0;
                    long before = BEAN.getThreadAllocatedBytes(tid), start = System.nanoTime();
                    for (int i=0;i<count;i++) {
                        switch(mode) {
                            case "keyed": left.mergeByInt(right,"id"); break;
                            case "scan":
                                for (int j=0;j<size;j++) {
                                    NBTCompound item = right.getCompound(j);
                                    left.findInt("id",item.getInt("id")).merge(item);
                                }
                                break;
                            case "copy": NBTComparisonTest.escape = a.copy(); break;
                            case "only": NBTComparisonTest.escape = a.copyOnly(fields); break;
                            case "except": NBTComparisonTest.escape = a.copyExcept(new String[]{"mods"}); break;
                            case "find": sum += left.findInt("id",size-1).getInt("id"); break;
                        }
                    }
                    long elapsed = System.nanoTime()-start;
                    long bytes = BEAN.getThreadAllocatedBytes(tid)-before;
                    sink = sum;
                    assertEquals(size-1,left.getCompound(0).getInt("v"));
                    if (mode.equals("find")) assertEquals((long)(size-1)*count,sum);
                    if (r>=0) {
                        ns[r] = (double)elapsed/count;
                        alloc[r] = (double)bytes/count;
                    }
                }
                Arrays.sort(ns);
                Arrays.sort(alloc);
                System.out.printf(Locale.ROOT,"EXTRA %s %d %.1f %.1f %.1f%n",mode,size,ns[7],ns[13],alloc[7]);
            }
        }
    }
}
