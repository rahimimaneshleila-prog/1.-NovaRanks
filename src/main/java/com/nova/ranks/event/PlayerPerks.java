package com.nova.ranks.event;

import com.nova.ranks.data.RankData;
import com.nova.ranks.data.RankStore;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class PlayerPerks {
    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        RankStore.expireIfNeeded(player.getServer(), player.getUUID());
        RankData rank=RankStore.rankOf(player.getUUID());
        if(rank!=null && !rank.joinMessage.isBlank()) player.sendSystemMessage(Component.literal(rank.joinMessage.replace("{player}",player.getGameProfile().getName()).replace("{rank}",rank.name)));
        applyFlight(player,rank);
    }
    @SubscribeEvent
    public void onTick(TickEvent.PlayerTickEvent event) {
        if(event.phase!=TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount%20!=0) return;
        RankStore.expireIfNeeded(player.getServer(), player.getUUID());
        applyFlight(player,RankStore.rankOf(player.getUUID()));
    }
    private void applyFlight(ServerPlayer player, RankData rank) {
        boolean allowed=rank!=null && rank.permanentFlight;
        if(allowed){player.getAbilities().mayfly=true;player.onUpdateAbilities();}
        else if(!player.isCreative()&&!player.isSpectator()&&player.getAbilities().mayfly){player.getAbilities().mayfly=false;player.getAbilities().flying=false;player.onUpdateAbilities();}
    }
}
