package com.example.ccicons;

import dan200.computercraft.api.ComputerCraftAPI;
import dan200.computercraft.api.detail.VanillaDetailRegistries;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public class CCIcons implements ModInitializer {
    @Override
    public void onInitialize() {
        var loader = FabricLoader.getInstance();
        var clientJar = new ClientJar(loader.getConfigDir().resolve("ccicons/client-26.1.2.jar"));
        if (loader.getEnvironmentType() == EnvType.SERVER) clientJar.fetch();

        VanillaDetailRegistries.ITEM_STACK.addProvider(IconDetails::add);
        var api = new IconsAPI(new IconLoader(clientJar));
        ComputerCraftAPI.registerAPIFactory(computer -> api);
    }
}
