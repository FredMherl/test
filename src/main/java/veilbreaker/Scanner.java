package veilbreaker;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** Reads the client's own chunk cache a little per tick. Sends no packets. */
public final class Scanner {
    public static Analysis.Tally tally = new Analysis.Tally();
    public static final List<String> chunkLines = new ArrayList<>();
    public static int scanned, unavailable, planned;
    public static String context = "No scan yet";
    private static final ArrayDeque<int[]> queue = new ArrayDeque<>();
    private static ClientLevel level;

    public static boolean running() { return !queue.isEmpty(); }

    public static void reset() {
        queue.clear();
        chunkLines.clear();
        tally = new Analysis.Tally();
        scanned = unavailable = planned = 0;
        context = "No scan yet";
        level = null;
    }

    public static void start(Minecraft mc, int radius) {
        if (mc.level == null || mc.player == null) return;
        reset();
        level = mc.level;
        BlockPos p = mc.player.blockPosition();
        for (int dx = -radius; dx <= radius; dx++)
            for (int dz = -radius; dz <= radius; dz++)
                queue.add(new int[] {(p.getX() >> 4) + dx, (p.getZ() >> 4) + dz});
        planned = queue.size();
        context = level.dimension().identifier() + " at " + p.getX() + " " + p.getY() + " " + p.getZ()
                + ", radius " + radius;
        Settings.log("Scan started: " + context);
    }

    public static void tick(Minecraft mc) {
        if (level != null && mc.level != level) { // disconnect or dimension change
            if (running()) Settings.log("Scan cancelled: world changed");
            reset();
            return;
        }
        if (!running()) return;
        long end = System.nanoTime() + 4_000_000L;
        try {
            while (!queue.isEmpty() && System.nanoTime() < end) scanChunk(queue.poll());
        } catch (RuntimeException e) {
            queue.clear();
            Settings.log("Scan failed: " + e);
            VeilbreakerClient.LOGGER.error("Scan failed", e);
            return;
        }
        if (queue.isEmpty())
            Settings.log("Scan done: " + scanned + " chunks, " + unavailable + " not loaded. "
                    + Analysis.verdict(tally, Settings.enabled));
    }

    private static boolean loaded(int x, int z) {
        return level.getChunk(x, z, ChunkStatus.FULL, false) != null;
    }

    private static void scanChunk(int[] c) {
        if (!(level.getChunk(c[0], c[1], ChunkStatus.FULL, false) instanceof LevelChunk chunk)) {
            unavailable++;
            return;
        }
        scanned++;
        int found = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection s = sections[i];
            if (s.hasOnlyAir()) continue;
            int baseY = chunk.getSectionYFromSectionIndex(i) << 4;
            for (int y = 0; y < 16; y++)
                for (int z = 0; z < 16; z++)
                    for (int x = 0; x < 16; x++) {
                        BlockState state = s.getBlockState(x, y, z);
                        if (state.isAir()) continue;
                        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
                        if (id.equals("stone") || id.equals("deepslate")) {
                            tally.stone++;
                            continue;
                        }
                        int ore = Analysis.oreIndex(id);
                        if (ore < 0) continue;
                        pos.set((c[0] << 4) + x, baseY + y, (c[1] << 4) + z);
                        tally.add(ore, exposure(pos));
                        if (Settings.enabled[ore]) found++;
                    }
        }
        if (found > 0) chunkLines.add("Chunk " + c[0] + ", " + c[1] + ": " + found + " ores");
    }

    private static Analysis.Exposure exposure(BlockPos pos) {
        boolean edge = false;
        for (Direction d : Direction.values()) {
            BlockPos n = pos.relative(d);
            if (!loaded(n.getX() >> 4, n.getZ() >> 4)) edge = true;
            else if (!level.getBlockState(n).isSolidRender()) return Analysis.Exposure.EXPOSED;
        }
        return edge ? Analysis.Exposure.EDGE : Analysis.Exposure.ENCLOSED;
    }
}
