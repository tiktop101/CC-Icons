package com.example.ccicons;

import dan200.computercraft.api.ComputerCraftAPI;
import dan200.computercraft.api.detail.VanillaDetailRegistries;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;

@Mod("ccicons")
public class CCIcons {
    public CCIcons() {
        var clientJar = new ClientJar(FMLPaths.CONFIGDIR.get().resolve("ccicons/client-26.1.2.jar"));
        if (FMLEnvironment.getDist() == Dist.DEDICATED_SERVER) clientJar.fetch();

        VanillaDetailRegistries.ITEM_STACK.addProvider(IconDetails::add);
        var api = new IconsAPI(new IconLoader(clientJar));
        ComputerCraftAPI.registerAPIFactory(computer -> api);
    }
}
