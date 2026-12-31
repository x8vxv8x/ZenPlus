package com.smd.zenplus.capability;

import java.util.*;
import net.minecraft.entity.ai.attributes.*;
import org.junit.jupiter.api.Test;

public class TickComparisonTest {
    static final String NAME = "generic.maxHealth";
    static final String ID = "c4737c85-1220-4ac4-8530-e170e8b4902e";
    static final UUID KEY = UUID.fromString(ID);
    static final int N = 20000;
    enum Mode { REAPPLY, SCAN, LAZY_SCAN, CACHE_SCAN, EVENT, SET }

    static AttributeModifier create(int v) {
        return new AttributeModifier(UUID.fromString(ID), "bonus", v, 0).setSaved(false);
    }

    static class Player {
        final AttributeMap map = new AttributeMap();
        final IAttributeInstance health = map.registerAttribute(
                new RangedAttribute(null, NAME, 20, 0, 1024).setShouldWatch(true));
        final PersistentAttributes data = new PersistentAttributes();
        final AttributeModifier[] cached = {null, create(1), create(2)};
        final Mode mode;
        Player(Mode mode) { this.mode = mode; }

        void tick(int v) {
            if (mode == Mode.SET || mode == Mode.EVENT) {
                if (v == 0) data.remove(map, NAME, KEY);
                else data.set(map, NAME, "bonus", v, 0, KEY);
            } else {
                IAttributeInstance a = map.getAttributeInstanceByName(NAME);
                if (v == 0) {
                    a.removeModifier(UUID.fromString(ID));
                    return;
                }
                AttributeModifier target = mode == Mode.LAZY_SCAN ? null :
                        mode == Mode.CACHE_SCAN ? cached[v] : create(v);
                AttributeModifier old = a.getModifier(target == null ? UUID.fromString(ID) : target.getID());
                if (old != null) {
                    if (mode != Mode.REAPPLY && old.getAmount() == v && old.getOperation() == 0
                            && old.getName().equals("bonus") && !old.isSaved()) return;
                    a.removeModifier(old);
                }
                a.applyModifier(target == null ? create(v) : target);
            }
        }

        double run(int[] trace, boolean verify) {
            int prev = -1;
            long start = System.nanoTime();
            for (int v : trace) {
                if (mode != Mode.EVENT || v != prev) tick(v);
                prev = v;
                if (health.getAttributeValue() != 20 + v) throw new AssertionError(mode);
                if (verify) {
                    AttributeModifier m = health.getModifier(KEY);
                    if (health.getModifiers().size() != (v == 0 ? 0 : 1)
                            || (v == 0 ? m != null : m == null || m.getAmount() != v ||
                            m.getOperation() != 0 || !m.getName().equals("bonus") || m.isSaved()))
                        throw new AssertionError(mode);
                }
            }
            return (System.nanoTime() - start) / (double) trace.length;
        }
    }

    @Test public void compare() {
        Random rng = new Random(724);
        for (int period : new int[]{100, 0, -1, 1000, 20, 1, -100, -20, -2}) {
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
            for (int r = -12; r < 15; r++) {
                Collections.shuffle(players, rng);
                for (Player p : players) {
                    double ns = p.run(trace, false);
                    if (r >= 0) rows[p.mode.ordinal()][r] = ns;
                }
            }
            StringBuilder line = new StringBuilder("RESULT " + period);
            for (double[] row : rows) {
                Arrays.sort(row);
                line.append(String.format(Locale.ROOT, " %.1f", row[7]));
            }
            System.out.println(line);
        }
    }
}
