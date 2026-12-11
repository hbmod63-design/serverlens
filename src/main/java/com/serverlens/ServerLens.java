package com.serverlens;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

public class ServerLens implements ModInitializer {
    public static final String MOD_ID = "serverlens";

    private static final long[] TICKS = new long[100];
    private static int index = 0;
    private static long tickStart = 0;

    /** Average tick time in milliseconds (last 100 ticks). */
    public static double mspt() {
        long sum = 0;
        for (long t : TICKS) sum += t;
        return sum / (double) TICKS.length / 1_000_000.0;
    }

    public static double tps() {
        double m = mspt();
        return m > 50.0 ? 1000.0 / m : 20.0;
    }

    @Override
    public void onInitialize() {
        ServerTickEvents.START_SERVER_TICK.register(server -> tickStart = System.nanoTime());
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            TICKS[index] = System.nanoTime() - tickStart;
            index = (index + 1) % TICKS.length;
        });

        System.out.println("[ServerLens] ServerLens loaded");
    }
}
