package fr.arkadium.axio;

import net.minecraftforge.common.ForgeConfigSpec;

public final class AxioConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.ConfigValue<String> GROQ_API_KEY;
    public static final ForgeConfigSpec.ConfigValue<String> MODEL;
    public static final ForgeConfigSpec.BooleanValue AUTO_COMMENT;
    public static final ForgeConfigSpec.IntValue PLAYER_COOLDOWN_SECONDS;
    public static final ForgeConfigSpec.IntValue GLOBAL_COOLDOWN_SECONDS;

    public static final ForgeConfigSpec SPEC;

    static {
        BUILDER.push("axio");
        GROQ_API_KEY = BUILDER
                .comment("Clé API Groq. Ne la publiez jamais et ne la partagez pas.")
                .define("groqApiKey", "");
        MODEL = BUILDER
                .comment("Modèle Groq compatible avec l'API OpenAI.")
                .define("model", "openai/gpt-oss-20b");
        AUTO_COMMENT = BUILDER
                .comment("Autorise AXIO à commenter automatiquement les événements importants.")
                .define("autoComment", true);
        PLAYER_COOLDOWN_SECONDS = BUILDER
                .comment("Délai minimum entre deux observations automatiques du même joueur.")
                .defineInRange("playerCooldownSeconds", 90, 15, 3600);
        GLOBAL_COOLDOWN_SECONDS = BUILDER
                .comment("Délai minimum entre deux messages automatiques d'AXIO sur tout le serveur.")
                .defineInRange("globalCooldownSeconds", 25, 10, 3600);
        BUILDER.pop();
        SPEC = BUILDER.build();
    }

    private AxioConfig() {}
}
