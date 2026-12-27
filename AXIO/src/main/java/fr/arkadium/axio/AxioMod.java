package fr.arkadium.axio;

import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(AxioMod.MOD_ID)
public final class AxioMod {
    public static final String MOD_ID = "axio";

    public AxioMod(FMLJavaModLoadingContext context) {
        context.registerConfig(ModConfig.Type.COMMON, AxioConfig.SPEC);
        AxioEvents.register();
        AxioCommands.register();
    }
}
