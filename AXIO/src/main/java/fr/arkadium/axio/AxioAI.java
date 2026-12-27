package fr.arkadium.axio;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

final class AxioAI {
    private static final String ENDPOINT = "https://api.groq.com/openai/v1/chat/completions";
    private static final String SYSTEM_PROMPT = """
            Tu es AXIO, l'assistant IA du serveur Minecraft Arkadium.
            Tu réponds uniquement en français, avec un ton naturel, sympathique et concis.
            Tu connais uniquement les informations présentes dans la conversation.
            Tu ne prétends jamais avoir effectué une action dans Minecraft.
            Pour les observations automatiques, fais une remarque courte et pertinente,
            sans spammer et sans répéter la même phrase.
            Évite les insultes, le contenu dangereux et les messages trop longs.
            """;

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(12))
            .build();
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "AXIO-Groq");
        thread.setDaemon(true);
        return thread;
    });
    private static final Map<UUID, Long> LAST_PLAYER_EVENT = new ConcurrentHashMap<>();
    private static final AtomicLong LAST_GLOBAL_COMMENT = new AtomicLong(0L);

    private AxioAI() {}

    static void observe(MinecraftServer server, UUID playerId, String playerName, String eventDescription) {
        if (!AxioConfig.AUTO_COMMENT.get()) return;

        long now = System.currentTimeMillis();
        long playerCooldown = AxioConfig.PLAYER_COOLDOWN_SECONDS.get() * 1000L;
        long globalCooldown = AxioConfig.GLOBAL_COOLDOWN_SECONDS.get() * 1000L;

        Long previousPlayer = LAST_PLAYER_EVENT.get(playerId);
        if (previousPlayer != null && now - previousPlayer < playerCooldown) return;

        long previousGlobal = LAST_GLOBAL_COMMENT.get();
        if (now - previousGlobal < globalCooldown) return;

        if (!LAST_GLOBAL_COMMENT.compareAndSet(previousGlobal, now)) return;
        LAST_PLAYER_EVENT.put(playerId, now);

        request(server, null, playerName,
                "Observation automatique (ne réponds pas comme si le joueur t'avait parlé) : "
                        + playerName + " " + eventDescription,
                true);
    }

    static void ask(MinecraftServer server, UUID playerId, String playerName, String prompt) {
        request(server, playerId, playerName, prompt, false);
    }

    private static void request(MinecraftServer server, UUID playerId, String playerName,
                                String prompt, boolean automatic) {
        String apiKey = AxioConfig.GROQ_API_KEY.get().trim();
        if (apiKey.isEmpty()) {
            if (!automatic && playerId != null) {
                sendToPlayer(server, playerId,
                        "§cAXIO n'est pas configuré : ajoute ta clé Groq dans config/axio-common.toml.");
            }
            return;
        }

        String model = AxioConfig.MODEL.get().trim();
        if (model.isEmpty()) model = "openai/gpt-oss-20b";
        final String selectedModel = model;

        EXECUTOR.submit(() -> {
            try {
                JsonObject body = new JsonObject();
                body.addProperty("model", selectedModel);
                body.addProperty("temperature", 0.7);
                body.addProperty("max_tokens", 180);

                JsonArray messages = new JsonArray();
                JsonObject system = new JsonObject();
                system.addProperty("role", "system");
                system.addProperty("content", SYSTEM_PROMPT);
                messages.add(system);

                JsonObject user = new JsonObject();
                user.addProperty("role", "user");
                user.addProperty("content", "Joueur : " + playerName + "\n" + prompt);
                messages.add(user);
                body.add("messages", messages);

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(ENDPOINT))
                        .timeout(Duration.ofSeconds(45))
                        .header("Authorization", "Bearer " + apiKey)
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
                        .build();

                HttpResponse<String> response = HTTP.send(request,
                        HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    String detail = response.body() == null ? "" : response.body();
                    if (detail.length() > 300) detail = detail.substring(0, 300);
                    System.err.println("[AXIO] Erreur Groq HTTP " + response.statusCode() + ": " + detail);
                    if (!automatic && playerId != null) {
                        sendToPlayer(server, playerId, "§cAXIO : erreur de communication avec Groq (HTTP "
                                + response.statusCode() + ").");
                    }
                    return;
                }

                JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
                String answer = json.getAsJsonArray("choices")
                        .get(0).getAsJsonObject()
                        .getAsJsonObject("message")
                        .get("content").getAsString()
                        .replaceAll("(?i)<think>[\\s\\S]*?</think>", "")
                        .trim();

                if (answer.isBlank()) return;
                if (answer.length() > 420) answer = answer.substring(0, 417) + "...";
                final String finalAnswer = answer;

                server.execute(() -> {
                    Component message = Component.literal("§b[AXIO] §f" + finalAnswer);
                    if (automatic) {
                        server.getPlayerList().broadcastSystemMessage(message, false);
                    } else if (playerId != null) {
                        ServerPlayer player = server.getPlayerList().getPlayer(playerId);
                        if (player != null) player.sendSystemMessage(message);
                    }
                });
            } catch (Exception exception) {
                System.err.println("[AXIO] Impossible de contacter Groq : " + exception.getMessage());
                if (!automatic && playerId != null) {
                    sendToPlayer(server, playerId, "§cAXIO : impossible de contacter le service IA.");
                }
            }
        });
    }

    private static void sendToPlayer(MinecraftServer server, UUID playerId, String message) {
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player != null) player.sendSystemMessage(Component.literal(message));
        });
    }
}
