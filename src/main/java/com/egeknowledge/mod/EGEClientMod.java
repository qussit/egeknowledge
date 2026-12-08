package com.egeknowledge.mod;

import com.egeknowledge.networking.ClientNetworking;
import net.fabricmc.api.ClientModInitializer;

/**
 * Client entry point: registers the client-side network receivers that open
 * the task, statistics and settings screens.
 */
public final class EGEClientMod implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientNetworking.register();
    }
}
