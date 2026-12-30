package com.lycoris.tectonic.config;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

public final class TConfigs {
    private static TServer server;
    private static ModConfigSpec serverSpec;
    private static TClient client;

    private TConfigs() {}

    public static TServer server() {
        return server;
    }

    public static boolean serverLoaded() {
        return serverSpec.isLoaded();
    }

    public static TClient client() {
        return client;
    }

    public static void register(ModContainer container) {
        Pair<TServer, ModConfigSpec> serverPair = new ModConfigSpec.Builder().configure(TServer::new);
        server = serverPair.getLeft();
        serverSpec = serverPair.getRight();
        container.registerConfig(ModConfig.Type.SERVER, serverSpec, "create_tectonic-server.toml");

        Pair<TClient, ModConfigSpec> clientPair = new ModConfigSpec.Builder().configure(TClient::new);
        client = clientPair.getLeft();
        container.registerConfig(ModConfig.Type.CLIENT, clientPair.getRight(), "create_tectonic-client.toml");
    }
}
