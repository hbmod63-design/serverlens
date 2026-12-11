package com.serverlens;

import com.sun.management.OperatingSystemMXBean;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.SharedConstants;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class ChatCommands {

    private ChatCommands() {}

    public static void register() {
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, params) -> {
            String raw = message.getSignedContent().trim();
            if (!raw.startsWith("#")) return true;

            String cmd = raw.toLowerCase(Locale.ROOT);
            if (!cmd.equals("#pl") && !cmd.equals("#ver") && !cmd.equals("#info")) return true;

            MinecraftServer server = sender.getServer();
            if (server == null) return true;

            // Operators only (or the owner in singleplayer)
            if (!(sender.hasPermissionLevel(2) || server.isSingleplayer())) {
                sender.sendMessage(Text.literal("You don't have permission.").formatted(Formatting.RED));
                return false;
            }

            switch (cmd) {
                case "#pl" -> showPlugins(sender);
                case "#ver" -> showVersion(sender, server);
                case "#info" -> showInfo(sender, server);
            }
            return false; // cancel the chat message
        });
    }

    // ---------------- #pl ----------------
    private static void showPlugins(ServerPlayerEntity p) {
        List<ModContainer> mods = FabricLoader.getInstance().getAllMods().stream()
                .filter(m -> !"builtin".equals(m.getMetadata().getType()))
                .filter(m -> {
                    String id = m.getMetadata().getId();
                    return !id.startsWith("fabric-") || id.equals("fabric-api");
                })
                .sorted(Comparator.comparing(m -> m.getMetadata().getName().toLowerCase(Locale.ROOT)))
                .toList();

        p.sendMessage(Text.literal("Plugins/Mods (" + mods.size() + "):")
                .formatted(Formatting.GOLD, Formatting.BOLD));
        for (ModContainer m : mods) {
            p.sendMessage(Text.literal(" - " + m.getMetadata().getName()).formatted(Formatting.GREEN)
                    .append(Text.literal(" v" + m.getMetadata().getVersion().getFriendlyString())
                            .formatted(Formatting.GRAY)));
        }
    }

    // ---------------- #ver ----------------
    private static void showVersion(ServerPlayerEntity p, MinecraftServer server) {
        FabricLoader loader = FabricLoader.getInstance();
        String loaderVer = loader.getModContainer("fabricloader")
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
        String apiVer = loader.getModContainer("fabric-api")
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("not installed");

        p.sendMessage(Text.literal("Server Version").formatted(Formatting.GOLD, Formatting.BOLD));
        p.sendMessage(kv("Minecraft", server.getVersion()));
        p.sendMessage(kv("Type", server.getServerModName() + " (Fabric Loader " + loaderVer + ")"));
        p.sendMessage(kv("Fabric API", apiVer));
        p.sendMessage(kv("Protocol", String.valueOf(SharedConstants.getGameVersion().getProtocolVersion())));
        p.sendMessage(kv("Java", System.getProperty("java.version") + " (" + System.getProperty("java.vendor") + ")"));
    }

    // ---------------- #info ----------------
    private static void showInfo(ServerPlayerEntity p, MinecraftServer server) {
        Runtime rt = Runtime.getRuntime();
        long max = rt.maxMemory();
        long total = rt.totalMemory();
        long used = total - rt.freeMemory();

        p.sendMessage(Text.literal("Server Info").formatted(Formatting.GOLD, Formatting.BOLD));

        p.sendMessage(kv("CPU", cpuName()));
        p.sendMessage(kv("Cores", String.valueOf(rt.availableProcessors())));

        if (ManagementFactory.getOperatingSystemMXBean() instanceof OperatingSystemMXBean os) {
            p.sendMessage(kv("CPU Load (system)", pct(os.getCpuLoad())));
            p.sendMessage(kv("CPU Load (server)", pct(os.getProcessCpuLoad())));
            long totalRam = os.getTotalMemorySize();
            long freeRam = os.getFreeMemorySize();
            p.sendMessage(kv("System RAM", mb(totalRam - freeRam) + " / " + mb(totalRam)));
        }

        p.sendMessage(kv("JVM RAM (used)", mb(used) + " / " + mb(max) + " (max)"));
        p.sendMessage(kv("JVM RAM (allocated)", mb(total)));
        p.sendMessage(kv("TPS", String.format(Locale.ROOT, "%.2f", ServerLens.tps())));
        p.sendMessage(kv("MSPT", String.format(Locale.ROOT, "%.2f ms", ServerLens.mspt())));
        p.sendMessage(kv("Players", server.getCurrentPlayerCount() + " / " + server.getMaxPlayerCount()));

        int worlds = 0;
        for (var ignored : server.getWorlds()) worlds++;
        p.sendMessage(kv("Worlds", String.valueOf(worlds)));
        p.sendMessage(kv("OS", System.getProperty("os.name") + " " + System.getProperty("os.version")
                + " (" + System.getProperty("os.arch") + ")"));
        p.sendMessage(kv("Uptime", uptime(ManagementFactory.getRuntimeMXBean().getUptime())));
    }

    // ---------------- helpers ----------------
    private static MutableText kv(String key, String value) {
        return Text.literal(key + ": ").formatted(Formatting.YELLOW)
                .append(Text.literal(value).formatted(Formatting.WHITE));
    }

    private static String mb(long bytes) {
        return (bytes / 1024 / 1024) + " MB";
    }

    private static String pct(double v) {
        return v < 0 ? "N/A" : String.format(Locale.ROOT, "%.1f%%", v * 100.0);
    }

    private static String uptime(long ms) {
        long s = ms / 1000;
        return String.format(Locale.ROOT, "%dd %02dh %02dm %02ds", s / 86400, (s % 86400) / 3600, (s % 3600) / 60, s % 60);
    }

    private static String cpuName() {
        try {
            Path cpuinfo = Path.of("/proc/cpuinfo");
            if (Files.exists(cpuinfo)) {
                for (String line : Files.readAllLines(cpuinfo)) {
                    if (line.startsWith("model name")) {
                        return line.substring(line.indexOf(':') + 1).trim();
                    }
                }
            }
        } catch (Exception ignored) {}
        String env = System.getenv("PROCESSOR_IDENTIFIER");
        return env != null ? env : System.getProperty("os.arch");
    }
}
