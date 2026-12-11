package com.serverlens;

import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

public final class ChatCommands {

    private ChatCommands() {}

    public static void register() {
        // Runs on the client BEFORE the message is sent to the server.
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            String cmd = message.trim().toLowerCase(Locale.ROOT);
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.getNetworkHandler() == null) return true;

            switch (cmd) {
                case "#pl" -> showPlugins(mc);
                case "#ver" -> showVersion(mc);
                case "#info" -> showInfo(mc);
                default -> {
                    return true; // normal chat message
                }
            }
            return false; // cancel: don't send "#xx" to the server
        });
    }

    // ---------------- #pl ----------------
    private static void showPlugins(MinecraftClient mc) {
        ClientPlayNetworkHandler h = mc.getNetworkHandler();
        Set<String> names = new TreeSet<>();

        // Plugin names are visible as "plugin:command" in the command tree
        for (var node : h.getCommandDispatcher().getRoot().getChildren()) {
            String n = node.getName();
            int i = n.indexOf(':');
            if (i > 0) names.add(n.substring(0, i));
        }

        say(mc, Text.literal("Plugins detected (" + names.size() + "):")
                .formatted(Formatting.GOLD, Formatting.BOLD));
        if (names.isEmpty()) {
            say(mc, Text.literal(" No plugin names found in the command list.").formatted(Formatting.GRAY));
        }
        for (String n : names) {
            say(mc, Text.literal(" - " + n).formatted(Formatting.GREEN));
        }
        say(mc, Text.literal("Also sending /plugins ...").formatted(Formatting.DARK_GRAY));
        h.sendChatCommand("plugins");
    }

    // ---------------- #ver ----------------
    private static void showVersion(MinecraftClient mc) {
        ServerInfo si = mc.getCurrentServerEntry();

        say(mc, Text.literal("Server Version").formatted(Formatting.GOLD, Formatting.BOLD));
        say(mc, kv("Brand", String.valueOf(mc.player.getServerBrand())));
        if (si != null) {
            say(mc, kv("Version (ping)", si.version.getString()));
            say(mc, kv("Protocol", String.valueOf(si.protocolVersion)));
            say(mc, kv("Address", si.address));
        }
        say(mc, kv("Your client", "Minecraft " + net.minecraft.SharedConstants.getGameVersion().getName()));
        say(mc, Text.literal("Also sending /version ...").formatted(Formatting.DARK_GRAY));
        mc.getNetworkHandler().sendChatCommand("version");
    }

    // ---------------- #info ----------------
    private static void showInfo(MinecraftClient mc) {
        ClientPlayNetworkHandler h = mc.getNetworkHandler();
        ServerInfo si = mc.getCurrentServerEntry();

        say(mc, Text.literal("Server Info").formatted(Formatting.GOLD, Formatting.BOLD));

        if (si != null) {
            say(mc, kv("Name", si.name));
            say(mc, kv("Address", si.address));
            say(mc, kv("MOTD", si.label.getString().replace('\n', ' ')));
            say(mc, kv("Players (ping)", si.playerCountLabel.getString()));
        } else {
            say(mc, kv("Mode", "Singleplayer / unknown server"));
        }

        say(mc, kv("Brand", String.valueOf(mc.player.getServerBrand())));

        PlayerListEntry me = h.getPlayerListEntry(mc.player.getUuid());
        if (me != null) say(mc, kv("Your ping", me.getLatency() + " ms"));

        say(mc, kv("Players (tab)", String.valueOf(h.getPlayerList().size())));

        if (mc.world != null) {
            say(mc, kv("Dimension", mc.world.getRegistryKey().getValue().toString()));
            say(mc, kv("Difficulty", mc.world.getDifficulty().getName()));
            say(mc, kv("World time", String.valueOf(mc.world.getTimeOfDay() % 24000)));
            say(mc, kv("Day", String.valueOf(mc.world.getTimeOfDay() / 24000)));
        }

        say(mc, Text.literal("Server CPU/RAM are not sent to clients.").formatted(Formatting.DARK_GRAY));
    }

    // ---------------- helpers ----------------
    private static void say(MinecraftClient mc, Text text) {
        mc.inGameHud.getChatHud().addMessage(text);
    }

    private static MutableText kv(String key, String value) {
        return Text.literal(key + ": ").formatted(Formatting.YELLOW)
                .append(Text.literal(value).formatted(Formatting.WHITE));
    }
}
