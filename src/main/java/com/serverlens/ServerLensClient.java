package com.serverlens;

import net.fabricmc.api.ClientModInitializer;

public class ServerLensClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        TooltipHandler.register();
    }
}
