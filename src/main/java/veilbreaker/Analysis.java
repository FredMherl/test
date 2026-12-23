package veilbreaker;

import java.util.List;

/** Pure counting and interpretation logic. Works only on what the client received. */
public final class Analysis {
    public static final List<String> ORES = List.of("Diamond", "Ancient Debris", "Emerald",
            "Gold", "Iron", "Redstone", "Lapis", "Copper");

    /** EXPOSED = touches a see-through block. ENCLOSED = fully buried. EDGE = a neighbour chunk is not loaded. */
    public enum Exposure { EXPOSED, ENCLOSED, EDGE }

    public static final class Tally {
        public final int[][] counts = new int[ORES.size()][Exposure.values().length];
        public long stone;

        public void add(int ore, Exposure e) { counts[ore][e.ordinal()]++; }
        public int get(int ore, Exposure e) { return counts[ore][e.ordinal()]; }
        public int total(int ore) { int n = 0; for (int c : counts[ore]) n += c; return n; }

        public int sum(boolean[] on, Exposure e) {
            int n = 0;
            for (int i = 0; i < on.length; i++) if (on[i]) n += get(i, e);
            return n;
        }
    }

    /** Maps a block id path (for example "deepslate_iron_ore") to an ORES index, or -1. */
    public static int oreIndex(String path) {
        return switch (path) {
            case "diamond_ore", "deepslate_diamond_ore" -> 0;
            case "ancient_debris" -> 1;
            case "emerald_ore", "deepslate_emerald_ore" -> 2;
            case "gold_ore", "deepslate_gold_ore", "nether_gold_ore" -> 3;
            case "iron_ore", "deepslate_iron_ore" -> 4;
            case "redstone_ore", "deepslate_redstone_ore" -> 5;
            case "lapis_ore", "deepslate_lapis_ore" -> 6;
            case "copper_ore", "deepslate_copper_ore" -> 7;
            default -> -1;
        };
    }

    public static String verdict(Tally t, boolean[] on) {
        int exposed = t.sum(on, Exposure.EXPOSED);
        int enclosed = t.sum(on, Exposure.ENCLOSED);
        int total = exposed + enclosed;
        if (total < 20) return "INCONCLUSIVE: too few ores received to judge.";
        if (enclosed == 0) return "No buried ores received. Consistent with hiding (engine mode 1).";
        if (enclosed * 100L / total >= 75)
            return "Many buried ores: decoys (mode 2/3) OR no protection. Compare by mining.";
        return "Some buried ores received: check config, height limit and block list.";
    }
}
