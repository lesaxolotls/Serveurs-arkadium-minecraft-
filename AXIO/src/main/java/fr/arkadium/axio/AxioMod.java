package fr.arkadium.axio;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.common.Mod;

@Mod(AxioMod.MOD_ID)
public final class AxioMod {
    public static final String MOD_ID = "axio";

    public AxioMod() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, AxioConfig.SPEC);
        MinecraftForge.EVENT_BUS.register(new AxioEvents());
        MinecraftForge.EVENT_BUS.register(new AxioCommands());
    }
}
