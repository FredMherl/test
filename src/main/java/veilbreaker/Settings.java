package veilbreaker;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

public final class Settings {
    public static final boolean[] enabled = new boolean[Analysis.ORES.size()];
    public static final List<String> log = new ArrayList<>();
    public static int radius = 4;
    static { Arrays.fill(enabled, true); }

    private static Path dir() { return FabricLoader.getInstance().getConfigDir().resolve("veilbreaker"); }

    private static String now(String pattern) {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern(pattern));
    }

    public static void log(String message) {
        log.add("[" + now("yyyy-MM-dd HH:mm:ss") + "] " + message);
        if (log.size() > 500) log.remove(0);
    }

    public static void load() {
        Path file = dir().resolve("settings.properties");
        if (!Files.exists(file)) return;
        try (Reader r = Files.newBufferedReader(file)) {
            Properties p = new Properties();
            p.load(r);
            radius = Math.clamp(Integer.parseInt(p.getProperty("radius", "4")), 1, 16);
            for (int i = 0; i < enabled.length; i++)
                enabled[i] = Boolean.parseBoolean(p.getProperty("ore" + i, "true"));
        } catch (IOException | IllegalArgumentException e) {
            VeilbreakerClient.LOGGER.warn("Could not load settings", e);
        }
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("radius", Integer.toString(radius));
        for (int i = 0; i < enabled.length; i++) p.setProperty("ore" + i, Boolean.toString(enabled[i]));
        try {
            Files.createDirectories(dir());
            try (Writer w = Files.newBufferedWriter(dir().resolve("settings.properties"))) {
                p.store(w, "Veilbreaker");
            }
        } catch (IOException e) {
            VeilbreakerClient.LOGGER.warn("Could not save settings", e);
        }
    }

    public static void export(String server) {
        Analysis.Tally t = Scanner.tally;
        List<String> out = new ArrayList<>();
        out.add("Veilbreaker audit report - " + now("yyyy-MM-dd HH:mm:ss"));
        out.add("Server: " + server);
        out.add("Scan: " + Scanner.context);
        out.add("Chunks read: " + Scanner.scanned + " / " + Scanner.planned
                + ", not loaded: " + Scanner.unavailable + (Scanner.running() ? " (SCAN INCOMPLETE)" : ""));
        out.add("");
        out.add("Ore | exposed | buried | chunk edge");
        for (int i = 0; i < enabled.length; i++)
            if (enabled[i]) out.add(Analysis.ORES.get(i) + " | " + t.get(i, Analysis.Exposure.EXPOSED)
                    + " | " + t.get(i, Analysis.Exposure.ENCLOSED) + " | " + t.get(i, Analysis.Exposure.EDGE));
        out.add("");
        out.add("Stone/deepslate received: " + t.stone);
        out.add("Verdict (heuristic): " + Analysis.verdict(t, enabled));
        out.add("Limits: whether any stone/deepslate hides an ore, or any buried ore is a decoy,");
        out.add("cannot be determined from client data.");
        out.add("");
        out.addAll(Scanner.chunkLines);
        out.add("");
        out.addAll(log);
        try {
            Path reports = dir().resolve("reports");
            Files.createDirectories(reports);
            Path file = reports.resolve("report-" + now("yyyyMMdd-HHmmss-SSS") + ".txt");
            Files.write(file, out, StandardCharsets.UTF_8);
            log("Report saved: config/veilbreaker/reports/" + file.getFileName());
        } catch (IOException e) {
            log("Export failed: " + e.getMessage());
        }
    }
}
