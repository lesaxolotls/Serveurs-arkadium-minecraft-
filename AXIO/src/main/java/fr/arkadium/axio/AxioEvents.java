package fr.arkadium.axio;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;

public final class AxioEvents {
    private AxioEvents() {}

    static void register() {
        PlayerEvent.PlayerLoggedInEvent.BUS.addListener(AxioEvents::onJoin);
        PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(AxioEvents::onLeave);
        ServerChatEvent.BUS.addListener(AxioEvents::onChat);
        BlockEvent.BreakEvent.BUS.addListener(AxioEvents::onBlockBreak);
        BlockEvent.EntityPlaceEvent.BUS.addListener(AxioEvents::onBlockPlace);
        LivingDeathEvent.BUS.addListener(AxioEvents::onDeath);
    }

    private static void onJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            AxioAI.observe(player.getServer(), player.getUUID(), player.getGameProfile().getName(),
                    "vient de rejoindre le serveur.");
        }
    }

    private static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getServer() != null) {
            AxioAI.observe(player.getServer(), player.getUUID(), player.getGameProfile().getName(),
                    "vient de quitter le serveur.");
        }
    }

    private static void onChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        String message = event.getRawText();
        if (player != null && message != null && !message.isBlank()) {
            AxioAI.observe(player.getServer(), player.getUUID(), player.getGameProfile().getName(),
                    "a écrit dans le chat : « " + message + " ».");
        }
    }

    private static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player) {
            AxioAI.observe(player.getServer(), player.getUUID(), player.getGameProfile().getName(),
                    "vient de casser un bloc " + event.getState().getBlock().getName().getString() + ".");
        }
    }

    private static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            AxioAI.observe(player.getServer(), player.getUUID(), player.getGameProfile().getName(),
                    "vient de poser un bloc " + event.getPlacedBlock().getBlock().getName().getString() + ".");
        }
    }

    private static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            AxioAI.observe(player.getServer(), player.getUUID(), player.getGameProfile().getName(),
                    "vient de mourir.");
        }
    }
}
