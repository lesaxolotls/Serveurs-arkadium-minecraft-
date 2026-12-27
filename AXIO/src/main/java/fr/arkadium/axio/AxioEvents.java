package fr.arkadium.axio;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class AxioEvents {
    @SubscribeEvent
    public void onJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            AxioAI.observe(player.getServer(), player.getUUID(), player.getGameProfile().getName(),
                    "vient de rejoindre le serveur.");
        }
    }

    @SubscribeEvent
    public void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getServer() != null) {
            AxioAI.observe(player.getServer(), player.getUUID(), player.getGameProfile().getName(),
                    "vient de quitter le serveur.");
        }
    }

    @SubscribeEvent
    public void onChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        if (player != null) {
            String message = event.getMessage().getString();
            if (!message.isBlank()) {
                AxioAI.observe(player.getServer(), player.getUUID(), player.getGameProfile().getName(),
                        "a écrit dans le chat : « " + message + " ».");
            }
        }
    }

    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player) {
            AxioAI.observe(player.getServer(), player.getUUID(), player.getGameProfile().getName(),
                    "vient de casser un bloc " + event.getState().getBlock().getName().getString() + ".");
        }
    }

    @SubscribeEvent
    public void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            AxioAI.observe(player.getServer(), player.getUUID(), player.getGameProfile().getName(),
                    "vient de poser un bloc " + event.getPlacedBlock().getBlock().getName().getString() + ".");
        }
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            AxioAI.observe(player.getServer(), player.getUUID(), player.getGameProfile().getName(),
                    "vient de mourir.");
        }
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        // Les requêtes HTTP en cours sont daemonisées et n'empêchent pas l'arrêt du serveur.
    }
}
