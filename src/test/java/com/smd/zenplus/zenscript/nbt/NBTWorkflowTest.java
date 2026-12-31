package com.smd.zenplus.zenscript.nbt;

import crafttweaker.api.data.*;
import net.minecraft.nbt.NBTTagCompound;
import org.junit.jupiter.api.Test;
import java.util.*;
import java.lang.management.ManagementFactory;
import static com.smd.zenplus.zenscript.nbt.NBTComparisonTest.*;
import static org.junit.jupiter.api.Assertions.*;

class NBTWorkflowTest {
    enum Task { READ, FIND, SUM, EDIT, BATCH, MERGE }
    enum Mode { ZP, CRT, ZENUTILS }
    static volatile long sink;
    NBTTagCompound raw, source;
    IData rules = new DataMap(new HashMap<>(),true);

    int run(Task task, Mode mode, int size, int i) throws Throwable {
        boolean write = task.ordinal() >= Task.EDIT.ordinal();
        int id = size - 1 - (i & 1);
        if (mode == Mode.ZP) {
            NBTCompound n = write ? NBTCompound.edit(raw) : NBTCompound.read(raw);
            switch (task) {
                case READ: return n.getCompound("stats").getCompound("fire").getInt("level");
                case FIND: return n.getList("Modifiers").findInt("id",id).getInt("oxygen");
                case MERGE: n.merge(NBTCompound.read(source)); return 0;
                case EDIT: n.getList("Modifiers").findInt("id",id).addInt("oxygen",1); return 0;
                default:
                    NBTList list = n.getList("Modifiers");
                    int sum = 0;
                    for (int j=0;j<list.size();j++) {
                        NBTCompound e = list.getCompound(j);
                        if (write) e.addInt("oxygen",1);
                        else sum += e.getInt("oxygen");
                    }
                    return sum;
            }
        }
        IData data = convert(raw);
        if (task == Task.READ) return data.memberGet("stats").memberGet("fire").memberGet("level").asInt();
        if (task == Task.MERGE) {
            IData patch = convert(source);
            raw = back(mode == Mode.CRT ? data.update(patch) :
                    youyihj.zenutils.impl.util.DeepDataUpdater.deepUpdate(data,patch,rules));
            return 0;
        }
        IData list = data.memberGet("Modifiers");
        int sum = 0;
        for (int j=0;j<list.length();j++) {
            IData e = list.getAt(j);
            boolean find = task == Task.FIND || task == Task.EDIT;
            if (find && e.memberGet("id").asInt() != id) continue;
            int v = e.memberGet("oxygen").asInt();
            if (write) e.memberSet("oxygen",new DataInt(v+1));
            else sum += v;
            if (find) break;
        }
        if (write) raw = back(data);
        return sum;
    }

    @Test void endToEnd() throws Throwable {
        com.sun.management.ThreadMXBean mx = (com.sun.management.ThreadMXBean)ManagementFactory.getThreadMXBean();
        if (!mx.isThreadAllocatedMemoryEnabled()) mx.setThreadAllocatedMemoryEnabled(true);
        long tid = Thread.currentThread().getId();
        Random random = new Random(43);
        for (int size : new int[]{4,32,128,1024}) for (Task task : Task.values()) {
            int count = Math.max(16,16000/size);
            NBTTagCompound initial = make(size).tag;
            source = make(size).tag;
            source.setInteger("mana",400);
            source.getTagList("Modifiers",10).getCompoundTagAt(0).setInteger("oxygen",42);
            NBTTagCompound expected = initial.copy();
            long expectedSum = 0;
            for (int i=0;i<count;i++) {
                int id = size - 1 - (i & 1);
                switch (task) {
                    case READ: expectedSum += 5; break;
                    case FIND: expectedSum += 300+id; break;
                    case SUM: expectedSum += size*300L+size*(size-1L)/2; break;
                    case EDIT:
                        NBTTagCompound e = expected.getTagList("Modifiers",10).getCompoundTagAt(id);
                        e.setInteger("oxygen",e.getInteger("oxygen")+1); break;
                    default: break;
                }
            }
            if (task == Task.MERGE) expected.merge(source);
            if (task == Task.BATCH) for(int j=0;j<size;j++)
                expected.getTagList("Modifiers",10).getCompoundTagAt(j).setInteger("oxygen",300+j+count);
            List<Mode> modes = new ArrayList<>(Arrays.asList(Mode.ZP,Mode.CRT));
            if (task == Task.MERGE) modes.add(Mode.ZENUTILS);
            double[][] times = new double[modes.size()][15], bytes = new double[modes.size()][15];
            for (int r=-10;r<15;r++) {
                Collections.shuffle(modes,random);
                for (Mode mode : modes) {
                    raw = initial.copy();
                    long sum = 0;
                    long before = mx.getThreadAllocatedBytes(tid), start = System.nanoTime();
                    for (int i=0;i<count;i++) sum += run(task,mode,size,i);
                    long elapsed = System.nanoTime()-start, alloc = mx.getThreadAllocatedBytes(tid)-before;
                    sink = sum;
                    assertEquals(expectedSum,sum);
                    assertEquals(expected,raw,mode+" "+task);
                    if (r>=0) {
                        times[mode.ordinal()][r] = (double)elapsed/count;
                        bytes[mode.ordinal()][r] = (double)alloc/count;
                    }
                }
            }
            for (int m=0;m<modes.size();m++) {
                Arrays.sort(times[m]);
                Arrays.sort(bytes[m]);
                System.out.printf(Locale.ROOT,"FLOW %d %s %s %.1f %.1f%n",size,task,Mode.values()[m],times[m][7],bytes[m][7]);
            }
        }
    }
}
