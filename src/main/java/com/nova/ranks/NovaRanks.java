package com.nova.ranks;

import com.nova.ranks.command.NovaCommands;
import com.nova.ranks.data.RankStore;
import com.nova.ranks.event.PlayerPerks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(NovaRanks.MODID)
public class NovaRanks {
    public static final String MODID = "novaranks";
    public NovaRanks() {
        NovaMenus.MENUS.register(FMLJavaModLoadingContext.get().getModEventBus());
        MinecraftForge.EVENT_BUS.addListener(this::registerCommands);
        MinecraftForge.EVENT_BUS.addListener(this::serverStarted);
        MinecraftForge.EVENT_BUS.addListener(this::serverStopping);
        MinecraftForge.EVENT_BUS.register(new PlayerPerks());
    }
    private void registerCommands(RegisterCommandsEvent event) { NovaCommands.register(event.getDispatcher()); }
    private void serverStarted(ServerStartedEvent event) { RankStore.load(event.getServer()); }
    private void serverStopping(ServerStoppingEvent event) { RankStore.save(event.getServer()); }
}
