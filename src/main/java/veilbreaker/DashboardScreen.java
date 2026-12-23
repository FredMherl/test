package veilbreaker;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

public final class DashboardScreen extends Screen {
    private static final int RED = 0xFFB3122E, BLUE = 0xFF2F8CFF, WHITE = 0xFFE8ECF4, GREY = 0xFF8A93A6;
    private static int tab;
    private final long opened = System.currentTimeMillis();
    private final List<Button> oreButtons = new ArrayList<>();
    private int left, top, w, h, page;

    public DashboardScreen() { super(Component.literal("Veilbreaker")); }

    @Override
    protected void init() {
        w = Math.min(420, width - 8);
        h = Math.min(232, height - 8);
        left = (width - w) / 2;
        top = (height - h) / 2;
        oreButtons.clear();
        String[] tabs = {"Dashboard", "Ore Inspector", "Results"};
        for (int i = 0; i < tabs.length; i++) {
            int index = i;
            button(tabs[i], left + 6 + i * (w - 12) / 3, top + 22, (w - 12) / 3 - 2, () -> select(index));
        }
        for (int i = 0; i < Analysis.ORES.size(); i++) {
            int ore = i;
            Button b = button("", left + 8, top + 58 + i * 16, 112, () -> {
                Settings.enabled[ore] = !Settings.enabled[ore];
                Settings.save();
                label(ore);
            });
            b.setHeight(15);
            oreButtons.add(b);
            label(i);
        }
        int y = top + h - 24, bw = (w - 12) / 6;
        button("Scan", left + 6, y, bw - 2, () -> Scanner.start(minecraft, Settings.radius));
        button("Radius -", left + 6 + bw, y, bw - 2, () -> radius(-1));
        button("Radius +", left + 6 + bw * 2, y, bw - 2, () -> radius(1));
        button("Export", left + 6 + bw * 3, y, bw - 2, () -> { Settings.export(server()); select(2); });
        button("Clear log", left + 6 + bw * 4, y, bw - 2, () -> { Settings.log.clear(); page = 0; });
        button("Older", left + 6 + bw * 5, y, bw - 2, () -> page++);
        select(tab);
    }

    private Button button(String text, int x, int y, int bw, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(text), b -> action.run())
                .pos(x, y).size(bw, 18).build());
    }

    private void label(int ore) {
        oreButtons.get(ore).setMessage(Component.literal(
                (Settings.enabled[ore] ? "[x] " : "[ ] ") + Analysis.ORES.get(ore)));
    }

    private void select(int index) {
        tab = index;
        page = 0;
                for (Button b : oreButtons) {
            removeWidget(b);
            if (tab == 1) addRenderableWidget(b);
        }
    }

    private void radius(int change) {
        Settings.radius = Math.clamp(Settings.radius + change, 1, 16);
        Settings.save();
    }

    private String server() {
        if (minecraft.getCurrentServer() != null) return minecraft.getCurrentServer().ip;
        return "Singleplayer / local";
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        // Short fade-in over a dark backdrop.
        int alpha = (int) Math.min(240, (System.currentTimeMillis() - opened) * 240 / 180);
        g.fill(0, 0, width, height, (alpha / 2) << 24);
        g.fill(left, top, left + w, top + h, (alpha << 24) | 0x07080C);
        g.fill(left, top, left + w / 2, top + 2, RED);
        g.fill(left + w / 2, top, left + w, top + 2, BLUE);
        g.fill(left, top + h - 2, left + w / 2, top + h, BLUE);
        g.fill(left + w / 2, top + h - 2, left + w, top + h, RED);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        text(g, "VEILBREAKER  |  Anti-Xray Auditor", left + 8, top + 8, BLUE);
        String status = (Scanner.running() ? "Scanning " : "Read ")
                + (Scanner.scanned + Scanner.unavailable) + "/" + Scanner.planned;
        text(g, status, left + w - 8 - font.width(status), top + 8, Scanner.running() ? RED : GREY);
        if (tab == 0) dashboard(g);
        else if (tab == 1) ores(g);
        else results(g);
    }

    private void text(GuiGraphicsExtractor g, String s, int x, int y, int color) {
        g.text(font, font.plainSubstrByWidth(s, left + w - 6 - x), x, y, color, true);
    }

    private void dashboard(GuiGraphicsExtractor g) {
        if (minecraft.player == null || minecraft.level == null) return;
        BlockPos p = minecraft.player.blockPosition();
        Analysis.Tally t = Scanner.tally;
        int exposed = t.sum(Settings.enabled, Analysis.Exposure.EXPOSED);
        int buried = t.sum(Settings.enabled, Analysis.Exposure.ENCLOSED);
        int edge = t.sum(Settings.enabled, Analysis.Exposure.EDGE);
        String[][] rows = {
            {"Server", server()},
            {"Dimension", minecraft.level.dimension().identifier().toString()},
            {"Coordinates", p.getX() + " " + p.getY() + " " + p.getZ()},
            {"Loaded chunks", Integer.toString(minecraft.level.getChunkSource().getLoadedChunksCount())},
            {"Scan radius", Settings.radius + " chunks"},
            {"Ores received", Integer.toString(exposed + buried + edge)},
            {"Exposed ores", Integer.toString(exposed)},
            {"Suspicious (buried)", Integer.toString(buried)},
        };
        for (int i = 0; i < rows.length; i++) {
            text(g, rows[i][0], left + 12, top + 48 + i * 14, GREY);
            text(g, rows[i][1], left + 130, top + 48 + i * 14, WHITE);
        }
        text(g, "Buried ores may be real or decoys. The client cannot tell.", left + 12, top + h - 38, RED);
    }

    private void ores(GuiGraphicsExtractor g) {
        int x = left + 128, col = (w - 134) / 3;
        text(g, "Exposed", x, top + 46, BLUE);
        text(g, "Buried", x + col, top + 46, RED);
        text(g, "Edge", x + col * 2, top + 46, GREY);
        for (int i = 0; i < Analysis.ORES.size(); i++) {
            if (!Settings.enabled[i]) continue;
            int y = top + 62 + i * 16;
            for (Analysis.Exposure e : Analysis.Exposure.values())
                text(g, Integer.toString(Scanner.tally.get(i, e)), x + col * e.ordinal(), y, WHITE);
        }
    }

    private void results(GuiGraphicsExtractor g) {
        List<String> lines = new ArrayList<>();
        lines.add("Stone/deepslate received: " + Scanner.tally.stone + " (hidden ores: unknowable)");
        lines.add("Chunks read " + Scanner.scanned + ", not loaded " + Scanner.unavailable);
        lines.addAll(wrap(Analysis.verdict(Scanner.tally, Settings.enabled)));
        for (int i = Settings.log.size() - 1; i >= 0; i--) lines.addAll(wrap(Settings.log.get(i)));
        lines.addAll(Scanner.chunkLines);
        int rows = Math.max(1, (h - 74) / 11);
        int start = (page % Math.max(1, (lines.size() + rows - 1) / rows)) * rows;
        for (int i = start; i < Math.min(lines.size(), start + rows); i++)
            text(g, lines.get(i), left + 8, top + 46 + (i - start) * 11, WHITE);
    }

    private List<String> wrap(String s) {
        List<String> out = new ArrayList<>();
        while (!s.isEmpty()) {
            String part = font.plainSubstrByWidth(s, w - 16);
            if (part.isEmpty()) break;
            out.add(part);
            s = s.substring(part.length());
        }
        return out;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (VeilbreakerClient.openKey.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }
}
