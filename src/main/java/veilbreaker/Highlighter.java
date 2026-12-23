package veilbreaker;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

public final class Highlighter implements ClientModInitializer {
    private static final int[] COLORS = {0xFF35E8E0, 0xFFB0643C, 0xFF2EE65A, 0xFFFFD83A,
            0xFFE8C4A8, 0xFFFF2A2A, 0xFF2F5CFF, 0xFFFF8A2A};
    private record Hit(BlockPos pos, int ore) {}
    private static List<Hit> hits = new ArrayList<>();
    private static boolean on;
    private static int ticks;

    @Override
    public void onInitializeClient() {
        KeyMapping key = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "Veilbreaker: toggle ore boxes", InputConstants.Type.KEYBOARD,
                InputConstants.KEY_H, KeyMapping.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.consumeClick()) {
                on = !on;
                ticks = 0;
                if (client.player != null)
                    client.player.sendOverlayMessage(Component.literal("Ore boxes " + (on ? "ON" : "OFF")));
            }
            if (!on || client.level == null || client.player == null) hits = new ArrayList<>();
            else if (ticks++ % 20 == 0) find(client);
        });

        LevelRenderEvents.BEFORE_GIZMOS.register(context -> draw());
    }

    private static int oreAt(Minecraft client, BlockPos pos) {
        BlockState state = client.level.getBlockState(pos);
        if (state.isAir()) return -1;
        return Analysis.oreIndex(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath());
    }

    private static void find(Minecraft client) {
        BlockPos center = client.player.blockPosition();
        List<Hit> found = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-32, -24, -32), center.offset(32, 24, 32))) {
            int ore = oreAt(client, p);
            if (ore >= 0 && Settings.enabled[ore]) found.add(new Hit(p.immutable(), ore));
        }
        found.sort(Comparator.comparingDouble(h -> h.pos().distSqr(center)));
        hits = new ArrayList<>(found.subList(0, Math.min(400, found.size())));
    }

    private static void draw() {
        Minecraft client = Minecraft.getInstance();
        if (!on || client.level == null) return;
        try {
            for (Hit h : hits) {
                if (oreAt(client, h.pos()) != h.ore()) continue;
                Gizmos.cuboid(h.pos(), GizmoStyle.stroke(COLORS[h.ore()], 2.0f)).setAlwaysOnTop();
            }
        } catch (IllegalStateException e) {
            on = false;
            VeilbreakerClient.LOGGER.error("Could not draw ore boxes", e);
        }
    }
}
