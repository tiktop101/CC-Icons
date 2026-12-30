package com.example.ccicons;

import dan200.computercraft.api.ComputerCraftAPI;
import dan200.computercraft.api.detail.VanillaDetailRegistries;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

@Mod("ccicons")
public class CCIcons {
    public CCIcons() {
        var clientJar = new ClientJar(FMLPaths.CONFIGDIR.get().resolve("ccicons/client.jar"));
        if (FMLEnvironment.dist == Dist.DEDICATED_SERVER) clientJar.fetch();

        VanillaDetailRegistries.ITEM_STACK.addProvider(IconDetails::add);
        var api = new IconsAPI(new IconLoader(clientJar));
        ComputerCraftAPI.registerAPIFactory(computer -> api);
    }
}
