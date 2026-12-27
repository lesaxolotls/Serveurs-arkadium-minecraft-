package fr.arkadium.axio;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;

public final class AxioCommands {
    private AxioCommands() {}

    static void register() {
        RegisterCommandsEvent.BUS.addListener(AxioCommands::onRegisterCommands);
    }

    private static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("axio")
                        .then(Commands.literal("ask")
                                .then(Commands.argument("message", StringArgumentType.greedyString())
                                        .executes(context -> {
                                            ServerPlayer player = context.getSource().getPlayerOrException();
                                            String prompt = StringArgumentType.getString(context, "message");
                                            AxioAI.ask(player.getServer(), player.getUUID(),
                                                    player.getGameProfile().getName(), prompt);
                                            player.sendSystemMessage(Component.literal("§b[AXIO] §7Je réfléchis..."));
                                            return 1;
                                        })))
                        .then(Commands.literal("help").executes(context -> {
                            context.getSource().sendSuccess(
                                    () -> Component.literal("§b[AXIO] §fUtilise §e/axio ask <message> §fpour me parler."),
                                    false);
                            return 1;
                        }))
        );
    }
}
